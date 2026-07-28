import request, { type ApiResponse, type PageResponse } from './request'

export interface User {
  id: number | string
  tenantId: number | string
  username: string
  email: string | null
  phone: string | null
  realName: string | null
  role: string
  status: string
  lastLoginAt: string | null
  createdAt: string
}

export interface UserCreateRequest {
  tenantId?: number | string
  username: string
  email?: string
  phone?: string
  password: string
  realName?: string
  role: 'PLATFORM_ADMIN' | 'TENANT_ADMIN' | 'TENANT_MEMBER'
}

export interface UserUpdateRequest {
  email?: string
  phone?: string
  realName?: string
  role?: 'PLATFORM_ADMIN' | 'TENANT_ADMIN' | 'TENANT_MEMBER'
  status?: 'ACTIVE' | 'DISABLED' | 'INACTIVE'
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

export async function getUserById(id: number | string): Promise<User> {
  const response = await request.get<ApiResponse<User>>(`/users/${id}`)
  return response.data.data
}

export async function createUser(data: UserCreateRequest): Promise<User> {
  const response = await request.post<ApiResponse<User>>('/users', data)
  return response.data.data
}

export async function updateUser(id: number | string, data: UserUpdateRequest): Promise<User> {
  const response = await request.put<ApiResponse<User>>(`/users/${id}`, data)
  return response.data.data
}

export async function deleteUser(id: number | string): Promise<void> {
  await request.delete<ApiResponse<void>>(`/users/${id}`)
}

export async function resetUserPassword(id: number | string, newPassword: string): Promise<void> {
  await request.post<ApiResponse<void>>(`/users/${id}/reset-password`, { newPassword })
}

export async function promoteUser(id: number | string): Promise<User> {
  const response = await request.post<ApiResponse<User>>(`/users/${id}/promote`)
  return response.data.data
}

export async function demoteUser(id: number | string): Promise<User> {
  const response = await request.post<ApiResponse<User>>(`/users/${id}/demote`)
  return response.data.data
}

export interface UserStats {
  totalUsers: number
  activeCount: number
  disabledCount: number
  tenantCount: number
}

export async function getUserStats(): Promise<UserStats> {
  const response = await request.get<ApiResponse<UserStats>>('/users/stats')
  return response.data.data
}

export const roleLabels: Record<string, string> = {
  PLATFORM_ADMIN: '超级管理员',
  TENANT_ADMIN: '租户管理员',
  TENANT_MEMBER: '普通成员'
}

export default {
  getUsers,
  getUserById,
  createUser,
  updateUser,
  deleteUser
}
