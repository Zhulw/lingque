<template>
  <main class="login-page">
    <RouterLink class="brand" to="/">
      <img src="/lingque-official-logo-v4.png" alt="灵雀 GEO" />
      <span>灵雀 GEO</span>
    </RouterLink>

    <section class="login-wrap">
      <div class="intro">
        <div class="eyebrow">LINGQUE GEO WORKSPACE</div>
        <h1>登录工作台</h1>
        <p>
          管理品牌知识库、AI 可见度诊断、内容生产、发布与回测闭环。
        </p>
      </div>

      <form class="login-card" @submit.prevent="handleLogin">
        <div class="card-header">
          <h2>账号登录</h2>
          <p>请输入账号密码进入灵雀 GEO 工作台</p>
        </div>

        <div class="login-field">
          <label>账号</label>
          <input
            v-model="form.username"
            placeholder="请输入账号"
            autocomplete="username"
          />
        </div>

        <div class="login-field">
          <label>密码</label>
          <input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            autocomplete="current-password"
          />
        </div>

        <div class="form-row">
          <label class="remember">
            <input type="checkbox" v-model="remember" />
            <span>记住账号</span>
          </label>
          <span class="account-tip">企业账号由管理员统一分配</span>
        </div>

        <button class="login-btn" type="submit" :disabled="loading">
          {{ loading ? '登录中...' : '登录并进入工作台' }}
        </button>

        <div v-if="errorMsg" class="login-error">{{ errorMsg }}</div>

        <div class="login-note">
          如需开通、停用或重置账号，请联系企业管理员。
        </div>
      </form>
    </section>

    <footer class="login-footer">
      © 杭州灵雀数字智能科技有限公司
    </footer>

    <div v-if="showToast" class="login-toast">
      登录成功，即将进入工作台
    </div>
  </main>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()

const form = ref({
  username: '',
  password: ''
})

const loading = ref(false)
const errorMsg = ref('')
const remember = ref(true)
const showToast = ref(false)

const savedUsername = localStorage.getItem('lingque_saved_username')
if (savedUsername) {
  form.value.username = savedUsername
}

function getRedirectPath() {
  const redirect = route.query.redirect
  const target = Array.isArray(redirect) ? redirect[0] : redirect

  if (target && (target.startsWith('/workspace') || target.startsWith('/dashboard'))) {
    return target
  }

  return '/workspace/dashboard'
}

async function handleLogin() {
  if (!form.value.username || !form.value.password) {
    errorMsg.value = '请输入账号和密码'
    return
  }

  loading.value = true
  errorMsg.value = ''

  try {
    await authStore.login({
      username: form.value.username,
      password: form.value.password
    })

    if (remember.value) {
      localStorage.setItem('lingque_saved_username', form.value.username)
    } else {
      localStorage.removeItem('lingque_saved_username')
    }

    showToast.value = true
    setTimeout(() => {
      router.replace(getRedirectPath())
    }, 400)
  } catch (error: unknown) {
    const err = error as Error
    errorMsg.value = err.message || '登录失败，请检查账号密码'
  } finally {
    loading.value = false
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

.login-card {
  padding: 34px;
  border: 1px solid rgba(7, 59, 54, 0.08);
  border-radius: 26px;
  background: rgba(255, 255, 255, 0.94);
  box-shadow: 0 30px 80px rgba(7, 59, 54, 0.12);
}

.card-header h2 {
  margin: 0 0 8px;
  color: #073b36;
  font-size: 30px;
  letter-spacing: -0.04em;
}

.card-header p {
  margin: 0 0 26px;
  color: #6d7f7b;
  line-height: 1.7;
  font-weight: 600;
}

.login-field {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin: 15px 0;
}

.login-field label {
  color: #073b36;
  font-size: 13px;
  font-weight: 900;
}

.login-field input {
  height: 50px;
  padding: 0 15px;
  border: 1px solid #e2e8e5;
  border-radius: 14px;
  background: #fff;
  color: #073b36;
  font: inherit;
  outline: none;
  transition: all 0.18s ease;
}

.login-field input:focus {
  border-color: #29a78f;
  box-shadow: 0 0 0 4px rgba(41, 167, 143, 0.12);
}

.form-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin: 16px 0;
}

.remember {
  display: flex;
  align-items: center;
  gap: 9px;
  color: #526b66;
  font-size: 13px;
  font-weight: 750;
}

.account-tip {
  color: #8a9b97;
  font-size: 12px;
  font-weight: 650;
}

.login-btn {
  width: 100%;
  height: 52px;
  border: 0;
  border-radius: 15px;
  background: #073b36;
  color: #fff;
  font-size: 16px;
  font-weight: 950;
  cursor: pointer;
  box-shadow: 0 16px 34px rgba(7, 59, 54, 0.16);
  transition: all 0.18s ease;
}

.login-btn:hover:not(:disabled) {
  background: #11524c;
  transform: translateY(-1px);
}

.login-btn:disabled {
  opacity: 0.72;
  cursor: not-allowed;
}

.login-error {
  margin-top: 14px;
  padding: 11px 12px;
  border: 1px solid #fecaca;
  border-radius: 12px;
  background: #fef2f2;
  color: #dc2626;
  font-size: 13px;
}

.login-note {
  margin-top: 16px;
  padding: 13px 14px;
  border-radius: 14px;
  background: #f2f8f5;
  color: #526b66;
  font-size: 13px;
  line-height: 1.7;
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
  .login-wrap {
    grid-template-columns: 1fr;
    max-width: 480px;
    gap: 34px;
    padding: 110px 0 80px;
  }

  .intro {
    text-align: center;
  }

  .brand {
    left: 26px;
    top: 24px;
  }

  .login-footer {
    left: 26px;
  }
}

@media (max-width: 560px) {
  .login-wrap {
    width: min(100% - 32px, 460px);
  }

  .login-card {
    padding: 28px;
  }

  .intro h1 {
    font-size: 38px;
  }

  .intro p {
    font-size: 15px;
  }

  .form-row {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
