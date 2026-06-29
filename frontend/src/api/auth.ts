import request, { type ApiResponse, setToken, setUserInfo } from './request'

// 用户信息类型
export interface UserInfo {
  id: number
  tenantId: number
  username: string
  email: string
  phone: string
  realName: string
  role: string
  status: string
  lastLoginAt: string
  createdAt: string
}

// 登录请求
export interface LoginRequest {
  username: string
  password: string
}

// 登录响应
export interface LoginResponse {
  token: string
  user: UserInfo
}

// 用户注册请求
export interface RegisterRequest {
  username: string
  password: string
  email?: string
  phone?: string
  realName?: string
  tenantId?: number
  role?: string
}

// 登录
export async function login(data: LoginRequest): Promise<LoginResponse> {
  const response = await request.post<ApiResponse<LoginResponse>>('/auth/login', data)
  const result = response.data.data
  // 存储 token 和用户信息
  setToken(result.token)
  setUserInfo(result.user)
  return result
}

// 注册
export async function register(data: RegisterRequest): Promise<UserInfo> {
  const response = await request.post<ApiResponse<UserInfo>>('/auth/register', data)
  return response.data.data
}

export default {
  login,
  register
}