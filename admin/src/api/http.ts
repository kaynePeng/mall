import axios, { type AxiosRequestConfig, type AxiosInstance } from 'axios'
import { ElMessage } from 'element-plus'
import { getCurrentPage } from '../utils/currentPage'

/**
 * 管理后台请求封装：单 token（Bearer），后端 /api/admin/** 走 scope=admin 校验。
 * 成功时直接返回 Result.data，失败统一弹提示并 reject；401 清登录态回登录页。
 */
const http: AxiosInstance = axios.create({ baseURL: '/api', timeout: 30000 })

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('app_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  // 操作审计用：后端把来源页面记进 sys_operate_audits.page
  const page = getCurrentPage()
  if (page) config.headers['X-Current-Page'] = page
  return config
})

http.interceptors.response.use(
  (resp) => {
    const body = resp.data
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 0) return body.data
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return body
  },
  (err) => {
    if (err.response?.status === 401) {
      localStorage.removeItem('app_token')
      // 路由是 createWebHistory（无 #），改 hash 不会跳转，只会往地址栏尾部挂个 '#'。
      // shortcut: 按部署在根路径处理（vite base=/），改子路径部署时要同步这里。
      if (location.pathname !== '/login') {
        location.href = '/login'
      }
    } else {
      ElMessage.error(err.response?.data?.message || err.message || '网络异常')
    }
    return Promise.reject(err)
  }
)

/** 响应拦截器已解包 Result.data，所以对外声明为直接返回业务数据而不是 AxiosResponse */
type Http = {
  get<T = any>(url: string, config?: AxiosRequestConfig): Promise<T>
  post<T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T>
  put<T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T>
  delete<T = any>(url: string, config?: AxiosRequestConfig): Promise<T>
  request<T = any>(config: AxiosRequestConfig): Promise<T>
}

export default http as unknown as Http


