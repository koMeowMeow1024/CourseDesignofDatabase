<template>
  <div class="page-container">
    <div class="page-card">
      <h2 class="page-title">统计与预警</h2>
      <div class="toolbar">
        <el-button type="primary" @click="loadAll" :loading="loading">刷新统计</el-button>
        <div class="toolbar-spacer"></div>
        <span class="muted">数据来源：/api/stat/overview、/api/stat/enroll、/api/stat/warnings</span>
      </div>

      <div class="stat-cards">
        <div class="stat-card">
          <div class="label">学生总数</div>
          <div class="value">{{ overview.studentCount ?? '-' }}</div>
        </div>
        <div class="stat-card">
          <div class="label">课程总数</div>
          <div class="value">{{ overview.courseCount ?? '-' }}</div>
        </div>
        <div class="stat-card">
          <div class="label">选课记录数</div>
          <div class="value">{{ overview.enrollmentCount ?? '-' }}</div>
        </div>
        <div class="stat-card">
          <div class="label">预警人数</div>
          <div class="value warn">{{ warningRows.length }}</div>
        </div>
      </div>

      <el-row :gutter="16">
        <el-col :span="12">
          <div class="section-block">
            <div class="section-header">
              <h3>按课程选课统计</h3>
              <el-input v-model="enrollSemester" placeholder="学期筛选（可选）" style="width: 180px" clearable @change="loadEnrollStat" />
            </div>
            <el-table :data="enrollRows" border stripe size="small" v-loading="loading" max-height="420">
              <el-table-column prop="courseName" label="课程名称" min-width="160" />
              <el-table-column prop="teacherName" label="教师" width="100" />
              <el-table-column prop="capacity" label="容量" width="80" />
              <el-table-column prop="enrolledCount" label="已选人数" width="100" />
              <el-table-column label="选课率" width="100">
                <template #default="{ row }">
                  {{ rate(row) }}
                </template>
              </el-table-column>
            </el-table>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="section-block">
            <div class="section-header">
              <h3>学业预警名单</h3>
              <el-tag type="danger" effect="plain">{{ warningRows.length }} 人</el-tag>
            </div>
            <el-table :data="warningRows" border stripe size="small" v-loading="loading" max-height="420">
              <el-table-column prop="studentNo" label="学号" width="130" />
              <el-table-column prop="studentName" label="姓名" width="100" />
              <el-table-column prop="className" label="班级" min-width="120" />
              <el-table-column prop="failedCredits" label="不及格学分" width="100" />
              <el-table-column prop="level" label="等级" width="90">
                <template #default="{ row }">
                  <el-tag :type="levelType(row.level)" size="small">{{ row.level || '预警' }}</el-tag>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { getOverview, getEnrollStat, getWarnings } from '@/api'

const loading = ref(false)
const overview = ref({})
const enrollRows = ref([])
const warningRows = ref([])
const enrollSemester = ref('')

function rate(row) {
  const cap = Number(row.capacity || 0)
  const n = Number(row.enrolledCount || 0)
  if (!cap) return '-'
  return `${Math.round((n / cap) * 100)}%`
}
function levelType(level) {
  if (!level) return 'warning'
  const s = String(level)
  if (s.includes('严重') || s.includes('红')) return 'danger'
  if (s.includes('中')) return 'warning'
  return 'info'
}

async function loadOverview() {
  const res = await getOverview()
  overview.value = res.data || {}
}
async function loadEnrollStat() {
  const params = {}
  if (enrollSemester.value) params.semester = enrollSemester.value
  const res = await getEnrollStat(params)
  const data = res.data || []
  enrollRows.value = Array.isArray(data) ? data : (data.list || [])
}
async function loadWarnings() {
  const res = await getWarnings()
  const data = res.data || []
  warningRows.value = Array.isArray(data) ? data : (data.list || [])
}

async function loadAll() {
  loading.value = true
  try {
    await Promise.allSettled([loadOverview(), loadEnrollStat(), loadWarnings()])
  } finally {
    loading.value = false
  }
}

onMounted(loadAll)
</script>

<style scoped>
.section-block {
  background: #fff;
}
.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 8px 0 12px;
}
.section-header h3 {
  margin: 0;
  font-size: 16px;
  color: #303133;
}
.stat-card .value.warn {
  color: #e6a23c;
}
</style>
