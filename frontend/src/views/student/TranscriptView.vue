<template>
  <div class="page-container">
    <div class="page-card">
      <h2 class="page-title">我的成绩单</h2>
      <div class="toolbar">
        <el-input v-model="filters.semester" placeholder="学期（可选，如 2025-2026-1）" style="width: 260px" clearable />
        <el-button type="primary" @click="loadData" :loading="loading">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div class="toolbar-spacer"></div>
        <span class="muted">共 {{ rows.length }} 条成绩记录</span>
      </div>

      <el-table :data="rows" border stripe v-loading="loading" show-summary :summary-method="summaryMethod">
        <el-table-column type="index" label="序号" width="70" />
        <el-table-column prop="courseName" label="课程名称" min-width="180" />
        <el-table-column prop="courseCode" label="课程代码" width="140" />
        <el-table-column prop="credit" label="学分" width="90" />
        <el-table-column prop="semester" label="学期" width="140" />
        <el-table-column prop="score" label="成绩" width="100">
          <template #default="{ row }">
            <span :class="scoreClass(row.score)">{{ row.score ?? '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="gradePoint" label="绩点" width="90">
          <template #default="{ row }">
            {{ row.gradePoint ?? calcGpa(row.score) }}
          </template>
        </el-table-column>
        <el-table-column prop="examType" label="考试类型" width="120">
          <template #default="{ row }">{{ row.examType || '-' }}</template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { getTranscript } from '@/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const loading = ref(false)
const rows = ref([])
const filters = reactive({ semester: '' })

async function loadData() {
  loading.value = true
  try {
    const params = {}
    if (filters.semester) params.semester = filters.semester
    // 管理员可传 studentId；学生端后端按当前登录用户识别，传不传都兼容
    if (userStore.role === 'STUDENT' && userStore.userId) params.studentId = userStore.userId
    const res = await getTranscript(params)
    rows.value = res.data || []
  } finally {
    loading.value = false
  }
}

function reset() {
  filters.semester = ''
  loadData()
}

function calcGpa(score) {
  if (score === null || score === undefined || score === '') return '-'
  const s = Number(score)
  if (Number.isNaN(s)) return '-'
  if (s >= 90) return '4.0'
  if (s >= 85) return '3.7'
  if (s >= 82) return '3.3'
  if (s >= 78) return '3.0'
  if (s >= 75) return '2.7'
  if (s >= 72) return '2.3'
  if (s >= 68) return '2.0'
  if (s >= 64) return '1.5'
  if (s >= 60) return '1.0'
  if (s >= 50) return '0.5'
  return '0'
}

function scoreClass(score) {
  if (score === null || score === undefined || score === '') return ''
  return Number(score) < 60 ? 'score-fail' : 'score-pass'
}

function summaryMethod({ columns, data }) {
  const sums = []
  columns.forEach((col, index) => {
    if (index === 0) { sums[index] = '汇总'; return }
    if (col.property === 'credit') {
      const total = data.reduce((acc, row) => acc + (Number(row.credit) || 0), 0)
      sums[index] = total ? `总学分 ${total}` : '-'
      return
    }
    if (col.property === 'score') {
      const valid = data.filter((r) => r.score !== null && r.score !== undefined && r.score !== '')
      if (!valid.length) { sums[index] = '-'; return }
      const avg = valid.reduce((acc, r) => acc + Number(r.score || 0), 0) / valid.length
      sums[index] = `平均分 ${avg.toFixed(1)}`
      return
    }
    sums[index] = ''
  })
  return sums
}

onMounted(loadData)
</script>

<style scoped>
.score-pass { color: #67c23a; font-weight: 600; }
.score-fail { color: #f56c6c; font-weight: 600; }
</style>
