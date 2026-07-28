import { roleLabels, type User, type UserCreateRequest, type UserUpdateRequest } from '@/api/user'

export type MemberForm = UserCreateRequest & UserUpdateRequest

export function createDefaultMemberForm(): MemberForm {
  return {
    username: '',
    password: '',
    realName: '',
    email: '',
    phone: '',
    role: 'TENANT_MEMBER',
    status: 'ACTIVE'
  }
}

export function userToForm(user: User): MemberForm {
  return {
    username: user.username,
    password: '',
    realName: user.realName || '',
    email: user.email || '',
    phone: user.phone || '',
    role: normalizeRole(user.role),
    status: normalizeStatus(user.status)
  }
}

export function formatDate(date: string | null | undefined) {
  if (!date) return '-'
  return date.replace('T', ' ').slice(0, 16)
}

export function getRoleLabel(role: string) {
  return roleLabels[role] || role
}

export function normalizeRole(role: string): 'PLATFORM_ADMIN' | 'TENANT_ADMIN' | 'TENANT_MEMBER' {
  if (role === 'PLATFORM_ADMIN' || role === 'SUPER_ADMIN') return 'PLATFORM_ADMIN'
  return role === 'TENANT_ADMIN' ? 'TENANT_ADMIN' : 'TENANT_MEMBER'
}

export function normalizeStatus(status: string): 'ACTIVE' | 'DISABLED' | 'INACTIVE' {
  if (status === 'DISABLED' || status === 'INACTIVE') return status
  return 'ACTIVE'
}
