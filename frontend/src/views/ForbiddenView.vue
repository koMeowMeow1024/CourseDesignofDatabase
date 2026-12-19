<template>
  <div class="page-container">
    <div class="page-card" style="max-width: 720px; margin: 60px auto;">
      <el-result icon="warning" title="无权限访问" sub-title="当前账号没有访问该页面的权限，请返回你的工作台。">
        <template #extra>
          <el-button type="primary" @click="goHome">返回首页</el-button>
          <el-button @click="goLogin">重新登录</el-button>
        </template>
      </el-result>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

function goHome() {
  router.replace(userStore.homePath || '/login')
}
function goLogin() {
  userStore.clearSession()
  router.replace('/login')
}
</script>
