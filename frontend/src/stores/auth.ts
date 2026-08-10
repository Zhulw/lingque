import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login as loginApi, type UserInfo, type LoginRequest } from '@/api/auth'
import { getToken, clearAuthStorage, getUserInfo, setUserInfo } from '@/api/request'

type UserRole = 'PLATFORM_ADMIN' | 'TENANT_ADMIN' | 'TENANT_MEMBER' | 'UNKNOWN'

function normalizeRole(role?: string): UserRole {
  const value = String(role || '').trim().toUpperCase().replace(/-/g, '_')

  if (value === 'PLATFORM_ADMIN') return 'PLATFORM_ADMIN'
  if (value === 'TENANT_ADMIN' || value === 'CLIENT' || value === 'ADMIN') return 'TENANT_ADMIN'
  if (value === 'TENANT_MEMBER' || value === 'MEMBER') return 'TENANT_MEMBER'

  return 'UNKNOWN'
}

export const useAuthStore = defineStore('auth', () => {
  const user = ref<UserInfo | null>(null)

  const isLoggedIn = computed(() => !!getToken())

  function initUser() {
    const savedUser = getUserInfo() as UserInfo | null
    if (savedUser && getToken()) {
      user.value = savedUser
    } else {
      user.value = null
    }
  }

  async function login(credentials: LoginRequest) {
    const response = await loginApi(credentials)
    user.value = response.user
    setUserInfo(response.user)
    return response
  }

  function logout() {
    void fetch('/api/v1/auth/logout', { method: 'POST', credentials: 'same-origin' })
    user.value = null
    clearAuthStorage()
  }

  const displayName = computed(() => {
    if (user.value) {
      return user.value.realName || user.value.username
    }
    return ''
  })

  const userRole = computed(() => {
    return user.value?.role || ''
  })

  const normalizedRole = computed(() => normalizeRole(user.value?.role))
  const isTenantAdmin = computed(() => normalizedRole.value === 'TENANT_ADMIN')
  const isTenantMember = computed(() => normalizedRole.value === 'TENANT_MEMBER')
  const isPlatformAdmin = computed(() => normalizedRole.value === 'PLATFORM_ADMIN')

  initUser()

  return {
    user,
    isLoggedIn,
    displayName,
    userRole,
    normalizedRole,
    isTenantAdmin,
    isTenantMember,
    isPlatformAdmin,
    login,
    logout,
    initUser
  }
})
