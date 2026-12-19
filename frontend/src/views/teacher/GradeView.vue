<template>
  <div class="page-container">
    <div class="page-card">
      <h2 class="page-title">成绩录入</h2>
      <div class="hint-box">
        选择课程后加载该课程的选课/成绩名单，在表格中填写成绩并提交。成绩将调用后端 <code>/api/grade/record</code>（事务处理）。
      </div>

      <div class="toolbar">
        <el-select v-model="selectedCourseId" placeholder="选择课程" style="width: 320px" filterable clearable @change="onCourseChange">
          <el-option
            v-for="c in courses"
            :key="c.courseId"
            :label="`${c.courseName} (${c.courseCode || c.courseId})`"
            :value="c.courseId"
          />
        </el-select>
        <el-input v-model="semester" placeholder="学期（用于排名/筛选，可选）" style="width: 200px" clearable />
        <el-button type="primary" @click="loadRoster" :loading="loadingRoster" :disabled="!selectedCourseId">加载名单</el-button>
        <div class="toolbar-spacer"></div>
        <span class="muted" v-if="selectedCourseId">当前课程：{{ currentCourseName }}</span>
      </div>

      <el-table :data="roster" border stripe v-loading="loadingRoster">
        <el-table-column type="index" label="序号" width="70" />
        <el-table-column prop="enrollmentId" label="选课记录ID" width="110" />
        <el-table-column prop="studentNo" label="学号" width="140" />
        <el-table-column prop="studentName" label="姓名" width="120" />
        <el-table-column prop="className" label="班级" min-width="140" />
        <el-table-column prop="score" label="当前成绩" width="100">
          <template #default="{ row }">
            <span>{{ row.score ?? '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="录入成绩" width="160">
          <template #default="{ row }">
            <el-input-number v-model="row._newScore" :min="0" :max="100" :precision="1" :step="1" controls-position="right" style="width: 120px" />
          </template>
        </el-table-column>
        <el-table-column label="考试类型" width="140">
          <template #default="{ row }">
            <el-select v-model="row._examType" placeholder="类型" style="width: 110px">
              <el-option label="期末" value="期末" />
              <el-option label="平时" value="平时" />
              <el-option label="补考" value="补考" />
              <el-option label="重修" value="重修" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" :loading="savingId === row.enrollmentId" @click="saveScore(row)">保存</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="muted" style="margin-top: 12px;">
        提示：名单数据优先从课程排名接口获取（含选课记录与成绩）；若后端未提供排名数据，可在后端补充对应查询接口。
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listCourses, getRanking, recordGrade } from '@/api'

const courses = ref([])
const selectedCourseId = ref(null)
const semester = ref('2025-2026-1')
const roster = ref([])
const loadingRoster = ref(false)
const savingId = ref(null)

const currentCourseName = computed(() => {
  const c = courses.value.find((x) => x.courseId === selectedCourseId.value)
  return c ? c.courseName : ''
})

async function loadCourses() {
  const res = await listCourses({ page: 1, size: 200 })
  const data = res.data || {}
  courses.value = Array.isArray(data) ? data : (data.list || [])
}

function onCourseChange() {
  roster.value = []
  if (selectedCourseId.value) loadRoster()
}

async function loadRoster() {
  if (!selectedCourseId.value) return
  loadingRoster.value = true
  try {
    // includeUngraded：未出成绩的已选学生也要出现在名单里，否则第一次录入成绩时根本找不到学生
    const params = { courseId: selectedCourseId.value, includeUngraded: true }
    if (semester.value) params.semester = semester.value
    const res = await getRanking(params)
    const data = res.data || []
    const list = Array.isArray(data) ? data : (data.list || [])
    const current = list[0]?.semester || semester.value
    if (current) semester.value = current
    // 规范化字段，兼容不同命名
    roster.value = list.map((r) => ({
      ...r,
      enrollmentId: r.enrollmentId ?? r.enrollId ?? r.id,
      studentNo: r.studentNo ?? r.studentNumber ?? '',
      studentName: r.studentName ?? r.name ?? '',
      className: r.className ?? '',
      score: r.score ?? null,
      _newScore: r.score ?? 0,
      _examType: r.examType || '期末'
    }))
  } finally {
    loadingRoster.value = false
  }
}

async function saveScore(row) {
  if (!row.enrollmentId) {
    ElMessage.error('缺少选课记录ID，无法录入成绩')
    return
  }
  if (row._newScore === null || row._newScore === undefined || row._newScore === '') {
    ElMessage.warning('请先填写成绩')
    return
  }
  savingId.value = row.enrollmentId
  try {
    await recordGrade({
      enrollmentId: row.enrollmentId,
      score: Number(row._newScore),
      examType: row._examType || '期末'
    })
    ElMessage.success(`已保存 ${row.studentName || ''} 的成绩`)
    await loadRoster()
  } finally {
    savingId.value = null
  }
}

onMounted(async () => {
  await loadCourses()
})
</script>
