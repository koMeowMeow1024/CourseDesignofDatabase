<template>
  <div class="page-container">
    <div class="page-card">
      <h2 class="page-title">我的课表</h2>
      <div class="hint-box">
        {{ isStudent
          ? '以下为本学期已选且开课的课程，按上课星期与节次排列；退课或停开课程不显示。'
          : '以下为本学期由你授课且开课的课程，按上课星期与节次排列。' }}
      </div>
      <div class="toolbar">
        <el-input v-model="semester" placeholder="学期（如 2025-2026-1）" style="width: 220px" clearable />
        <el-button type="primary" @click="loadData" :loading="loading">查询</el-button>
        <el-button @click="resetSemester">本学期</el-button>
        <el-button :loading="exporting" @click="exportSchedule">导出课表</el-button>
        <div class="toolbar-spacer"></div>
        <el-radio-group v-model="viewMode">
          <el-radio-button label="week">周视图</el-radio-button>
          <el-radio-button label="list">列表视图</el-radio-button>
        </el-radio-group>
        <span class="muted">共 {{ rows.length }} 门课</span>
      </div>

      <el-empty v-if="!loading && rows.length === 0" description="本学期暂无课程安排" />

      <!-- 周视图：行=节次，列=星期，跨节次的课程合并单元格 -->
      <el-table
        v-else-if="viewMode === 'week'"
        :data="slotRows"
        border
        :span-method="spanMethod"
        v-loading="loading"
        class="schedule-table"
      >
        <el-table-column label="节次" width="150" align="center">
          <template #default="{ row }">
            <span class="slot-label">第{{ row.slot }}节</span>
            <span class="slot-time">{{ slotTime(row.slot) }}</span>
          </template>
        </el-table-column>
        <el-table-column v-for="(day, idx) in days" :key="day" :label="day" align="center" min-width="150">
          <template #default="{ row }">
            <div v-if="at(row, idx)" class="course-cell" :style="cellStyle(at(row, idx))">
              <div class="course-name">{{ at(row, idx).courseName }}</div>
              <div class="course-meta">{{ at(row, idx).teacherName || '-' }} · {{ at(row, idx).credit }} 学分</div>
              <div class="course-meta">{{ slotText(at(row, idx)) }}</div>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <!-- 列表视图：同一节次有多门课时也能完整看到 -->
      <el-table v-else :data="rows" border stripe v-loading="loading">
        <el-table-column prop="courseCode" label="课程代码" width="120" />
        <el-table-column prop="courseName" label="课程名称" min-width="180" />
        <el-table-column prop="teacherName" label="任课教师" width="120" />
        <el-table-column prop="credit" label="学分" width="80" />
        <el-table-column label="星期" width="90">
          <template #default="{ row }">{{ dayText(row.weekday) }}</template>
        </el-table-column>
        <el-table-column label="节次" width="120">
          <template #default="{ row }">{{ slotText(row) }}</template>
        </el-table-column>
        <el-table-column label="时间" min-width="180">
          <template #default="{ row }">{{ periodTime(row) }}</template>
        </el-table-column>
        <el-table-column prop="semester" label="学期" width="140" />
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { downloadPdf, getMySchedule } from '@/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const isStudent = computed(() => userStore.role !== 'TEACHER')
const days = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
const colors = [
  { bg: '#e8f3ff', border: '#a9cbff' },
  { bg: '#eafaf1', border: '#a5e3c3' },
  { bg: '#fff6e5', border: '#ffd89b' },
  { bg: '#f3eaff', border: '#d6b8ff' },
  { bg: '#e8f8fa', border: '#a4dde5' },
  { bg: '#fff0f0', border: '#ffc4c4' },
  { bg: '#f0f2f5', border: '#c9cfd8' }
]

const loading = ref(false)
const exporting = ref(false)
const rows = ref([])
const semester = ref('2025-2026-1')
const viewMode = ref('week')

const maxSlot = computed(() => {
  let max = 11 // 固定显示到晚上第 11 节
  for (const r of rows.value) {
    max = Math.max(max, Number(r.endSlot) || 0, Number(r.startSlot) || 0)
  }
  return Math.min(max, 14)
})
const slotRows = computed(() => Array.from({ length: maxSlot.value }, (_, i) => ({ slot: i + 1 })))

// 课表格子：key 为 "节次-星期下标"
const grid = computed(() => {
  const map = {}
  for (const r of rows.value) {
    const day = Number(r.weekday)
    const start = Number(r.startSlot)
    if (!day || !start || day < 1 || day > 7) continue
    map[`${start}-${day - 1}`] = r
  }
  return map
})

function at(row, dayIndex) {
  return grid.value[`${row.slot}-${dayIndex}`]
}

function spanMethod({ row, columnIndex }) {
  if (columnIndex === 0) return { rowspan: 1, colspan: 1 }
  const course = at(row, columnIndex - 1)
  if (!course) return { rowspan: 1, colspan: 1 }
  const start = Number(course.startSlot)
  const end = Number(course.endSlot) || start
  if (row.slot !== start) return { rowspan: 0, colspan: 0 }
  return { rowspan: Math.max(1, end - start + 1), colspan: 1 }
}

function cellStyle(course) {
  const c = colors[(Number(course.weekday) - 1) % colors.length] || colors[0]
  return { backgroundColor: c.bg, borderColor: c.border }
}

function dayText(weekday) {
  const n = Number(weekday)
  return n >= 1 && n <= 7 ? days[n - 1] : '-'
}

// 节次时间表：每节课 45 分钟，课间休息 10 分钟。
// 上午 8:20 起，第 3 节 10:20 起（第 1、2 节之间有 10 分钟休息，之后为大课间）；
// 下午 14:30 起共 4 节，18:00 放学；晚上 19:00 起共 3 节，21:35 结束。
const SLOT_TIMES = {
  1: '08:20-09:05', 2: '09:15-10:00',
  3: '10:20-11:05', 4: '11:15-12:00',
  5: '14:30-15:15', 6: '15:25-16:10', 7: '16:20-17:05', 8: '17:15-18:00',
  9: '19:00-19:45', 10: '19:55-20:40', 11: '20:50-21:35'
}

function slotTime(slot) {
  return SLOT_TIMES[Number(slot)] || '-'
}

function slotText(row) {
  const s = row.startSlot
  const e = row.endSlot
  if (!s) return '-'
  return e && Number(e) !== Number(s) ? `第 ${s}-${e} 节` : `第 ${s} 节`
}

function periodTime(row) {
  const s = Number(row.startSlot)
  const e = Number(row.endSlot) || s
  if (!s) return '-'
  const first = SLOT_TIMES[s] ? SLOT_TIMES[s].split('-')[0] : ''
  const last = SLOT_TIMES[e] ? SLOT_TIMES[e].split('-')[1] : ''
  return first && last ? `${first}-${last}` : slotText(row)
}

async function loadData() {
  loading.value = true
  try {
    const params = semester.value ? { semester: semester.value.trim() } : {}
    const res = await getMySchedule(params)
    const data = res.data || []
    rows.value = Array.isArray(data) ? data : []
  } catch (e) {
    rows.value = []
  } finally {
    loading.value = false
  }
}

function resetSemester() {
  semester.value = '2025-2026-1'
  loadData()
}

async function exportSchedule() {
  exporting.value = true
  try {
    const params = semester.value ? { semester: semester.value.trim() } : {}
    await downloadPdf('/schedule/my/export', params, '课表.pdf')
    ElMessage.success('课表已导出')
  } catch (e) {
    if (e && e.exportMessage) ElMessage.error(e.message || '导出失败')
  } finally {
    exporting.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.slot-label {
  display: block;
  font-weight: 600;
  color: #606266;
}
.slot-time {
  display: block;
  font-size: 11px;
  color: #909399;
}
.course-cell {
  margin: 4px 0;
  padding: 8px 10px;
  border: 1px solid;
  border-radius: 6px;
  text-align: left;
  line-height: 1.5;
}
.course-name {
  font-weight: 700;
  font-size: 14px;
  color: #303133;
}
.course-meta {
  font-size: 12px;
  color: #606266;
}
</style>
