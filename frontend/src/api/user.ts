import request, { type ApiResponse, type PageResponse } from './request'

export interface User {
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

export interface UserCreateRequest {
  tenantId?: number
  username: string
  email?: string
  phone?: string
  password: string
  realName?: string
  role: string
}

export interface UserUpdateRequest {
  email?: string
  phone?: string
  realName?: string
  role?: string
  status?: string
}

export async function getUsers(params?: {
  pageNo?: number
  pageSize?: number
  keyword?: string
}): Promise<PageResponse<User>> {
  const response = await request.get<ApiResponse<PageResponse<User>>>('/users', {
    params: {
      pageNo: params?.pageNo || 1,
      pageSize: params?.pageSize || 10,
      keyword: params?.keyword
    }
  })
  return response.data.data
}

export async function getUserById(id: number): Promise<User> {
  const response = await request.get<ApiResponse<User>>(`/users/${id}`)
  return response.data.data
}

export async function createUser(data: UserCreateRequest): Promise<User> {
  const response = await request.post<ApiResponse<User>>('/users', data)
  return response.data.data
}

export async function updateUser(id: number, data: UserUpdateRequest): Promise<User> {
  const response = await request.put<ApiResponse<User>>(`/users/${id}`, data)
  return response.data.data
}

export async function deleteUser(id: number): Promise<void> {
  await request.delete<ApiResponse<void>>(`/users/${id}`)
}

export const roleLabels: Record<string, string> = {
  'platform-admin': '平台管理员',
  'client': '客户企业管理员',
  'agent': '代理端账号',
  'media-operator': '媒体运营',
  'finance': '财务人员'
}

export default {
  getUsers,
  getUserById,
  createUser,
  updateUser,
  deleteUser
}
