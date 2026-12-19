<template>
  <el-container class="layout-root">
    <el-aside width="220px" class="layout-aside">
      <div class="brand">
        <div class="brand-title">学业与选课管理</div>
        <div class="brand-sub">Student Course System</div>
      </div>
      <el-menu
        :default-active="activeMenu"
        class="side-menu"
        router
        background-color="#1f2d3d"
        text-color="#cfd8e3"
        active-text-color="#ffd04b"
      >
        <template v-for="item in menus" :key="item.path">
          <el-menu-item :index="item.path">
            <span>{{ item.label }}</span>
          </el-menu-item>
        </template>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="layout-header">
        <div class="header-left">
          <span class="page-name">{{ currentTitle }}</span>
        </div>
        <div class="header-right">
          <el-tag type="info" effect="plain" class="role-tag">{{ userStore.roleLabel }}</el-tag>
          <span class="user-name">{{ userStore.name || userStore.username || '未命名用户' }}</span>
          <el-button size="small" type="danger" plain @click="handleLogout">退出登录</el-button>
        </div>
      </el-header>
      <el-main class="layout-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 按角色动态显示侧边栏菜单（与契约第 7 节一致）
const menuConfig = {
  STUDENT: [
    { path: '/student/courses', label: '选课与我的课程' },
    { path: '/student/transcript', label: '我的成绩单' },
    { path: '/student/warning', label: '我的预警' }
  ],
  TEACHER: [
    { path: '/teacher/courses', label: '我的课程' },
    { path: '/teacher/grade', label: '成绩录入' },
    { path: '/teacher/ranking', label: '课程排名' }
  ],
  ADMIN: [
    { path: '/admin/students', label: '学生管理' },
    { path: '/admin/courses', label: '课程管理' },
    { path: '/admin/stat', label: '统计与预警' }
  ]
}

const menus = computed(() => menuConfig[userStore.role] || [])
const activeMenu = computed(() => route.path)
const currentTitle = computed(() => route.meta.title || '工作台')

async function handleLogout() {
  try {
    await ElMessageBox.confirm('确认退出当前登录吗？', '退出登录', {
      type: 'warning',
      confirmButtonText: '退出',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  await userStore.logout()
  ElMessage.success('已退出登录')
  router.replace('/login')
}
</script>

<style scoped>
.layout-root {
  height: 100%;
}
.layout-aside {
  background: #1f2d3d;
  color: #fff;
  display: flex;
  flex-direction: column;
}
.brand {
  padding: 20px 16px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}
.brand-title {
  font-size: 18px;
  font-weight: 700;
  color: #fff;
}
.brand-sub {
  margin-top: 6px;
  font-size: 12px;
  color: #9fb0c3;
}
.side-menu {
  border-right: none;
  flex: 1;
}
.layout-header {
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
}
.header-left .page-name {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}
.user-name {
  color: #303133;
  font-size: 14px;
}
.role-tag {
  margin-right: 4px;
}
.layout-main {
  padding: 0;
  background: #f5f7fa;
  overflow: auto;
}
</style>
