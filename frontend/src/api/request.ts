import axios, { type AxiosInstance, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'

const TOKEN_KEY = 'lingque_token'
const USER_KEY = 'lingque_user'

const AUTH_STORAGE_KEYS = [
  TOKEN_KEY,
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
    const token = getToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

function isPublicRequest(url?: string) {
  return !!url && (url.includes('/public/') || url.includes('/auth/login') || url.includes('/auth/captcha'))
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
    if (error.response) {
      const status = error.response.status
      const data = error.response.data as ApiResponse | undefined
      const requestUrl = error.config?.url as string | undefined

      if ((status === 401 || status === 403) && !isPublicRequest(requestUrl)) {
        clearAuthStorage()
        redirectToLogin()
      }

      if (data && data.message) {
        return Promise.reject(new Error(data.message))
      }
    }
    return Promise.reject(error)
  }
)

// Token 管理
export const setToken = (token: string) => {
  localStorage.setItem(TOKEN_KEY, token)
}

export const getToken = (): string | null => {
  if (!canUseStorage()) return null
  return localStorage.getItem(TOKEN_KEY)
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
