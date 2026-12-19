<template>
  <div class="login-page">
    <div class="login-panel">
      <div class="login-left">
        <h1>学生学业与选课管理系统</h1>
        <p>面向学生、教师、管理员的一体化教学管理平台。</p>
        <ul>
          <li>学生：选课/退课、成绩单、学业预警</li>
          <li>教师：课程管理、成绩录入、课程排名</li>
          <li>管理员：基础数据维护、统计与预警</li>
        </ul>
      </div>
      <div class="login-right">
        <el-card class="login-card" shadow="never">
          <h2 class="login-title">账号登录</h2>
          <p class="login-desc">请输入用户名和密码登录系统</p>
          <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @keyup.enter="handleSubmit">
            <el-form-item label="用户名" prop="username">
              <el-input v-model.trim="form.username" placeholder="请输入用户名" clearable />
            </el-form-item>
            <el-form-item label="密码" prop="password">
              <el-input v-model="form.password" type="password" placeholder="请输入密码" show-password clearable />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" class="full-width" :loading="loading" @click="handleSubmit">
                登 录
              </el-button>
            </el-form-item>
          </el-form>
          <div class="login-tip">提示：演示账号由后端 seed 数据提供（如 admin/teacher/student）。</div>
        </el-card>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const formRef = ref()
const loading = ref(false)

const form = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const data = await userStore.login({ ...form })
    ElMessage.success(`登录成功，欢迎 ${data.name || form.username}`)
    const redirect = route.query.redirect
    const home = roleHome(data.role)
    // 只允许跳转到本站内路径
    const target = typeof redirect === 'string' && redirect.startsWith('/') ? redirect : home
    router.replace(target)
  } finally {
    loading.value = false
  }
}

function roleHome(role) {
  const map = {
    STUDENT: '/student/courses',
    TEACHER: '/teacher/courses',
    ADMIN: '/admin/students'
  }
  return map[role] || '/login'
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #2f6fed 0%, #5aa2f8 50%, #eaf3ff 100%);
  padding: 24px;
}
.login-panel {
  width: 980px;
  max-width: 100%;
  min-height: 520px;
  background: rgba(255, 255, 255, 0.95);
  border-radius: 12px;
  display: grid;
  grid-template-columns: 1.1fr 0.9fr;
  overflow: hidden;
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.12);
}
.login-left {
  padding: 56px 48px;
  background: linear-gradient(160deg, #1f5fd6, #3a86f3);
  color: #fff;
}
.login-left h1 {
  margin: 0 0 16px;
  font-size: 32px;
  line-height: 1.3;
}
.login-left p {
  margin: 0 0 24px;
  font-size: 15px;
  opacity: 0.95;
}
.login-left ul {
  margin: 0;
  padding-left: 18px;
  line-height: 2;
  font-size: 14px;
  opacity: 0.95;
}
.login-right {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px;
  background: #fff;
}
.login-card {
  width: 100%;
  max-width: 380px;
  border: none;
}
.login-title {
  margin: 0 0 8px;
  font-size: 24px;
  color: #303133;
}
.login-desc {
  margin: 0 0 24px;
  color: #909399;
  font-size: 14px;
}
.login-tip {
  margin-top: 8px;
  color: #909399;
  font-size: 12px;
  line-height: 1.6;
}
@media (max-width: 900px) {
  .login-panel {
    grid-template-columns: 1fr;
  }
  .login-left {
    padding: 32px 24px;
  }
}
</style>
