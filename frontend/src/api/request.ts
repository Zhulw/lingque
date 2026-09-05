import axios, { type AxiosInstance, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'

const TOKEN_KEY = 'lingque_token'
const SESSION_KEY = 'lingque_session_active'
const USER_KEY = 'lingque_user'

const AUTH_STORAGE_KEYS = [
  TOKEN_KEY,
  SESSION_KEY,
  USER_KEY,
  'token',
  'user',
  'auth',
  'auth_token',
  'access_token',
  'lingque_auth',
  'lingque_user_info',
  'pinia-auth'
]

// API 响应结构
export interface ApiResponse<T = unknown> {
  code: number
  message: string
  data: T
  version?: string
  requestId?: string
  timestamp?: string
  errors?: Record<string, string[]>
}

export class ApiRequestError extends Error {
  readonly status?: number
  readonly requestId?: string
  readonly retryable: boolean

  constructor(
    message: string,
    status?: number,
    requestId?: string,
    retryable = false
  ) {
    super(message)
    this.name = 'ApiRequestError'
    this.status = status
    this.requestId = requestId
    this.retryable = retryable
  }
}

function emitRequestActivity(type: 'start' | 'end') {
  if (typeof window !== 'undefined') window.dispatchEvent(new CustomEvent(`lingque:request:${type}`))
}

// 分页响应结构
export interface PageResponse<T = unknown> {
  pageNo: number
  pageSize: number
  total: number
  records: T[]
}

function canUseStorage() {
  return typeof window !== 'undefined' && !!window.localStorage
}

export const clearAuthStorage = () => {
  if (!canUseStorage()) return

  AUTH_STORAGE_KEYS.forEach((key) => {
    localStorage.removeItem(key)
    sessionStorage.removeItem(key)
  })
}

// 创建 axios 实例
const request: AxiosInstance = axios.create({
  baseURL: '/api/v1',
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json;charset=UTF-8'
  }
})

// 请求拦截器 - 自动携带 Token
request.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    emitRequestActivity('start')
    if (!config.headers['X-Request-ID'] && typeof crypto !== 'undefined' && crypto.randomUUID) {
      config.headers['X-Request-ID'] = crypto.randomUUID()
    }
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

function isPublicRequest(url?: string) {
  return !!url && (url.includes('/public/') || url.includes('/auth/login') || url.includes('/auth/captcha') || url.includes('/douyin/qrcode/'))
}

function redirectToLogin() {
  if (typeof window === 'undefined') return
  if (window.location.pathname !== '/login') {
    window.location.replace('/login')
  }
}

// 响应拦截器 - 处理错误和 Token 失效
request.interceptors.response.use(
  (response: AxiosResponse<ApiResponse>) => {
    emitRequestActivity('end')
    if (response.config.responseType === 'blob') {
      return response
    }

    const { data } = response
    if (data.code !== 0) {
      return Promise.reject(new Error(data.message || '请求失败'))
    }
    return response
  },
  (error) => {
    emitRequestActivity('end')
    if (error?.code === 'ECONNABORTED') {
      return Promise.reject(new ApiRequestError('请求超时，请检查网络后重试', undefined, undefined, true))
    }
    if (error.response) {
      const status = error.response.status
      const data = error.response.data as ApiResponse | undefined
      const requestUrl = error.config?.url as string | undefined
      const requestId = error.response.headers?.['x-request-id'] as string | undefined

      if (status === 401 && !isPublicRequest(requestUrl)) {
        clearAuthStorage()
        redirectToLogin()
      }

      if (status === 403 && requestUrl?.includes('/auth/login')) {
        return Promise.reject(new ApiRequestError('登录请求被安全策略拦截，请重新完成安全验证后再试', status, requestId))
      }
      if (status === 403) {
        return Promise.reject(new ApiRequestError('当前账号无权执行该操作，请联系企业管理员', status, requestId))
      }
      if (status === 429) {
        return Promise.reject(new ApiRequestError('请求过于频繁，请稍后再试', status, requestId, true))
      }
      if (status >= 500) {
        const reference = requestId ? `（请求编号：${requestId}）` : ''
        return Promise.reject(new ApiRequestError(`服务暂时不可用，请稍后重试${reference}`, status, requestId, true))
      }
      if (data && data.message) {
        return Promise.reject(new ApiRequestError(data.message, status, requestId))
      }
    }
    if (!error.response) {
      return Promise.reject(new ApiRequestError('网络连接异常，请检查网络或稍后重试', undefined, undefined, true))
    }
    return Promise.reject(error instanceof Error ? error : new Error('请求失败，请稍后重试'))
  }
)

// Token 管理
export const setToken = (_token: string) => {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.setItem(SESSION_KEY, '1')
}

export const getToken = (): string | null => {
  if (!canUseStorage()) return null
  return localStorage.getItem(SESSION_KEY)
}

export const removeToken = () => {
  clearAuthStorage()
}

// 获取用户信息
export const getUserInfo = (): unknown => {
  if (!canUseStorage()) return null

  const userStr = localStorage.getItem(USER_KEY)
  if (userStr) {
    try {
      return JSON.parse(userStr)
    } catch {
      return null
    }
  }
  return null
}

export const setUserInfo = (user: unknown) => {
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}

export default request
