<template>
  <main class="login-page">
    <div class="geo-decoration geo-decoration-left" aria-hidden="true">
      <span class="orbit orbit-lg"></span>
      <span class="orbit orbit-sm"></span>
      <span class="node node-a"></span>
      <span class="node node-b"></span>
      <span class="node node-c"></span>
    </div>

    <div class="geo-decoration geo-decoration-right" aria-hidden="true">
      <span class="orbit orbit-lg"></span>
      <span class="orbit orbit-sm"></span>
      <span class="node node-a"></span>
      <span class="node node-b"></span>
      <span class="node node-c"></span>
    </div>

    <header class="login-header">
      <RouterLink class="brand" to="/" aria-label="返回灵雀 GEO 官网">
        <img src="/lingque-official-logo-v4.png" alt="" />
        <span>灵雀 GEO</span>
      </RouterLink>

      <RouterLink class="back-link" to="/">
        <span>返回官网</span>
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M5 12h14M13 6l6 6-6 6" />
        </svg>
      </RouterLink>
    </header>

    <section class="login-main" aria-label="账号登录">
      <div class="login-panel">
        <LoginFormCard
          ref="loginFormRef"
          v-model="form"
          v-model:remember="remember"
          :loading="loading"
          :error-msg="errorMsg"
          @submit="handleLogin"
        />

        <div v-if="ssoProviders.length > 0" class="sso-section">
          <div class="sso-divider">
            <span>企业账号登录</span>
          </div>

          <div class="sso-buttons">
            <button
              v-for="provider in ssoProviders"
              :key="provider.providerType"
              class="sso-button"
              type="button"
              @click="startSso(provider)"
            >
              使用 {{ provider.providerName }} 登录
            </button>
          </div>
        </div>
      </div>
    </section>

    <footer class="login-footer">
      © 杭州灵雀数字智能科技有限公司
    </footer>

    <Transition name="toast">
      <div v-if="showToast" class="login-toast" role="status">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="m5 12 4 4L19 6" />
        </svg>
        <span>登录成功，正在进入{{ targetName }}</span>
      </div>
    </Transition>
  </main>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getSsoProviders, type SsoProviderInfo } from '@/api/sso'
import LoginFormCard from './components/LoginFormCard.vue'
import { useLoginPage } from './composables/useLoginPage'
import { getRedirectPath, normalizeLoginRole } from './utils'

const { form, loading, errorMsg, remember, showToast, login } = useLoginPage()
const router = useRouter()
const route = useRoute()

const targetName = ref('工作台')
const ssoProviders = ref<SsoProviderInfo[]>([])
const loginFormRef = ref<InstanceType<typeof LoginFormCard> | null>(null)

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

async function handleLogin() {
  const user = await login()

  if (!user) {
    loginFormRef.value?.resetCaptcha()
    return
  }

  targetName.value = normalizeLoginRole(user.role) === 'PLATFORM_ADMIN'
    ? '平台管理工作台'
    : 'GEO 工作台'

  window.setTimeout(() => {
    router.replace(getRedirectPath(route.query.redirect, user.role))
  }, 400)
}

onMounted(loadSsoProviders)
</script>

<style scoped>
.login-page {
  position: relative;
  display: grid;
  grid-template-rows: auto 1fr auto;
  min-height: 100vh;
  min-height: 100svh;
  overflow: hidden;
  background: #f6f8fb;
  color: #172033;
  font-family:
    var(
      --lq-font-sans,
      "PingFang SC",
      "Microsoft YaHei",
      sans-serif
    );
}

.login-header {
  position: relative;
  z-index: 10;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  padding: 28px 48px;
}

.brand {
  display: inline-flex;
  align-items: center;
  gap: 11px;
  color: #172033;
  font-size: 20px;
  font-weight: 760;
  letter-spacing: -0.02em;
  text-decoration: none;
}

.brand img {
  width: 38px;
  height: 38px;
  object-fit: contain;
}

.back-link {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 8px 2px;
  color: #64748b;
  font-size: 14px;
  font-weight: 600;
  text-decoration: none;
  transition: color 160ms ease;
}

.back-link svg {
  width: 17px;
  height: 17px;
  fill: none;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.8;
  transition: transform 160ms ease;
}

.back-link:hover {
  color: #2563eb;
}

.back-link:hover svg {
  transform: translateX(2px);
}

.login-main {
  position: relative;
  z-index: 2;
  box-sizing: border-box;
  display: grid;
  place-items: center;
  width: 100%;
  padding: 18px 24px 36px;
}

.login-panel {
  box-sizing: border-box;
  width: min(456px, calc(100vw - 32px));
  padding: 40px;
  border: 1px solid #e2e8f0;
  border-radius: 16px;
  background: #ffffff;
  box-shadow: 0 18px 48px rgba(15, 23, 42, 0.07);
}

.sso-section {
  margin-top: 24px;
}

.sso-divider {
  display: flex;
  align-items: center;
  gap: 14px;
  color: #94a3b8;
  font-size: 12px;
  line-height: 1;
}

.sso-divider::before,
.sso-divider::after {
  flex: 1;
  height: 1px;
  background: #e2e8f0;
  content: "";
}

.sso-buttons {
  display: grid;
  gap: 10px;
  margin-top: 16px;
}

.sso-button {
  width: 100%;
  min-height: 44px;
  padding: 0 16px;
  border: 1px solid #dbe3ee;
  border-radius: 10px;
  background: #ffffff;
  color: #334155;
  font: inherit;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition:
    border-color 160ms ease,
    background-color 160ms ease,
    color 160ms ease;
}

.sso-button:hover {
  border-color: #b9c7db;
  background: #f8fafc;
  color: #172033;
}

.login-footer {
  position: relative;
  z-index: 2;
  padding: 18px 24px 28px;
  color: #94a3b8;
  font-size: 12px;
  text-align: center;
}

.login-toast {
  position: fixed;
  z-index: 100;
  bottom: 30px;
  left: 50%;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  max-width: calc(100vw - 32px);
  padding: 11px 16px;
  border-radius: 10px;
  background: #172033;
  box-shadow: 0 12px 28px rgba(15, 23, 42, 0.18);
  color: #ffffff;
  font-size: 13px;
  font-weight: 600;
  transform: translateX(-50%);
}

.login-toast svg {
  width: 16px;
  height: 16px;
  fill: none;
  stroke: #ffffff;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 2;
}

.toast-enter-active,
.toast-leave-active {
  transition:
    opacity 180ms ease,
    transform 180ms ease;
}

.toast-enter-from,
.toast-leave-to {
  opacity: 0;
  transform: translate(-50%, 8px);
}

.geo-decoration {
  position: absolute;
  z-index: 1;
  width: 520px;
  height: 520px;
  pointer-events: none;
  opacity: 0.72;
}

.geo-decoration-left {
  bottom: -190px;
  left: -260px;
}

.geo-decoration-right {
  top: 120px;
  right: -250px;
}

.orbit {
  position: absolute;
  border: 1px dashed rgba(37, 99, 235, 0.13);
  border-radius: 50%;
}

.orbit-lg {
  inset: 0;
}

.orbit-sm {
  inset: 88px;
}

.node {
  position: absolute;
  border-radius: 50%;
  background: #dbe7ff;
  box-shadow: 0 0 0 7px rgba(219, 231, 255, 0.28);
}

.node-a {
  top: 92px;
  left: 94px;
  width: 12px;
  height: 12px;
}

.node-b {
  top: 248px;
  right: 4px;
  width: 20px;
  height: 20px;
}

.node-c {
  bottom: 62px;
  left: 224px;
  width: 8px;
  height: 8px;
}

@media (max-width: 720px) {
  .login-page {
    overflow-y: auto;
  }

  .login-header {
    padding: 20px;
  }

  .brand {
    gap: 8px;
    font-size: 17px;
  }

  .brand img {
    width: 32px;
    height: 32px;
  }

  .back-link {
    font-size: 13px;
  }

  .login-main {
    place-items: start center;
    padding: 20px 16px 28px;
  }

  .login-panel {
    padding: 30px 24px;
    border-radius: 14px;
  }

  .geo-decoration {
    opacity: 0.42;
  }
}

@media (max-height: 760px) and (min-width: 721px) {
  .login-header {
    padding-top: 20px;
    padding-bottom: 16px;
  }

  .login-main {
    place-items: start center;
    padding-top: 4px;
  }

  .login-panel {
    padding-top: 30px;
    padding-bottom: 30px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .back-link,
  .back-link svg,
  .sso-button,
  .toast-enter-active,
  .toast-leave-active {
    transition: none;
  }
}
</style>