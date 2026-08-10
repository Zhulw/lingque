import request, { type ApiResponse, setToken, setUserInfo } from './request'

// 用户信息类型
export interface UserInfo {
  id: number | string
  tenantId: number | string | null
  username: string
  email: string | null
  phone: string | null
  realName: string | null
  role: string
  status: string
  lastLoginAt: string | null
  createdAt: string
}

// 登录请求
export interface LoginRequest {
  username: string
  password: string
  captchaVerifyParam?: string
}

export interface CaptchaPublicConfig {
  enabled: boolean
  provider: string
  region: string
  prefix: string
  sceneId: string
}

export async function getCaptchaConfig(): Promise<CaptchaPublicConfig> {
  const response = await request.get<ApiResponse<CaptchaPublicConfig>>('/auth/captcha/config')
  return response.data.data
}

// 登录响应
export interface LoginResponse {
  token: string
  user: UserInfo
}

// 登录
export async function login(data: LoginRequest): Promise<LoginResponse> {
  const response = await request.post<ApiResponse<LoginResponse>>('/auth/login', data)
  const result = response.data.data
  setToken('cookie')
  setUserInfo(result.user)
  return result
}

// 获取当前登录用户（从服务端拉取最新资料）
export async function getCurrentUser(): Promise<UserInfo> {
  const response = await request.get<ApiResponse<UserInfo>>('/auth/me')
  const user = response.data.data
  setUserInfo(user)
  return user
}

export default {
  login,
  getCurrentUser,
  getCaptchaConfig
}
