<template>
  <main class="sso-callback-page">
    <div class="sso-card">
      <div class="sso-spinner"></div>
      <h1>{{ statusText }}</h1>
      <p>{{ statusMessage }}</p>
    </div>
  </main>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import request, { setToken, setUserInfo } from '@/api/request'
import type { ApiResponse } from '@/api/request'
import { getRedirectPath } from '@/views/login/utils'

const route = useRoute()
const router = useRouter()

const statusText = ref('正在完成单点登录...')
const statusMessage = ref('校验登录结果并跳转工作台')

onMounted(async () => {
  const code = typeof route.query.code === 'string' ? route.query.code : ''
  if (!code) {
    statusText.value = '登录失败'
    statusMessage.value = '未收到 SSO 登录凭证，请返回登录页重试'
    setTimeout(() => router.replace('/login'), 2000)
    return
  }

  try {
    await request.post<ApiResponse<{ token: string; username: string }>>('/sso/exchange', { code })
    setToken('cookie')
    const response = await request.get<ApiResponse<any>>('/auth/me')
    const user = response.data?.data
    if (!user) {
      throw new Error('用户信息为空')
    }
    setUserInfo(user)
    statusText.value = '登录成功'
    statusMessage.value = `欢迎，${user.realName || user.username}，正在进入工作台`
    setTimeout(() => {
      router.replace(getRedirectPath(route.query.redirect as any, user.role))
    }, 600)
  } catch (error: any) {
    statusText.value = '登录失败'
    statusMessage.value = error?.message || 'SSO 登录校验失败，请重试'
    setTimeout(() => {
      clearSsoToken()
      router.replace('/login')
    }, 2000)
  }
})

function clearSsoToken() {
  localStorage.removeItem('lingque_token')
  localStorage.removeItem('lingque_user')
}
</script>

<style scoped>
.sso-callback-page {
  min-height: 100vh;
  display: grid;
  place-items: center;
  background: #fbfaf6;
  font-family: "Noto Sans SC", system-ui, sans-serif;
}

.sso-card {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 24px;
  padding: 48px 56px;
  text-align: center;
  box-shadow: 0 30px 80px rgba(7, 59, 54, 0.10);
  min-width: 340px;
}

.sso-spinner {
  width: 44px;
  height: 44px;
  margin: 0 auto 20px;
  border: 4px solid #e0e7ff;
  border-top-color: #073b36;
  border-radius: 50%;
  animation: spin 0.9s linear infinite;
}

h1 {
  margin: 0 0 10px;
  font-size: 22px;
  color: #073b36;
}

p {
  margin: 0;
  color: #6b7280;
  font-size: 14px;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
</style>
