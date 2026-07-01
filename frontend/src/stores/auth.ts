import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login as loginApi, type UserInfo, type LoginRequest } from '@/api/auth'
import { getToken, clearAuthStorage, getUserInfo, setUserInfo } from '@/api/request'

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

  initUser()

  return {
    user,
    isLoggedIn,
    displayName,
    userRole,
    login,
    logout,
    initUser
  }
})
