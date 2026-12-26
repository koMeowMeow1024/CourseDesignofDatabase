<template>
  <div class="page-container account-page">
    <div class="page-card">
      <h2 class="page-title">账号管理</h2>

      <template v-if="!showPwdForm">
        <p class="account-desc">以下信息来自当前登录账号，仅供查看。如需修改姓名、学号等信息，请联系管理员在对应管理页面维护。</p>

        <el-descriptions :column="1" border class="account-table">
          <el-descriptions-item label="登录账号">{{ info.username || '-' }}</el-descriptions-item>
          <el-descriptions-item label="姓名">{{ info.name || '-' }}</el-descriptions-item>
          <el-descriptions-item label="角色">{{ userStore.roleLabel }}</el-descriptions-item>
          <el-descriptions-item :label="idLabel">{{ idValue }}</el-descriptions-item>
          <el-descriptions-item v-if="userStore.role === 'STUDENT' || userStore.role === 'TEACHER'" label="所属学院">{{ info.deptName || '-' }}</el-descriptions-item>
          <el-descriptions-item v-if="userStore.role === 'STUDENT'" label="所属专业">{{ info.majorName || '-' }}</el-descriptions-item>
          <el-descriptions-item v-if="userStore.role === 'STUDENT'" label="所属班级">{{ info.className || '-' }}</el-descriptions-item>
        </el-descriptions>

        <div class="bottom-actions">
          <el-button type="primary" @click="openPwdForm">修改密码</el-button>
        </div>
      </template>

      <template v-else>
        <p class="account-desc">请输入原密码和新密码，修改后下次登录请使用新密码。</p>
        <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-width="120px" class="password-form">
          <el-form-item label="原密码" prop="oldPassword">
            <el-input v-model="pwdForm.oldPassword" type="password" show-password autocomplete="current-password" placeholder="请输入原密码" />
          </el-form-item>
          <el-form-item label="新密码" prop="newPassword">
            <el-input v-model="pwdForm.newPassword" type="password" show-password autocomplete="new-password" placeholder="请输入6-20位新密码" />
          </el-form-item>
          <el-form-item label="确认新密码" prop="confirmPassword">
            <el-input v-model="pwdForm.confirmPassword" type="password" show-password autocomplete="new-password" placeholder="请再次输入新密码" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="saving" @click="handleChangePassword">保存修改</el-button>
            <el-button @click="cancelPwdForm">取消</el-button>
          </el-form-item>
        </el-form>
      </template>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { changePassword, getMe } from '@/api'

const userStore = useUserStore()
const info = reactive({ username: '', name: '', userId: '', bizNo: '', deptName: '', majorName: '', className: '' })

const idLabel = computed(() => {
  if (userStore.role === 'STUDENT') return '学号'
  if (userStore.role === 'TEACHER') return '工号'
  return '账号编号'
})
const idValue = computed(() => {
  if (userStore.role === 'ADMIN') return info.userId || '-'
  return info.bizNo || '-'
})

function syncInfo(data) {
  const d = data || {}
  info.username = d.username || userStore.username || ''
  info.name = d.name || userStore.name || ''
  info.userId = d.userId ?? userStore.userId ?? ''
  info.bizNo = d.bizNo || userStore.bizNo || ''
  info.deptName = d.deptName || ''
  info.majorName = d.majorName || ''
  info.className = d.className || ''
}

const showPwdForm = ref(false)
const pwdFormRef = ref()
const saving = ref(false)
const pwdForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '新密码长度需为6-20位', trigger: 'blur' },
    {
      validator: (_, value, callback) => {
        if (value && value === pwdForm.oldPassword) callback(new Error('新密码不能与原密码相同'))
        else callback()
      },
      trigger: 'blur'
    }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_, value, callback) => {
        if (value !== pwdForm.newPassword) callback(new Error('两次输入的新密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

function resetPwdForm() {
  pwdForm.oldPassword = ''
  pwdForm.newPassword = ''
  pwdForm.confirmPassword = ''
  pwdFormRef.value?.clearValidate()
}

function openPwdForm() {
  resetPwdForm()
  showPwdForm.value = true
}

function cancelPwdForm() {
  resetPwdForm()
  showPwdForm.value = false
}

async function handleChangePassword() {
  const valid = await pwdFormRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    await changePassword({
      oldPassword: pwdForm.oldPassword,
      newPassword: pwdForm.newPassword
    })
    ElMessage.success('密码修改成功，下次登录请使用新密码')
    resetPwdForm()
    showPwdForm.value = false
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  syncInfo()
  try {
    const res = await getMe()
    syncInfo(res.data || {})
  } catch {
    // 请求失败时保留本地会话信息
  }
})
</script>

<style scoped>
.account-desc {
  margin: 6px 0 18px;
  font-size: 13px;
  color: var(--app-muted);
  line-height: 1.7;
}
.account-table {
  max-width: 640px;
}
.bottom-actions {
  max-width: 640px;
  margin-top: 20px;
}
.password-form {
  max-width: 560px;
}
.password-form :deep(.el-form-item__label) {
  white-space: nowrap;
}
</style>
