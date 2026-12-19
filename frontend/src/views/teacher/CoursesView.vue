<template>
  <div class="page-container">
    <div class="page-card">
      <h2 class="page-title">我的课程</h2>
      <div class="toolbar">
        <el-input v-model="filters.semester" placeholder="学期（可选）" style="width: 200px" clearable />
        <el-input v-model="filters.keyword" placeholder="课程名称关键字" style="width: 220px" clearable />
        <el-button type="primary" @click="loadData" :loading="loading">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div class="toolbar-spacer"></div>
        <span class="muted">共 {{ rows.length }} 门课程</span>
      </div>

      <el-table :data="rows" border stripe v-loading="loading">
        <el-table-column prop="courseId" label="课程ID" width="90" />
        <el-table-column prop="courseCode" label="课程代码" width="140" />
        <el-table-column prop="courseName" label="课程名称" min-width="160" />
        <el-table-column prop="credit" label="学分" width="80" />
        <el-table-column prop="classHours" label="学时" width="80" />
        <el-table-column prop="semester" label="学期" width="130" />
        <el-table-column prop="capacity" label="容量" width="80" />
        <el-table-column prop="enrolledCount" label="已选人数" width="100" />
        <el-table-column label="上课时间" min-width="160">
          <template #default="{ row }">
            <span>{{ formatSchedule(row) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === '开课' || row.status === 'OPEN' || row.status === 1 ? 'success' : 'info'">
              {{ formatStatus(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
      <div class="muted" style="margin-top: 12px;">
        说明：教师端“我的课程”按当前登录教师过滤，只显示本人所授课程。
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { listCourses } from '@/api'

const loading = ref(false)
const rows = ref([])
const filters = reactive({ semester: '', keyword: '' })

function formatSchedule(row) {
  const weekdayMap = { 1: '周一', 2: '周二', 3: '周三', 4: '周四', 5: '周五', 6: '周六', 7: '周日' }
  const w = weekdayMap[row.weekday] || (row.weekday ? `周${row.weekday}` : '')
  if (!w && !row.startSlot) return '-'
  const slots = row.startSlot && row.endSlot ? `第${row.startSlot}-${row.endSlot}节` : ''
  return [w, slots].filter(Boolean).join(' ')
}
function formatStatus(status) {
  if (status === '开课' || status === 'OPEN' || status === 1) return '开课'
  if (status === '停开' || status === 'CLOSED' || status === 0) return '停开'
  return status || '-'
}

async function loadData() {
  loading.value = true
  try {
    const params = { page: 1, size: 200 }
    if (filters.semester) params.semester = filters.semester
    if (filters.keyword) params.keyword = filters.keyword
    const res = await listCourses(params)
    const data = res.data || {}
    rows.value = Array.isArray(data) ? data : (data.list || [])
  } finally {
    loading.value = false
  }
}

function reset() {
  filters.semester = ''
  filters.keyword = ''
  loadData()
}

onMounted(loadData)
</script>
