import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login as loginApi, type UserInfo, type LoginRequest } from '@/api/auth'
import { getToken, removeToken, getUserInfo, setUserInfo } from '@/api/request'

export const useAuthStore = defineStore('auth', () => {
  // 用户信息
  const user = ref<UserInfo | null>(null)

  // 是否已登录
  const isLoggedIn = computed(() => !!getToken() && !!user.value)

  // 初始化用户信息（从 localStorage 加载）
  function initUser() {
    const savedUser = getUserInfo() as UserInfo | null
    if (savedUser && getToken()) {
      user.value = savedUser
    }
  }

  // 登录
  async function login(credentials: LoginRequest) {
    const response = await loginApi(credentials)
    user.value = response.user
    setUserInfo(response.user)
    return response
  }

  // 登出
  function logout() {
    user.value = null
    removeToken()
  }

  // 获取用户显示名称
  const displayName = computed(() => {
    if (user.value) {
      return user.value.realName || user.value.username
    }
    return ''
  })

  // 获取用户角色
  const userRole = computed(() => {
    return user.value?.role || ''
  })

  // 初始化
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