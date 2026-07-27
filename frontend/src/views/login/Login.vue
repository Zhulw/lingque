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
          使用统一账号入口，登录后将按权限进入对应的业务工作台。
        </p>
      </div>

      <LoginFormCard
        v-model="form"
        v-model:remember="remember"
        :loading="loading"
        :error-msg="errorMsg"
        @submit="handleLogin"
      />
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
import { ref } from 'vue'

const { form, loading, errorMsg, remember, showToast, login } = useLoginPage()
const router = useRouter()
const route = useRoute()
const targetName = ref('工作台')

async function handleLogin() {
  const user = await login()
  if (user) {
    targetName.value = normalizeLoginRole(user.role) === 'PLATFORM_ADMIN'
      ? '平台管理工作台'
      : '企业 GEO 工作台'
    setTimeout(() => {
      router.replace(getRedirectPath(route.query.redirect, user.role))
    }, 400)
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

  .intro h1 {
    font-size: 38px;
  }

  .intro p {
    font-size: 15px;
  }

}
</style>
