<template>
  <div class="page-container home-page">
    <div class="welcome-card">
      <div class="welcome-left">
        <div class="welcome-hello">{{ greeting }}，{{ userStore.name || userStore.username || '同学' }}</div>
        <div class="welcome-sub">当前身份：{{ userStore.roleLabel }}　·　{{ today }}</div>
      </div>
      <div class="welcome-right">
        <el-tag type="primary" effect="dark" size="large">学生学业与选课管理系统</el-tag>
        <div class="welcome-tip">学期数据以当前教学学期（2025-2026-1）为准</div>
      </div>
    </div>

    <div class="stat-cards">
      <div class="stat-card" v-for="item in stats" :key="item.label">
        <div class="label">{{ item.label }}</div>
        <div class="value">{{ item.value }}</div>
        <div class="sub">{{ item.sub }}</div>
      </div>
    </div>

    <div class="page-card">
      <h2 class="page-title">快捷入口</h2>
      <div class="quick-grid">
        <div class="quick-card" v-for="item in shortcuts" :key="item.path" @click="go(item.path)">
          <div class="quick-title">{{ item.label }}</div>
          <div class="quick-desc">{{ item.desc }}</div>
          <div class="quick-arrow">进入 →</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getMySchedule, getOverview, getWarnings } from '@/api'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const stats = ref([])

const semester = '2025-2026-1'
const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 11) return '早上好'
  if (h < 14) return '中午好'
  if (h < 18) return '下午好'
  return '晚上好'
})
const today = computed(() =>
  new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric', weekday: 'long' })
)

const shortcutConfig = {
  STUDENT: [
    { path: '/student/courses', label: '选课与我的课程', desc: '选课、退课，查看本学期已选课程' },
    { path: '/student/schedule', label: '我的课表', desc: '按星期和节次查看本周上课安排' },
    { path: '/student/transcript', label: '我的成绩单', desc: '查看各学期课程成绩与绩点' },
    { path: '/student/warning', label: '我的预警', desc: '查看学业预警与不及格学分' }
  ],
  TEACHER: [
    { path: '/teacher/courses', label: '我的课程', desc: '查看本人所授课程与选课人数' },
    { path: '/teacher/schedule', label: '我的课表', desc: '按星期和节次查看本周授课安排' },
    { path: '/teacher/grade', label: '成绩录入', desc: '为选课学生登记或修改成绩' },
    { path: '/teacher/ranking', label: '课程排名', desc: '查看所授课程的成绩排名' },
    { path: '/teacher/roster', label: '所教课程花名册', desc: '按课程查看修读你所授课程的学生' }
  ],
  ADMIN: [
    { path: '/admin/students', label: '学生管理', desc: '维护学生、班级基础信息' },
    { path: '/admin/courses', label: '课程管理', desc: '维护课程、教师与开课状态' },
    { path: '/admin/stat', label: '统计与预警', desc: '查看全校统计与学业预警名单' }
  ]
}
const shortcuts = computed(() => shortcutConfig[userStore.role] || [])

function go(path) {
  router.push(path)
}

function card(label, value, sub) {
  return { label, value: value == null ? '-' : value, sub }
}

async function loadStats() {
  try {
    if (userStore.role === 'ADMIN') {
      const [ovRes, warnRes] = await Promise.allSettled([getOverview(), getWarnings({ semester })])
      const ov = ovRes.status === 'fulfilled' ? (ovRes.value.data || {}) : {}
      const warnings = warnRes.status === 'fulfilled' ? (warnRes.value.data || []) : []
      stats.value = [
        card('学生人数', ov.studentCount, '全校在册学生'),
        card('课程门数', ov.courseCount, '本学年开设课程'),
        card('选课人次', ov.enrollmentCount, '当前有效选课记录'),
        card('学业预警', warnings.length, '当前预警人数')
      ]
      return
    }

    const res = await getMySchedule({ semester })
    const list = Array.isArray(res.data) ? res.data : []
    const weeklySlots = list.reduce((sum, r) => sum + Math.max(0, (Number(r.endSlot) || 0) - (Number(r.startSlot) || 1) + 1), 0)
    const credits = list.reduce((sum, r) => sum + (Number(r.credit) || 0), 0)
    stats.value = userStore.role === 'STUDENT'
      ? [
          card('本学期课程', list.length, '已选且开课的课程'),
          card('每周课时', weeklySlots, '按节次统计'),
          card('本学期学分', credits.toFixed(1), '所选课程学分合计')
        ]
      : [
          card('本学期授课', list.length, '本人所授且开课'),
          card('每周课时', weeklySlots, '按节次统计'),
          card('授课学分', credits.toFixed(1), '所授课程学分合计')
        ]
  } catch (e) {
    stats.value = [card('数据加载', '暂不可用', '请稍后刷新页面重试')]
    ElMessage.error('首页数据加载失败，请刷新重试')
  }
}

onMounted(loadStats)
</script>

<style scoped>
.welcome-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 28px 32px;
  margin-bottom: 16px;
  border-radius: 10px;
  color: #fff;
  background: linear-gradient(135deg, #1f5fd6, #4a93f5 65%, #7fb8ff);
}
.welcome-hello {
  font-size: 26px;
  font-weight: 700;
  margin-bottom: 8px;
}
.welcome-sub {
  font-size: 14px;
  opacity: 0.92;
}
.welcome-right {
  text-align: right;
}
.welcome-tip {
  margin-top: 10px;
  font-size: 13px;
  opacity: 0.85;
}
.stat-card .sub {
  margin-top: 6px;
  color: var(--app-muted);
  font-size: 12px;
}
.quick-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 16px;
}
.quick-card {
  border: 1px solid var(--app-border);
  border-radius: 8px;
  padding: 18px;
  cursor: pointer;
  transition: transform 0.15s, box-shadow 0.15s, border-color 0.15s;
}
.quick-card:hover {
  transform: translateY(-2px);
  border-color: var(--app-primary);
  box-shadow: 0 6px 18px rgba(47, 111, 237, 0.12);
}
.quick-title {
  font-size: 16px;
  font-weight: 700;
  color: var(--app-text);
}
.quick-desc {
  margin-top: 8px;
  font-size: 13px;
  color: var(--app-muted);
  line-height: 1.6;
}
.quick-arrow {
  margin-top: 14px;
  font-size: 13px;
  color: var(--app-primary);
}
</style>
