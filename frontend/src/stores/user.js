import { defineStore } from 'pinia'
import { login as loginApi, logout as logoutApi, getMe } from '@/api'

// 用户会话状态：token/role/userId 持久化到 localStorage
export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    role: localStorage.getItem('role') || '',
    userId: localStorage.getItem('userId') || '',
    name: localStorage.getItem('name') || '',
    username: localStorage.getItem('username') || '',
    bizNo: localStorage.getItem('bizNo') || ''
  }),
  getters: {
    isLoggedIn: (state) => !!state.token,
    roleLabel: (state) => {
      const map = { STUDENT: '学生', TEACHER: '教师', ADMIN: '管理员' }
      return map[state.role] || state.role || '未登录'
    },
    // 三种角色登录后的统一落地页都是首页
    homePath: () => '/home'
  },
  actions: {
    setSession(payload) {
      this.token = payload.token || ''
      this.role = payload.role || ''
      this.userId = payload.userId != null ? String(payload.userId) : ''
      this.name = payload.name || ''
      this.username = payload.username || ''
      this.bizNo = payload.bizNo || ''
      localStorage.setItem('token', this.token)
      localStorage.setItem('role', this.role)
      localStorage.setItem('userId', this.userId)
      localStorage.setItem('name', this.name)
      localStorage.setItem('username', this.username)
      localStorage.setItem('bizNo', this.bizNo)
    },
    clearSession() {
      this.token = ''
      this.role = ''
      this.userId = ''
      this.name = ''
      this.username = ''
      this.bizNo = ''
      localStorage.removeItem('token')
      localStorage.removeItem('role')
      localStorage.removeItem('userId')
      localStorage.removeItem('name')
      localStorage.removeItem('username')
      localStorage.removeItem('bizNo')
    },
    async login(form) {
      const res = await loginApi(form)
      const data = res.data || {}
      this.setSession({
        token: data.token,
        role: data.role,
        userId: data.userId,
        name: data.name,
        username: form.username
      })
      return data
    },
    async fetchMe() {
      if (!this.token) return null
      try {
        const res = await getMe()
        const data = res.data || {}
        // 刷新本地信息（保持 token 不变）
        // 注意：/auth/me 的 userId 是账号表主键，业务主键在 refId（学生=student_id）
        const bizId = data.refId != null ? data.refId : (data.userId != null ? data.userId : this.userId)
        this.setSession({
          token: this.token,
          role: data.role || this.role,
          userId: bizId,
          name: data.name || this.name,
          username: data.username || this.username,
          bizNo: data.bizNo || this.bizNo
        })
        return data
      } catch (e) {
        // token 无效时交给拦截器处理
        return null
      }
    },
    async logout() {
      try {
        await logoutApi()
      } catch (e) {
        // 即使后端登出失败也清理本地会话
      }
      this.clearSession()
    }
  }
})
