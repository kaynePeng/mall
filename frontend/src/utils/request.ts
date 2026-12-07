import { BASE_URL, TIMEOUT } from '@/config'
import { clearToken, getToken, goLogin } from './auth'
import { toast } from './ui'

export interface ApiResult<T = unknown> {
  code: number
  message: string
  data: T
}

export class ApiError extends Error {
  code: number

  constructor(code: number, message: string) {
    super(message)
    this.name = 'ApiError'
    this.code = code
  }
}

export interface RequestOptions {
  url: string
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE'
  data?: Record<string, unknown>
  header?: Record<string, string>
  /** 是否展示全屏 loading */
  loading?: boolean
  /** 是否携带登录态，默认 true */
  auth?: boolean
  /** 401 时是否自动跳登录，默认 true */
  redirectOnUnauthorized?: boolean
}

let redirecting = false

/** 剔除 undefined / null 字段：避免被序列化成字符串 "undefined" 拼进 query，导致后端按类型解析失败 */
function cleanParams(data?: Record<string, unknown>): Record<string, unknown> | undefined {
  if (!data) return data
  const out: Record<string, unknown> = {}
  for (const [key, value] of Object.entries(data)) {
    if (value === undefined || value === null) continue
    out[key] = value
  }
  return out
}

function redirectToLogin() {
  if (redirecting) return
  redirecting = true
  clearToken()
  toast('登录已失效，请重新登录')
  goLogin()
  setTimeout(() => {
    redirecting = false
  }, 1500)
}

export async function request<T = unknown>(options: RequestOptions): Promise<T> {
  const {
    url,
    method = 'GET',
    data,
    header = {},
    loading = false,
    auth = true,
    redirectOnUnauthorized = true
  } = options

  if (loading) uni.showLoading({ title: '加载中', mask: true })

  const cleanData = cleanParams(data)

  try {
    const token = getToken()
    const res = await new Promise<UniApp.RequestSuccessCallbackResult>((resolve, reject) => {
      uni.request({
        url: /^https?:/.test(url) ? url : BASE_URL + url,
        method,
        data: cleanData,
        timeout: TIMEOUT,
        header: {
          'Content-Type': 'application/json',
          ...(auth && token ? { Authorization: `Bearer ${token}` } : {}),
          ...header
        },
        success: resolve,
        fail: reject
      })
    })

    const status = res.statusCode
    if (status === 401) {
      if (redirectOnUnauthorized) redirectToLogin()
      throw new ApiError(401, '未登录或登录已失效')
    }
    if (status < 200 || status >= 300) {
      throw new ApiError(status, `网络异常（${status}）`)
    }

    const body = res.data as ApiResult<T>
    if (!body || typeof body !== 'object' || !('code' in body)) {
      // 兼容后端直接返回裸数据的情况
      return body as unknown as T
    }
    if (body.code !== 0) {
      throw new ApiError(body.code, body.message || '请求失败')
    }
    return body.data
  } catch (err) {
    const message = err instanceof ApiError ? err.message : '网络异常，请稍后重试'
    if (!(err instanceof ApiError && err.code === 401)) {
      toast(message)
    }
    throw err
  } finally {
    if (loading) uni.hideLoading()
  }
}

export const http = {
  get: <T = unknown>(url: string, data?: Record<string, unknown>, options: Partial<RequestOptions> = {}) =>
    request<T>({ url, method: 'GET', data, ...options }),
  post: <T = unknown>(url: string, data?: Record<string, unknown>, options: Partial<RequestOptions> = {}) =>
    request<T>({ url, method: 'POST', data, ...options }),
  put: <T = unknown>(url: string, data?: Record<string, unknown>, options: Partial<RequestOptions> = {}) =>
    request<T>({ url, method: 'PUT', data, ...options }),
  del: <T = unknown>(url: string, data?: Record<string, unknown>, options: Partial<RequestOptions> = {}) =>
    request<T>({ url, method: 'DELETE', data, ...options })
}
