<template>
  <main class="login-page">
    <RouterLink class="brand" to="/">
      <img src="/lingque-official-logo-v4.png" alt="灵雀 GEO" />
      <span>灵雀 GEO</span>
    </RouterLink>

    <section class="login-wrap">
      <div class="intro">
        <div class="eyebrow">LINGQUE GEO WORKSPACE</div>
        <h1>登录灵雀 GEO 工作台</h1>
        <p>
          在 AI 引擎中看清品牌的真实位置，把每一次优化变成可执行的 GEO 任务，并量化引用带来的访问与客户。
        </p>
      </div>

      <LoginFormCard
        ref="loginFormRef"
        v-model="form"
        v-model:remember="remember"
        :loading="loading"
        :error-msg="errorMsg"
        @submit="handleLogin"
      />

      <div v-if="ssoProviders.length > 0" class="sso-section">
        <div class="sso-divider"><span>或使用企业账号登录</span></div>
        <div class="sso-buttons">
          <button
            v-for="provider in ssoProviders"
            :key="provider.providerType"
            class="sso-btn"
            type="button"
            @click="startSso(provider)"
          >
            <span class="sso-icon">{{ providerIcon(provider.providerType) }}</span>
            <span>{{ provider.providerName }}</span>
          </button>
        </div>
      </div>
    </section>

    <footer class="login-footer">
      © 杭州灵雀数字智能科技有限公司
    </footer>

    <div v-if="showToast" class="login-toast">
      登录成功，即将进入{{ targetName }}
    </div>
  </main>
</template>

<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'

import LoginFormCard from './components/LoginFormCard.vue'
import { useLoginPage } from './composables/useLoginPage'
import { getRedirectPath, normalizeLoginRole } from './utils'
import { getSsoProviders, type SsoProviderInfo } from '@/api/sso'
import { ref } from 'vue'

const { form, loading, errorMsg, remember, showToast, login } = useLoginPage()
const router = useRouter()
const route = useRoute()
const targetName = ref('工作台')
const ssoProviders = ref<SsoProviderInfo[]>([])
const loginFormRef = ref<InstanceType<typeof LoginFormCard> | null>(null)

const ssoIcons: Record<string, string> = {
  generic: '🌐',
  feishu: '🕊️',
  wecom: '🏢',
  dingtalk: '🔷',
  google: '🅖',
  github: '🐙'
}

function providerIcon(type: string) {
  return ssoIcons[type] || '🌐'
}

async function loadSsoProviders() {
  try {
    ssoProviders.value = await getSsoProviders()
  } catch {
    ssoProviders.value = []
  }
}

function startSso(provider: SsoProviderInfo) {
  const url = provider.authorizeUrl.startsWith('/')
    ? provider.authorizeUrl
    : `/api/v1${provider.authorizeUrl}`
  window.location.href = url
}

loadSsoProviders()

async function handleLogin() {
  const user = await login()
  if (user) {
    targetName.value = normalizeLoginRole(user.role) === 'PLATFORM_ADMIN'
      ? '平台管理工作台'
      : 'GEO 工作台'
    setTimeout(() => {
      router.replace(getRedirectPath(route.query.redirect, user.role))
    }, 400)
  } else {
    loginFormRef.value?.resetCaptcha()
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  position: relative;
  display: grid;
  place-items: center;
  overflow: hidden;
  background:
    radial-gradient(circle at 18% 20%, rgba(41, 167, 143, 0.12), transparent 32%),
    radial-gradient(circle at 82% 24%, rgba(216, 168, 67, 0.10), transparent 28%),
    #fbfaf6;
  color: #073b36;
  font-family: "Noto Sans SC", system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
}

.brand {
  position: fixed;
  left: 44px;
  top: 34px;
  display: inline-flex;
  align-items: center;
  gap: 12px;
  color: #073b36;
  text-decoration: none;
  font-size: 18px;
  font-weight: 950;
}

.brand img {
  width: 50px;
  height: 50px;
  object-fit: contain;
  border-radius: 14px;
  background: #fff;
  box-shadow: 0 12px 28px rgba(7, 59, 54, 0.08);
}

.login-wrap {
  width: min(920px, calc(100% - 48px));
  display: grid;
  grid-template-columns: 1fr 420px;
  align-items: center;
  gap: 68px;
}

.intro {
  max-width: 520px;
}

.eyebrow {
  margin-bottom: 18px;
  color: #18a895;
  font-size: 12px;
  font-weight: 950;
  letter-spacing: 0.16em;
}

.intro h1 {
  margin: 0 0 18px;
  color: #073b36;
  font-size: clamp(42px, 5vw, 64px);
  line-height: 1.08;
  letter-spacing: -0.06em;
}

.intro p {
  margin: 0;
  color: #617773;
  font-size: 18px;
  line-height: 1.8;
  font-weight: 650;
}

.login-footer {
  position: fixed;
  left: 44px;
  bottom: 30px;
  color: #83938f;
  font-size: 12px;
}

.login-toast {
  position: fixed;
  left: 50%;
  bottom: 28px;
  transform: translateX(-50%);
  padding: 12px 18px;
  border-radius: 999px;
  background: #073b36;
  color: #fff;
  box-shadow: 0 12px 36px rgba(0, 0, 0, 0.18);
  animation: fadeIn 0.25s ease;
}

.sso-section {
  margin-top: 18px;
}

.sso-divider {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #8a9b97;
  font-size: 12px;
  font-weight: 700;
  margin-bottom: 12px;
}

.sso-divider::before,
.sso-divider::after {
  content: "";
  flex: 1;
  height: 1px;
  background: #e2e8e5;
}

.sso-buttons {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.sso-btn {
  width: 100%;
  height: 44px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  border: 1px solid #e2e8e5;
  border-radius: 12px;
  background: #fff;
  color: #073b36;
  font-size: 14px;
  font-weight: 800;
  cursor: pointer;
  transition: all 0.18s ease;
}

.sso-btn:hover {
  border-color: #29a78f;
  background: #f2f8f5;
}

.sso-icon {
  font-size: 16px;
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateX(-50%) translateY(10px);
  }

  to {
    opacity: 1;
    transform: translateX(-50%) translateY(0);
  }
}

@media (max-width: 900px) {
  .login-page {
    display: flex;
    flex-direction: column;
    align-items: center;
  }

  .login-wrap {
    grid-template-columns: 1fr;
    max-width: 480px;
    gap: 34px;
    padding: 110px 0 40px;
  }

  .intro {
    text-align: center;
  }

  .brand {
    left: 26px;
    top: 24px;
  }

  .login-footer {
    position: static;
    width: 100%;
    padding: 0 26px 24px;
  }
}

@media (max-width: 560px) {
  .login-wrap {
    width: min(100% - 32px, 460px);
  }

  .intro h1 {
    font-size: 38px;
  }

  .intro p {
    font-size: 15px;
  }

}
</style>
