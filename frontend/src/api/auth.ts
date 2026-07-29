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
  captchaToken?: string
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
  setToken(result.token)
  setUserInfo(result.user)
  return result
}

export default {
  login
}
