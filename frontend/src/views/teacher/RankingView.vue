<template>
  <div class="page-container">
    <div class="page-card">
      <h2 class="page-title">课程排名</h2>
      <div class="toolbar">
        <el-select v-model="selectedCourseId" placeholder="选择课程" style="width: 320px" filterable clearable>
          <el-option v-for="c in courses" :key="c.courseId" :label="`${c.courseName} (${c.courseCode || c.courseId})`" :value="c.courseId" />
        </el-select>
        <el-input v-model="semester" placeholder="学期（可选）" style="width: 200px" clearable />
        <el-button type="primary" @click="loadRanking" :loading="loading" :disabled="!selectedCourseId">查询排名</el-button>
        <div class="toolbar-spacer"></div>
        <span class="muted">共 {{ rows.length }} 人</span>
      </div>

      <el-table :data="rows" border stripe v-loading="loading">
        <el-table-column label="排名" width="80">
          <template #default="{ row, $index }">
            <el-tag v-if="row.rank && row.rank <= 3" :type="['danger','warning','success'][row.rank - 1]" effect="dark">{{ row.rank }}</el-tag>
            <span v-else>{{ row.rank ?? $index + 1 }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="studentNo" label="学号" width="140" />
        <el-table-column prop="studentName" label="姓名" width="120" />
        <el-table-column prop="className" label="班级" min-width="140" />
        <el-table-column prop="score" label="成绩" width="100">
          <template #default="{ row }">
            <span :class="Number(row.score) < 60 ? 'score-fail' : 'score-pass'">{{ row.score ?? '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="examType" label="考试类型" width="120">
          <template #default="{ row }">{{ row.examType || '-' }}</template>
        </el-table-column>
      </el-table>
      <div class="muted" style="margin-top: 12px;">排名按后端返回顺序展示（通常为成绩降序）。</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { listCourses, getRanking } from '@/api'

const courses = ref([])
const selectedCourseId = ref(null)
const semester = ref('2025-2026-1')
const rows = ref([])
const loading = ref(false)

async function loadCourses() {
  const res = await listCourses({ page: 1, size: 200 })
  const data = res.data || {}
  courses.value = Array.isArray(data) ? data : (data.list || [])
}

async function loadRanking() {
  if (!selectedCourseId.value) return
  loading.value = true
  try {
    const params = { courseId: selectedCourseId.value }
    if (semester.value) params.semester = semester.value
    const res = await getRanking(params)
    const data = res.data || []
    const list = Array.isArray(data) ? data : (data.list || [])
    const current = list[0]?.semester || semester.value
    if (current) semester.value = current
    rows.value = list.map((r) => ({
      ...r,
      studentNo: r.studentNo ?? r.studentNumber ?? '',
      studentName: r.studentName ?? r.name ?? '',
      className: r.className ?? '',
      rank: r.ranking ?? r.rank
    }))
  } finally {
    loading.value = false
  }
}

onMounted(loadCourses)
</script>

<style scoped>
.score-pass { color: #67c23a; font-weight: 600; }
.score-fail { color: #f56c6c; font-weight: 600; }
</style>
