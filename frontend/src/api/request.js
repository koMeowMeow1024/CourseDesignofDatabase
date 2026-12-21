import axios from 'axios'
import { ElMessage } from 'element-plus'

// 延迟获取 router，避免与 router/store/api 的循环依赖
let _router = null
async function getRouter() {
  if (!_router) {
    const mod = await import('@/router')
    _router = mod.default
  }
  return _router
}

// axios 实例：统一走 /api，由 vite 代理到后端
const request = axios.create({
  baseURL: '/api',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' }
})

// 错误码中文文案（按接口契约第 6 节）
const codeMessageMap = {
  400: '请求参数有误，请检查填写内容',
  401: '登录已失效，请重新登录',
  403: '无权限执行该操作',
  404: '请求的资源不存在',
  405: '该课程当前未开放选课',
  409: '课程容量已满，无法选课',
  410: '你已选过该课程，请勿重复选课',
  411: '未满足先修课程要求，无法选课',
  412: '已超过本学期学分上限，无法继续选课',
  413: '与已选课程时间冲突，无法选课',
  500: '系统异常，请稍后重试'
}

// 请求拦截器：自动附带 Bearer Token
request.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers = config.headers || {}
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

// 响应拦截器：统一处理业务 code 与 HTTP 错误
request.interceptors.response.use(
  (response) => {
    // 下载 PDF 时保留响应头，方便拿到文件名
    if (response.config && response.config.responseType === 'blob') {
      return response
    }
    const res = response.data
    // 兼容后端直接返回非标准体的情况
    if (res && typeof res === 'object' && Object.prototype.hasOwnProperty.call(res, 'code')) {
      if (res.code === 0) return res
      const msg = res.message || codeMessageMap[res.code] || '操作失败'
      // 业务 401：清理登录态并跳转登录
      if (res.code === 401) {
        handleUnauthorized(msg)
      } else {
        ElMessage.error(msg)
      }
      const err = new Error(msg)
      err.code = res.code
      err.payload = res
      return Promise.reject(err)
    }
    return res
  },
  (error) => {
    const status = error?.response?.status
    const data = error?.response?.data
    // 后端用 HTTP 状态码返回错误的兼容处理
    const bizCode = data?.code || status
    const msg = data?.message || codeMessageMap[bizCode] || error.message || '网络异常，请稍后重试'

    if (status === 401 || bizCode === 401) {
      handleUnauthorized(msg)
    } else {
      ElMessage.error(msg)
    }
    return Promise.reject(error)
  }
)

let unauthorizedNotified = false
function handleUnauthorized(msg) {
  // 清理本地会话
  localStorage.removeItem('token')
  localStorage.removeItem('role')
  localStorage.removeItem('userId')
  localStorage.removeItem('name')
  localStorage.removeItem('username')
  // 同步清理 pinia 状态（延迟获取，避免模块循环依赖）
  import('@/stores/user').then(({ useUserStore }) => {
    try {
      const store = useUserStore()
      if (!localStorage.getItem('token')) store.clearSession()
    } catch (e) {
      // store 尚未初始化时无需处理
    }
  })

  if (!unauthorizedNotified) {
    unauthorizedNotified = true
    ElMessage.warning(msg || '登录已失效，请重新登录')
    setTimeout(() => {
      unauthorizedNotified = false
    }, 1000)
  }
  getRouter().then((router) => {
    const current = router.currentRoute.value
    if (current.path !== '/login') {
      router.replace({ path: '/login', query: { redirect: current.fullPath } })
    }
  })
}

export default request
