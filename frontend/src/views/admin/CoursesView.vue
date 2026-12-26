<template>
  <div class="page-container">
    <div class="page-card">
      <h2 class="page-title">课程管理</h2>
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="按课程名/课程代码搜索" style="width: 260px" clearable @keyup.enter="loadData" />
        <el-button type="primary" @click="loadData" :loading="loading">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div class="toolbar-spacer"></div>
        <el-button type="success" @click="openCreate">新增课程</el-button>
      </div>

      <el-table :data="rows" border stripe v-loading="loading">
        <el-table-column prop="courseId" label="ID" width="70" />
        <el-table-column prop="courseCode" label="课程代码" width="130" />
        <el-table-column prop="courseName" label="课程名称" min-width="160" />
        <el-table-column prop="credit" label="学分" width="70" />
        <el-table-column prop="classHours" label="学时" width="70" />
        <el-table-column prop="semester" label="学期" width="130" />
        <el-table-column prop="capacity" label="容量" width="70" />
        <el-table-column prop="teacherId" label="教师ID" width="90" />
        <el-table-column prop="teacherName" label="教师" width="100" />
        <el-table-column label="平时/期末%" width="110">
          <template #default="{ row }">{{ row.usualWeight ?? 30 }} / {{ row.finalWeight ?? 70 }}</template>
        </el-table-column>
        <el-table-column label="上课时间" min-width="150">
          <template #default="{ row }">{{ formatSchedule(row) }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="isOpen(row.status) ? 'success' : 'info'">{{ isOpen(row.status) ? '开课' : '停开' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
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

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑课程' : '新增课程'" width="680px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="课程代码" prop="courseCode">
              <el-input v-model.trim="form.courseCode" placeholder="如 CS101" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="课程名称" prop="courseName">
              <el-input v-model.trim="form.courseName" placeholder="请输入课程名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学分" prop="credit">
              <el-input-number v-model="form.credit" :min="0.5" :max="20" :step="0.5" class="full-width" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学时" prop="classHours">
              <el-input-number v-model="form.classHours" :min="1" :max="300" :step="1" class="full-width" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学期" prop="semester">
              <el-input v-model.trim="form.semester" placeholder="如 2025-2026-2" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="容量" prop="capacity">
              <el-input-number v-model="form.capacity" :min="1" :max="1000" :step="1" class="full-width" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="平时权重%" prop="usualWeight">
              <el-input-number v-model="form.usualWeight" :min="0" :max="100" :step="5" class="full-width" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="期末权重%" prop="finalWeight">
              <el-input-number v-model="form.finalWeight" :min="0" :max="100" :step="5" class="full-width" controls-position="right" />
            </el-form-item>
          </el-col>

          <el-col :span="12">
            <el-form-item label="授课教师ID" prop="teacherId">
              <el-input-number v-model="form.teacherId" :min="1" :step="1" class="full-width" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="先修课程ID" prop="prereqCourseId">
              <el-input-number v-model="form.prereqCourseId" :min="0" :step="1" class="full-width" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="星期" prop="weekday">
              <el-select v-model="form.weekday" class="full-width" clearable placeholder="可选">
                <el-option v-for="d in 7" :key="d" :label="`周${'一二三四五六日'[d-1]}`" :value="d" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="开始节次" prop="startSlot">
              <el-input-number v-model="form.startSlot" :min="1" :max="20" class="full-width" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="结束节次" prop="endSlot">
              <el-input-number v-model="form.endSlot" :min="1" :max="20" class="full-width" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-select v-model="form.status" class="full-width">
                <el-option label="开课" value="开课" />
                <el-option label="停开" value="停开" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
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
import { listCourses, createCourse, updateCourse, deleteCourse } from '@/api'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const dialogVisible = ref(false)
const isEdit = ref(false)
const formRef = ref()
const editingId = ref(null)

const query = reactive({ page: 1, size: 10, keyword: '' })
const defaultForm = () => ({
  courseCode: '',
  courseName: '',
  credit: 2,
  classHours: 32,
  semester: '2025-2026-1',
  capacity: 50,
  teacherId: null,
  prereqCourseId: null,
  weekday: null,
  startSlot: null,
  endSlot: null,
  usualWeight: 30,
  finalWeight: 70,
  status: '开课'
})
const form = reactive(defaultForm())

const rules = {
  courseCode: [{ required: true, message: '请输入课程代码', trigger: 'blur' }],
  courseName: [{ required: true, message: '请输入课程名称', trigger: 'blur' }],
  credit: [{ required: true, message: '请输入学分', trigger: 'change' }],
  classHours: [{ required: true, message: '请输入学时', trigger: 'change' }],
  semester: [{ required: true, message: '请输入学期', trigger: 'blur' }],
  capacity: [{ required: true, message: '请输入容量', trigger: 'change' }],
  teacherId: [{ required: true, message: '请输入授课教师ID', trigger: 'change' }]
}

function isOpen(s) { return s === '开课' || s === 'OPEN' || s === 1 || s === '1' }
function formatSchedule(row) {
  const map = { 1: '周一', 2: '周二', 3: '周三', 4: '周四', 5: '周五', 6: '周六', 7: '周日' }
  const w = map[row.weekday] || ''
  if (!w && !row.startSlot) return '-'
  const slots = row.startSlot && row.endSlot ? `第${row.startSlot}-${row.endSlot}节` : ''
  return [w, slots].filter(Boolean).join(' ')
}

async function loadData() {
  loading.value = true
  try {
    const res = await listCourses({ page: query.page, size: query.size, keyword: query.keyword })
    const data = res.data || {}
    rows.value = data.list || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}
function reset() { query.page = 1; query.keyword = ''; loadData() }
function onSizeChange() { query.page = 1; loadData() }

function openCreate() {
  isEdit.value = false
  editingId.value = null
  Object.assign(form, defaultForm())
  dialogVisible.value = true
}
function openEdit(row) {
  isEdit.value = true
  editingId.value = row.courseId
  Object.assign(form, defaultForm(), {
    courseCode: row.courseCode,
    courseName: row.courseName,
    credit: row.credit ?? 2,
    classHours: row.classHours ?? 32,
    semester: row.semester || '',
    capacity: row.capacity ?? 50,
    teacherId: row.teacherId ?? null,
    prereqCourseId: row.prereqCourseId ?? null,
    weekday: row.weekday ?? null,
    startSlot: row.startSlot ?? null,
    endSlot: row.endSlot ?? null,
    usualWeight: row.usualWeight ?? 30,
    finalWeight: row.finalWeight ?? 70,
    status: row.status || '开课'
  })
  dialogVisible.value = true
}

async function submitForm() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    const payload = { ...form }
    // 若先修课程ID为空，则不传或设置为null
    if (!payload.prereqCourseId) payload.prereqCourseId = null
    if (isEdit.value) {
      await updateCourse(editingId.value, payload)
      ElMessage.success('课程信息已更新')
    } else {
      await createCourse(payload)
      ElMessage.success('课程创建成功')
    }
    dialogVisible.value = false
    loadData()
  } finally {
    saving.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确认删除课程「${row.courseName}」吗？`, '删除确认', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  await deleteCourse(row.courseId)
  ElMessage.success('已删除')
  loadData()
}

onMounted(loadData)
</script>
