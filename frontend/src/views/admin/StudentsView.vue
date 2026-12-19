<template>
  <div class="page-container">
    <div class="page-card">
      <h2 class="page-title">学生管理</h2>
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="按姓名/学号搜索" style="width: 240px" clearable @keyup.enter="loadData" />
        <el-button type="primary" @click="loadData" :loading="loading">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div class="toolbar-spacer"></div>
        <el-button type="success" @click="openCreate">新增学生</el-button>
      </div>

      <el-table :data="rows" border stripe v-loading="loading">
        <el-table-column prop="studentId" label="ID" width="80" />
        <el-table-column prop="studentNo" label="学号" width="140" />
        <el-table-column prop="name" label="姓名" width="120" />
        <el-table-column prop="gender" label="性别" width="80">
          <template #default="{ row }">{{ formatGender(row.gender) }}</template>
        </el-table-column>
        <el-table-column prop="classId" label="班级ID" width="100" />
        <el-table-column prop="className" label="班级名称" min-width="140" />
        <el-table-column prop="enrollYear" label="入学年份" width="100" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === '在读' || row.status === 'ACTIVE' || row.status === 1 ? 'success' : 'info'">
              {{ formatStatus(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="openEdit(row)">编辑</el-button>
            <el-button size="small" type="danger" link @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="toolbar" style="margin-top: 16px;">
        <div class="toolbar-spacer"></div>
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          @current-change="loadData"
          @size-change="onSizeChange"
        />
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑学生' : '新增学生'" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="学号" prop="studentNo">
          <el-input v-model.trim="form.studentNo" placeholder="请输入学号" />
        </el-form-item>
        <el-form-item label="姓名" prop="name">
          <el-input v-model.trim="form.name" placeholder="请输入姓名" />
        </el-form-item>
        <el-form-item label="性别" prop="gender">
          <el-select v-model="form.gender" placeholder="请选择" class="full-width">
            <el-option label="男" value="男" />
            <el-option label="女" value="女" />
          </el-select>
        </el-form-item>
        <el-form-item label="班级ID" prop="classId">
          <el-input-number v-model="form.classId" :min="1" :step="1" controls-position="right" class="full-width" />
        </el-form-item>
        <el-form-item label="入学年份" prop="enrollYear">
          <el-input-number v-model="form.enrollYear" :min="2000" :max="2100" :step="1" controls-position="right" class="full-width" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" class="full-width">
            <el-option label="在读" value="在读" />
            <el-option label="毕业" value="毕业" />
            <el-option label="休学" value="休学" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="!isEdit" label="初始密码" prop="password">
          <el-input v-model="form.password" placeholder="可选，默认由后端处理" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listStudents, createStudent, updateStudent, deleteStudent } from '@/api'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const dialogVisible = ref(false)
const isEdit = ref(false)
const formRef = ref()
const editingId = ref(null)

const query = reactive({ page: 1, size: 10, keyword: '' })
const form = reactive({
  studentNo: '',
  name: '',
  gender: '男',
  classId: null,
  enrollYear: new Date().getFullYear(),
  status: '在读',
  password: ''
})

const rules = {
  studentNo: [{ required: true, message: '请输入学号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }],
  classId: [{ required: true, message: '请输入班级ID', trigger: 'change' }],
  enrollYear: [{ required: true, message: '请输入入学年份', trigger: 'change' }]
}

function formatGender(g) {
  if (g === 'M' || g === '男' || g === 1) return '男'
  if (g === 'F' || g === '女' || g === 0) return '女'
  return g || '-'
}
function formatStatus(s) {
  if (s === 'ACTIVE' || s === 1) return '在读'
  if (s === 'INACTIVE' || s === 0) return '休学'
  return s || '-'
}

async function loadData() {
  loading.value = true
  try {
    const res = await listStudents({ page: query.page, size: query.size, keyword: query.keyword })
    const data = res.data || {}
    rows.value = data.list || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function reset() {
  query.page = 1
  query.keyword = ''
  loadData()
}
function onSizeChange() {
  query.page = 1
  loadData()
}

function openCreate() {
  isEdit.value = false
  editingId.value = null
  Object.assign(form, { studentNo: '', name: '', gender: '男', classId: null, enrollYear: new Date().getFullYear(), status: '在读', password: '' })
  dialogVisible.value = true
}
function openEdit(row) {
  isEdit.value = true
  editingId.value = row.studentId
  Object.assign(form, {
    studentNo: row.studentNo,
    name: row.name,
    gender: row.gender || '男',
    classId: row.classId,
    enrollYear: row.enrollYear || new Date().getFullYear(),
    status: row.status || '在读',
    password: ''
  })
  dialogVisible.value = true
}

async function submitForm() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    const payload = { ...form }
    if (!payload.password) delete payload.password
    if (isEdit.value) {
      await updateStudent(editingId.value, payload)
      ElMessage.success('学生信息已更新')
    } else {
      await createStudent(payload)
      ElMessage.success('学生创建成功')
    }
    dialogVisible.value = false
    loadData()
  } finally {
    saving.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确认删除学生「${row.name}（${row.studentNo}）」吗？`, '删除确认', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  await deleteStudent(row.studentId)
  ElMessage.success('已删除')
  loadData()
}

onMounted(loadData)
</script>
