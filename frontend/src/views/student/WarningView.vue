<template>
  <div class="page-container">
    <div class="page-card">
      <h2 class="page-title">我的预警</h2>
      <div class="hint-box">
        学业预警由系统根据成绩与不及格学分等规则生成。以下展示与你相关的预警记录（以后端 /api/stat/warnings 返回为准）。
      </div>
      <div class="toolbar">
        <el-button type="primary" @click="loadData" :loading="loading">刷新</el-button>
        <div class="toolbar-spacer"></div>
        <span class="muted">共 {{ rows.length }} 条记录</span>
      </div>

      <el-empty v-if="!loading && rows.length === 0" description="暂无预警记录，继续保持！" />

      <el-table v-else :data="rows" border stripe v-loading="loading">
        <el-table-column type="index" label="序号" width="70" />
        <el-table-column prop="studentName" label="姓名" width="120" />
        <el-table-column prop="studentNo" label="学号" width="140" />
        <el-table-column prop="className" label="班级" min-width="140" />
        <el-table-column prop="warningType" label="预警类型" width="140">
          <template #default="{ row }">
            <el-tag type="danger" effect="light">{{ row.warningType || '学业预警' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="failedCredits" label="不及格学分" width="120" />
        <el-table-column prop="gpa" label="平均绩点" width="100" />
        <el-table-column prop="level" label="预警等级" width="120">
          <template #default="{ row }">
            <el-tag :type="levelType(row.level)">{{ row.level || '一般' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="说明" min-width="180" show-overflow-tooltip />
        <el-table-column prop="createTime" label="生成时间" width="170" />
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { getWarnings } from '@/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const loading = ref(false)
const rows = ref([])

function levelType(level) {
  if (!level) return 'warning'
  if (String(level).includes('严重') || String(level).includes('红')) return 'danger'
  if (String(level).includes('中')) return 'warning'
  return 'info'
}

async function loadData() {
  loading.value = true
  try {
    // 学生端传自己的 userId 作为 studentId 过滤（若后端支持）；后端也可能按 token 自动过滤
    const params = {}
    if (userStore.role === 'STUDENT' && userStore.userId) params.studentId = userStore.userId
    const res = await getWarnings(params)
    const data = res.data || []
    // 兼容后端返回 {list,total} 或直接数组
    rows.value = Array.isArray(data) ? data : (data.list || [])
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>
