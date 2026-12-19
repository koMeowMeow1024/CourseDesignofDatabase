<template>
  <div class="page-container">
    <div class="page-card">
      <h2 class="page-title">选课与我的课程</h2>
      <div class="hint-box">
        当前学期：
        <el-input v-model="semester" style="width: 180px; margin: 0 8px" placeholder="如 2025-2026-2" />
        <el-button type="primary" @click="loadAll" :loading="loading">刷新数据</el-button>
        <span class="muted" style="margin-left: 8px;">说明：选课/退课会调用后端事务接口，容量、先修、冲突等限制以后端校验为准。</span>
      </div>

      <el-tabs v-model="activeTab">
        <el-tab-pane label="可选课程" name="available">
          <div class="toolbar">
            <el-input v-model="keyword" placeholder="搜索课程名称/教师" clearable style="width: 260px" />
            <div class="toolbar-spacer"></div>
            <span class="muted">共 {{ filteredAvailable.length }} 门可选课程</span>
          </div>
          <el-table :data="filteredAvailable" border stripe v-loading="loading">
            <el-table-column prop="courseId" label="课程ID" width="90" />
            <el-table-column prop="courseName" label="课程名称" min-width="160" />
            <el-table-column prop="teacherName" label="授课教师" width="120" />
            <el-table-column prop="credit" label="学分" width="80" />
            <el-table-column label="容量" width="120">
              <template #default="{ row }">
                <span>{{ row.enrolledCount ?? '-' }} / {{ row.capacity ?? '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="可选状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.available === false ? 'info' : 'success'">
                  {{ row.available === false ? '不可选' : '可选' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button
                  type="primary"
                  size="small"
                  :disabled="row.available === false"
                  :loading="actionLoadingId === row.courseId"
                  @click="handleEnroll(row)"
                >
                  选课
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="我的已选课程" name="mine">
          <div class="toolbar">
            <div class="toolbar-spacer"></div>
            <span class="muted">共 {{ myCourses.length }} 条选课记录</span>
          </div>
          <el-table :data="myCourses" border stripe v-loading="loading">
            <el-table-column prop="enrollmentId" label="选课记录ID" width="110" />
            <el-table-column prop="courseName" label="课程名称" min-width="160" />
            <el-table-column prop="credit" label="学分" width="80" />
            <el-table-column prop="status" label="状态" width="120">
              <template #default="{ row }">
                <el-tag :type="statusTagType(row.status)">{{ statusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="score" label="成绩" width="100">
              <template #default="{ row }">
                <span>{{ row.score ?? '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button
                  type="danger"
                  size="small"
                  plain
                  :disabled="!canDrop(row)"
                  :loading="dropLoadingId === row.enrollmentId"
                  @click="handleDrop(row)"
                >
                  退课
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAvailableCourses, getMyEnrollments, enrollCourse, dropCourse } from '@/api'

const semester = ref('2025-2026-1')
const activeTab = ref('available')
const loading = ref(false)
const keyword = ref('')
const availableCourses = ref([])
const myCourses = ref([])
const actionLoadingId = ref(null)
const dropLoadingId = ref(null)

const filteredAvailable = computed(() => {
  const k = keyword.value.trim().toLowerCase()
  if (!k) return availableCourses.value
  return availableCourses.value.filter((c) => {
    const name = String(c.courseName || '').toLowerCase()
    const teacher = String(c.teacherName || '').toLowerCase()
    return name.includes(k) || teacher.includes(k)
  })
})

function statusText(status) {
  const map = { '已选': '已选课', '已退': '已退课' }
  return map[status] || status || '-'
}
function statusTagType(status) {
  const map = { '已选': 'success', '已退': 'info' }
  return map[status] || 'info'
}
function canDrop(row) {
  // 后端 status 取值为 已选 / 已退（与数据库 ENUM 一致）
  if (row.status && row.status !== '已选') return false
  if (row.score !== null && row.score !== undefined && row.score !== '') return false
  return true
}

async function loadAvailable() {
  const res = await getAvailableCourses({ semester: semester.value })
  availableCourses.value = res.data || []
}
async function loadMine() {
  const res = await getMyEnrollments({ semester: semester.value })
  myCourses.value = res.data || []
}
async function loadAll() {
  loading.value = true
  try {
    await Promise.all([loadAvailable(), loadMine()])
  } finally {
    loading.value = false
  }
}

async function handleEnroll(row) {
  try {
    await ElMessageBox.confirm(`确认选择课程「${row.courseName}」吗？`, '选课确认', {
      type: 'info',
      confirmButtonText: '确认选课',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  actionLoadingId.value = row.courseId
  try {
    await enrollCourse({ courseId: row.courseId, semester: semester.value })
    ElMessage.success('选课成功')
    await loadAll()
    activeTab.value = 'mine'
  } finally {
    actionLoadingId.value = null
  }
}

async function handleDrop(row) {
  try {
    await ElMessageBox.confirm(`确认退选课程「${row.courseName}」吗？退课后名额将释放。`, '退课确认', {
      type: 'warning',
      confirmButtonText: '确认退课',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  dropLoadingId.value = row.enrollmentId
  try {
    await dropCourse({ enrollmentId: row.enrollmentId })
    ElMessage.success('退课成功')
    await loadAll()
  } finally {
    dropLoadingId.value = null
  }
}

onMounted(loadAll)
</script>
