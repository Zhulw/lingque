<template>
  <div class="login-page">
    <section class="login-left">
      <div class="login-brand">
        <img src="/lingque-official-logo-v4.png" alt="灵雀数据" />
        <div>灵雀 GEO<small>让品牌成为 AI 的答案</small></div>
      </div>
      <div class="login-content">
        <h1>网页登录<br/>进入 <span class="highlight">灵雀 GEO 工作台</span></h1>
        <p class="login-lead">输入账号密码后即可进入工作台，正式版本将接入后端认证、权限控制和租户隔离。</p>
        <div class="login-chips">
          <span class="chip">多角色登录</span>
          <span class="chip">角色模拟</span>
          <span class="chip">测试环境</span>
        </div>
      </div>
      <div class="login-footer">© 杭州灵雀数据智能科技有限公司 · GEO SaaS 测试登录页</div>
    </section>
    <section class="login-right">
      <form class="login-card" @submit.prevent="handleLogin">
        <h2>账号登录</h2>
        <p>请输入账号密码登录进入工作台</p>
        <div class="login-field">
          <span>账号</span>
          <input v-model="form.username" placeholder="请输入账号" autocomplete="username" />
        </div>
        <div class="login-field">
          <span>密码</span>
          <input v-model="form.password" type="password" placeholder="请输入密码" autocomplete="current-password" />
        </div>
        <div class="login-remember">
          <input type="checkbox" v-model="remember" />
          <span>记住账号</span>
        </div>
        <button class="login-btn" type="submit" :disabled="loading">
          {{ loading ? '登录中...' : '登录并进入工作台' }}
        </button>
        <div v-if="errorMsg" class="login-error">{{ errorMsg }}</div>
        <div class="login-accounts">
          <b>测试账号说明：</b><br/>
          请联系管理员获取测试账号；正式版本将通过 Java 后端完成认证。
        </div>
      </form>
    </section>
    <div v-if="showToast" class="login-toast">登录成功，即将进入工作台</div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()

const form = ref({
  username: '',
  password: ''
})

const loading = ref(false)
const errorMsg = ref('')
const remember = ref(true)
const showToast = ref(false)

// 从 localStorage 加载记住的账号
const savedUsername = localStorage.getItem('lingque_saved_username')
if (savedUsername) {
  form.value.username = savedUsername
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

    // 记住账号
    if (remember.value) {
      localStorage.setItem('lingque_saved_username', form.value.username)
    } else {
      localStorage.removeItem('lingque_saved_username')
    }

    showToast.value = true
    setTimeout(() => {
      router.push('/dashboard')
    }, 650)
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
  display: grid;
  grid-template-columns: 1.05fr 0.95fr;
  font-family: "Noto Sans SC", system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
  background: radial-gradient(circle at 70% 20%, #e6f8f1 0, rgba(230, 248, 241, 0) 34%), #f7f8f4;
  color: #073b36;
}

.login-left {
  padding: 52px 72px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.login-brand {
  display: flex;
  align-items: center;
  gap: 14px;
  font-weight: 900;
  font-size: 22px;
}

.login-brand img {
  width: 72px;
  height: 72px;
  border-radius: 18px;
  object-fit: contain;
  background: #fff;
  box-shadow: 0 10px 30px rgba(7, 59, 54, 0.08);
}

.login-brand small {
  display: block;
  color: #6d7f7b;
  font-size: 12px;
  font-weight: 600;
  margin-top: 3px;
}

.login-content h1 {
  font-size: 58px;
  line-height: 1.18;
  letter-spacing: -3px;
  margin: 70px 0 18px;
}

.highlight {
  color: #29a78f;
  position: relative;
}

.highlight::after {
  content: "";
  position: absolute;
  left: 0;
  right: 0;
  bottom: 4px;
  height: 8px;
  background: #d9ab4e;
  opacity: 0.45;
  z-index: -1;
}

.login-lead {
  font-size: 18px;
  line-height: 1.9;
  color: #617773;
  max-width: 680px;
}

.login-chips {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
  margin-top: 34px;
}

.chip {
  background: #fff;
  border: 1px solid #e7ebe7;
  border-radius: 999px;
  padding: 10px 16px;
  color: #48645f;
  font-weight: 650;
}

.login-footer {
  font-size: 12px;
  color: #83938f;
}

.login-right {
  display: grid;
  place-items: center;
  padding: 52px;
}

.login-card {
  width: min(520px, 100%);
  background: rgba(255, 255, 255, 0.92);
  border: 1px solid #e7ebe7;
  border-radius: 28px;
  padding: 34px;
  box-shadow: 0 30px 80px rgba(7, 59, 54, 0.12);
  backdrop-filter: blur(8px);
}

.login-card h2 {
  font-size: 28px;
  margin: 0 0 8px;
}

.login-card p {
  color: #6d7f7b;
  line-height: 1.7;
  margin: 0 0 24px;
}

.login-field {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin: 14px 0;
}

.login-field span {
  font-size: 13px;
  font-weight: 800;
}

.login-field input {
  border: 1px solid #e7ebe7;
  border-radius: 13px;
  padding: 14px 15px;
  font: inherit;
  outline: none;
  background: #fff;
}

.login-field input:focus {
  border-color: #29a78f;
  box-shadow: 0 0 0 4px rgba(41, 167, 143, 0.11);
}

.login-remember {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #526b66;
  font-size: 13px;
  margin: 16px 0;
}

.login-btn {
  width: 100%;
  border: 0;
  border-radius: 14px;
  padding: 15px 18px;
  background: #073b36;
  color: #fff;
  font-weight: 900;
  font-size: 16px;
  cursor: pointer;
  transition: all 0.2s;
}

.login-btn:hover:not(:disabled) {
  background: #11524c;
  transform: translateY(-1px);
}

.login-btn:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}

.login-error {
  margin-top: 12px;
  padding: 10px;
  background: #fef2f2;
  border: 1px solid #fecaca;
  border-radius: 8px;
  color: #dc2626;
  font-size: 13px;
}

.login-accounts {
  margin-top: 18px;
  padding: 14px;
  border-radius: 14px;
  background: #f0f8f5;
  color: #436760;
  font-size: 13px;
  line-height: 1.75;
}

.login-accounts b {
  color: #073b36;
}

.login-toast {
  position: fixed;
  left: 50%;
  bottom: 28px;
  transform: translateX(-50%);
  background: #073b36;
  color: #fff;
  padding: 12px 18px;
  border-radius: 999px;
  box-shadow: 0 12px 36px rgba(0, 0, 0, 0.18);
  animation: fadeIn 0.3s ease;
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
    grid-template-columns: 1fr;
  }
  .login-left {
    padding: 30px;
  }
  .login-right {
    padding: 30px;
  }
  .login-content h1 {
    font-size: 42px;
    margin-top: 45px;
  }
}
</style>