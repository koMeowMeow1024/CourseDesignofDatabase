<template>
  <div class="page-container">
    <div class="page-card">
      <h2 class="page-title">成绩录入</h2>
      <div class="hint-box">
        选择课程后可设置本课程结算规则（默认平时 30% + 期末 70%）。录入时可分别填写平时分、期末分，选择“总评”会按规则自动计算最终成绩；补考/重修直接记为最终成绩。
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
        <el-input v-model="semester" placeholder="学期（用于筛选，可选）" style="width: 200px" clearable />
        <el-button type="primary" @click="loadRoster" :loading="loadingRoster" :disabled="!selectedCourseId">加载名单</el-button>
        <div class="toolbar-spacer"></div>
        <span class="muted" v-if="selectedCourseId">当前课程：{{ currentCourseName }}</span>
      </div>

      <div class="rule-box" v-if="selectedCourseId">
        <span class="rule-title">结算规则</span>
        <span class="muted">平时</span>
        <el-input-number v-model="rule.usualWeight" :min="0" :max="100" :step="5" controls-position="right" style="width: 110px" />
        <span class="muted">%</span>
        <span class="muted" style="margin-left:8px">期末</span>
        <el-input-number v-model="rule.finalWeight" :min="0" :max="100" :step="5" controls-position="right" style="width: 110px" />
        <span class="muted">%</span>
        <el-button type="primary" plain @click="saveRule" :loading="savingRule">保存规则</el-button>
        <span class="muted">最终成绩 = 平时 × {{ rule.usualWeight ?? 0 }}% + 期末 × {{ rule.finalWeight ?? 0 }}%</span>
      </div>

      <el-table :data="roster" border stripe v-loading="loadingRoster">
        <el-table-column type="index" label="序号" width="60" />
        <el-table-column prop="studentNo" label="学号" width="130" />
        <el-table-column prop="studentName" label="姓名" width="100" />
        <el-table-column prop="className" label="班级" min-width="140" />
        <el-table-column label="当前平时" width="90">
          <template #default="{ row }">{{ row.usualScore ?? '-' }}</template>
        </el-table-column>
        <el-table-column label="当前期末" width="90">
          <template #default="{ row }">{{ row.finalScore ?? '-' }}</template>
        </el-table-column>
        <el-table-column label="最终成绩" width="90">
          <template #default="{ row }">
            <span :class="scoreClass(row.score)">{{ row.score ?? '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="examType" label="类型" width="80">
          <template #default="{ row }">{{ row.examType || '-' }}</template>
        </el-table-column>
        <el-table-column label="平时分" width="130">
          <template #default="{ row }">
            <el-input-number v-model="row._usualScore" :min="0" :max="100" :precision="1" :step="1" controls-position="right" style="width: 110px" :disabled="isRetake(row)" />
          </template>
        </el-table-column>
        <el-table-column label="期末分" width="130">
          <template #default="{ row }">
            <el-input-number v-model="row._finalScore" :min="0" :max="100" :precision="1" :step="1" controls-position="right" style="width: 110px" />
          </template>
        </el-table-column>
        <el-table-column label="录入类型" width="130">
          <template #default="{ row }">
            <el-select v-model="row._examType" placeholder="类型" style="width: 110px">
              <el-option label="总评" value="总评" />
              <el-option label="平时" value="平时" />
              <el-option label="期末" value="期末" />
              <el-option label="补考" value="补考" />
              <el-option label="重修" value="重修" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="预览" width="90">
          <template #default="{ row }">
            <span class="muted">{{ previewScore(row) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="submitOne(row)" :loading="row._saving">保存</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <span class="muted">共 {{ roster.length }} 人</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute } from 'vue-router'
import { getRanking, listCourses, recordGrade, updateCourseWeights } from '../../api'

const route = useRoute()
const courses = ref([])
const selectedCourseId = ref(null)
const semester = ref('')
const roster = ref([])
const loadingRoster = ref(false)
const savingRule = ref(false)
const rule = ref({ usualWeight: 30, finalWeight: 70 })

const currentCourseName = computed(() => {
  const c = courses.value.find(x => x.courseId === selectedCourseId.value)
  return c ? c.courseName : ''
})

function isRetake(row) {
  return row._examType === '补考' || row._examType === '重修'
}

function previewScore(row) {
  if (row._examType === '补考' || row._examType === '重修') {
    return row._finalScore ?? row._usualScore ?? '-'
  }
  const u = row._usualScore
  const f = row._finalScore
  if (u == null || f == null) return '-'
  const uw = Number(rule.value.usualWeight ?? 30)
  const fw = Number(rule.value.finalWeight ?? 70)
  const v = (Number(u) * uw + Number(f) * fw) / 100
  return Math.round(v * 100) / 100
}

function scoreClass(score) {
  if (score === null || score === undefined) return ''
  return Number(score) < 60 ? 'score-bad' : 'score-good'
}

function applyCourseRule(courseId) {
  const c = courses.value.find(x => x.courseId === courseId)
  rule.value.usualWeight = c?.usualWeight ?? 30
  rule.value.finalWeight = c?.finalWeight ?? 70
}

async function loadCourses() {
  try {
    const res = await listCourses({ page: 1, size: 200 })
    courses.value = res.data?.records || []
    const qCourseId = route.query.courseId ? Number(route.query.courseId) : null
    const qSemester = route.query.semester ? String(route.query.semester) : ''
    if (qSemester) semester.value = qSemester
    if (qCourseId && courses.value.some(c => c.courseId === qCourseId)) {
      selectedCourseId.value = qCourseId
    } else if (!selectedCourseId.value && courses.value.length > 0) {
      selectedCourseId.value = courses.value[0].courseId
    }
    applyCourseRule(selectedCourseId.value)
    if (selectedCourseId.value) {
      await loadRoster()
    }
  } catch (e) {
    ElMessage.error(e.normalizedMessage || e.message || '加载课程失败')
  }
}

function onCourseChange() {
  applyCourseRule(selectedCourseId.value)
  loadRoster()
}

async function saveRule() {
  if (!selectedCourseId.value) return
  const uw = Number(rule.value.usualWeight)
  const fw = Number(rule.value.finalWeight)
  if (uw + fw !== 100) {
    ElMessage.warning('平时权重与期末权重之和必须为 100')
    return
  }
  savingRule.value = true
  try {
    const res = await updateCourseWeights(selectedCourseId.value, { usualWeight: uw, finalWeight: fw })
    const updated = res.data
    const idx = courses.value.findIndex(c => c.courseId === selectedCourseId.value)
    if (idx >= 0 && updated) courses.value[idx] = { ...courses.value[idx], ...updated }
    ElMessage.success('结算规则已保存')
  } catch (e) {
    ElMessage.error(e.normalizedMessage || e.message || '保存规则失败')
  } finally {
    savingRule.value = false
  }
}

async function loadRoster() {
  if (!selectedCourseId.value) {
    ElMessage.warning('请先选择课程')
    return
  }
  loadingRoster.value = true
  try {
    const params = { courseId: selectedCourseId.value, includeUngraded: true }
    if (semester.value && semester.value.trim()) params.semester = semester.value.trim()
    const res = await getRanking(params)
    const list = res.data || []
    roster.value = list.map(r => ({
      ...r,
      _usualScore: r.usualScore ?? null,
      _finalScore: r.finalScore ?? null,
      _examType: r.examType === '补考' || r.examType === '重修' ? r.examType : '总评',
      _saving: false
    }))
  } catch (e) {
    ElMessage.error(e.normalizedMessage || e.message || '加载名单失败')
  } finally {
    loadingRoster.value = false
  }
}

async function submitOne(row) {
  if (!row.enrollmentId) return
  const examType = row._examType || '总评'
  let usualScore = row._usualScore
  let finalScore = row._finalScore

  if (examType === '总评') {
    if (usualScore === null || usualScore === undefined || finalScore === null || finalScore === undefined) {
      ElMessage.warning('总评需同时填写平时分和期末分')
      return
    }
  } else if (examType === '平时') {
    if (usualScore === null || usualScore === undefined) { ElMessage.warning('请填写平时分'); return }
    finalScore = null
  } else if (examType === '期末') {
    if (finalScore === null || finalScore === undefined) { ElMessage.warning('请填写期末分'); return }
    usualScore = null
  } else {
    // 补考/重修：用最终成绩一个框
    const v = finalScore ?? usualScore
    if (v === null || v === undefined) { ElMessage.warning('请填写补考/重修成绩'); return }
    finalScore = v
    usualScore = null
  }

  row._saving = true
  try {
    await recordGrade({ enrollmentId: row.enrollmentId, usualScore, finalScore, examType })
    ElMessage.success('成绩已保存')
    await loadRoster()
  } catch (e) {
    ElMessage.error(e.normalizedMessage || e.message || '保存失败')
  } finally {
    row._saving = false
  }
}

onMounted(() => {
  loadCourses()
})
</script>

<style scoped>
.toolbar { display: flex; align-items: center; gap: 12px; margin-bottom: 14px; flex-wrap: wrap; }
.toolbar-spacer { flex: 1; }
.pager { display: flex; justify-content: flex-end; padding-top: 12px; }
.muted { color: #64748b; font-size: 13px; }
.rule-box { display: flex; align-items: center; gap: 10px; margin-bottom: 14px; padding: 12px 14px; background: #f8fafc; border: 1px solid #e2e8f0; border-radius: 8px; flex-wrap: wrap; }
.rule-title { font-weight: 600; color: #334155; margin-right: 6px; }
.score-good { color: #16a34a; font-weight: 600; }
.score-bad { color: #dc2626; font-weight: 600; }
</style>
