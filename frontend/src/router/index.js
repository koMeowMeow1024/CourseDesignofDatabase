import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes = [
  { path: '/login', name: 'Login', component: () => import('@/views/LoginView.vue'), meta: { public: true, title: '登录' } },
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    children: [
      { path: '', redirect: '/home' },
      // 首页（三种角色共用）
      { path: 'home', name: 'Home', component: () => import('@/views/HomeView.vue'), meta: { title: '个人中心' } },
      // 账号管理（三种角色共用，右上角姓名下拉进入）
      { path: 'account', name: 'Account', component: () => import('@/views/AccountView.vue'), meta: { title: '账号管理' } },
      // 学生端
      { path: 'student/courses', name: 'StudentCourses', component: () => import('@/views/student/CoursesView.vue'), meta: { roles: ['STUDENT'], title: '选课与我的课程' } },
      { path: 'student/schedule', name: 'StudentSchedule', component: () => import('@/views/ScheduleView.vue'), meta: { roles: ['STUDENT'], title: '我的课表' } },
      { path: 'student/transcript', name: 'StudentTranscript', component: () => import('@/views/student/TranscriptView.vue'), meta: { roles: ['STUDENT'], title: '我的成绩单' } },
      { path: 'student/warning', name: 'StudentWarning', component: () => import('@/views/student/WarningView.vue'), meta: { roles: ['STUDENT'], title: '我的预警' } },
      // 教师端
      { path: 'teacher/courses', name: 'TeacherCourses', component: () => import('@/views/teacher/CoursesView.vue'), meta: { roles: ['TEACHER'], title: '我的课程' } },
      { path: 'teacher/schedule', name: 'TeacherSchedule', component: () => import('@/views/ScheduleView.vue'), meta: { roles: ['TEACHER'], title: '我的课表' } },
      { path: 'teacher/grade', name: 'TeacherGrade', component: () => import('@/views/teacher/GradeView.vue'), meta: { roles: ['TEACHER'], title: '成绩录入' } },
      { path: 'teacher/ranking', name: 'TeacherRanking', component: () => import('@/views/teacher/RankingView.vue'), meta: { roles: ['TEACHER'], title: '课程排名' } },
      { path: 'teacher/roster', name: 'TeacherRoster', component: () => import('@/views/teacher/RosterView.vue'), meta: { roles: ['TEACHER'], title: '所教课程花名册' } },
      // 管理员端
      { path: 'admin/students', name: 'AdminStudents', component: () => import('@/views/admin/StudentsView.vue'), meta: { roles: ['ADMIN'], title: '学生管理' } },
      { path: 'admin/courses', name: 'AdminCourses', component: () => import('@/views/admin/CoursesView.vue'), meta: { roles: ['ADMIN'], title: '课程管理' } },
      { path: 'admin/stat', name: 'AdminStat', component: () => import('@/views/admin/StatView.vue'), meta: { roles: ['ADMIN'], title: '统计与预警' } },
      // 403
      { path: '403', name: 'Forbidden', component: () => import('@/views/ForbiddenView.vue'), meta: { title: '无权限' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/login' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫：未登录跳登录；角色不符跳 403（或首页）
router.beforeEach((to) => {
  const userStore = useUserStore()
  const isPublic = to.meta.public
  const isLoggedIn = userStore.isLoggedIn

  if (isPublic) {
    // 已登录访问登录页则回自己的首页
    if (to.path === '/login' && isLoggedIn) {
      return { path: userStore.homePath }
    }
    return true
  }

  if (!isLoggedIn) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  const roles = to.meta.roles
  if (roles && roles.length > 0 && !roles.includes(userStore.role)) {
    return { path: '/403' }
  }
  return true
})

// 页面标题
router.afterEach((to) => {
  const base = '学生学业与选课管理系统'
  document.title = to.meta.title ? `${to.meta.title} - ${base}` : base
})

export default router
