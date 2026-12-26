<template>
  <div class="page-container">
    <div class="page-card">
      <h2 class="page-title">所教课程花名册</h2>
      <div class="hint-box">以下为所选学期中，修读你所授课程的学生，按课程分组展示。点击课程右上角的“导出”可下载该课程花名册。</div>
      <div class="toolbar">
        <el-input v-model="semester" placeholder="学期（如 2025-2026-1）" style="width: 220px" clearable />
        <el-button type="primary" @click="loadData" :loading="loading">查询</el-button>
        <el-button @click="resetSemester">本学期</el-button>
        <div class="toolbar-spacer"></div>
        <span class="muted">共 {{ groupCount }} 门课程 · {{ uniqueStudentCount }} 名学生</span>
      </div>

      <el-empty v-if="!loading && rows.length === 0" description="本学期暂无所教课程学生" />

      <div v-else v-for="group in groups" :key="group.courseId" class="roster-group">
        <div class="group-header">
          <span class="group-name">{{ group.courseName }}</span>
          <span class="group-code">{{ group.courseCode }}</span>
          <span class="group-count">{{ group.students.length }} 人</span>
          <el-button type="primary" :loading="exportingCourse === group.courseId" @click="exportRoster(group)">导出</el-button>
        </div>
        <el-table :data="group.students" border stripe size="small">
          <el-table-column prop="studentNo" label="学号" width="150" />
          <el-table-column prop="name" label="姓名" width="120" />
          <el-table-column prop="className" label="班级" width="160" />
          <el-table-column prop="majorName" label="专业" min-width="160" />
          <el-table-column prop="deptName" label="学院" min-width="180" />
        </el-table>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { downloadPdf, getRoster } from '@/api'

const loading = ref(false)
const exportingCourse = ref(null)
const rows = ref([])
const semester = ref('2025-2026-1')

const groups = computed(() => {
  const map = {}
  for (const r of rows.value) {
    const key = r.courseId != null ? `c${r.courseId}` : (r.courseName || '未命名课程')
    if (!map[key]) {
      map[key] = {
        courseId: r.courseId,
        courseCode: r.courseCode || '-',
        courseName: r.courseName || '未命名课程',
        students: []
      }
    }
    map[key].students.push(r)
  }
  return Object.values(map)
})
const groupCount = computed(() => groups.value.length)
const uniqueStudentCount = computed(() => new Set(rows.value.map(r => r.studentId)).size)

async function loadData() {
  loading.value = true
  try {
    const params = semester.value ? { semester: semester.value.trim() } : {}
    const res = await getRoster(params)
    const data = res.data || []
    rows.value = Array.isArray(data) ? data : []
  } catch {
    rows.value = []
  } finally {
    loading.value = false
  }
}

function resetSemester() {
  semester.value = '2025-2026-1'
  loadData()
}

async function exportRoster(group) {
  if (group.courseId == null) {
    ElMessage.warning('该课程缺少课程编号，无法导出')
    return
  }
  exportingCourse.value = group.courseId
  try {
    const params = { courseId: group.courseId }
    if (semester.value) params.semester = semester.value.trim()
    await downloadPdf('/teacher/roster/export/course', params, '花名册.pdf')
    ElMessage.success('花名册已导出')
  } catch (e) {
    if (e && e.exportMessage) ElMessage.error(e.message || '导出失败')
  } finally {
    exportingCourse.value = null
  }
}

onMounted(loadData)
</script>

<style scoped>
.hint-box {
  margin: 6px 0 14px;
  padding: 10px 12px;
  background: #f5f7fa;
  border-radius: 4px;
  color: #606266;
  font-size: 13px;
}
.toolbar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 16px;
}
.toolbar-spacer { flex: 1; }
.muted { color: #909399; font-size: 13px; }
.roster-group { margin-bottom: 20px; }
.group-header {
  display: flex;
  align-items: baseline;
  gap: 12px;
  margin-bottom: 8px;
}
.group-name { font-weight: 700; font-size: 15px; color: #303133; }
.group-code { color: #909399; font-size: 12px; }
.group-count { margin-left: auto; color: #409eff; font-size: 13px; }
.group-header .el-button { margin-left: 16px; }
</style>
