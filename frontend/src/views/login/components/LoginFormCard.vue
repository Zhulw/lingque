<template>
  <form class="login-card" @submit.prevent="handleSubmit">
    <div class="card-header">
      <h2>账号登录</h2>
      <p>请输入账号密码并完成安全验证进入工作台</p>
    </div>

    <div class="login-field">
      <label>账号</label>
      <input
        :value="modelValue.username"
        placeholder="请输入账号"
        autocomplete="username"
        @input="updateField('username', $event)"
      />
    </div>

    <div class="login-field">
      <label>密码</label>
      <input
        :value="modelValue.password"
        type="password"
        placeholder="请输入密码"
        autocomplete="current-password"
        @input="updateField('password', $event)"
      />
    </div>

    <div v-if="captchaRequired" class="captcha-section">
      <label class="captcha-label">安全人机验证</label>
      <AliyunCaptcha
        ref="captchaRef"
        @success="onCaptchaSuccess"
        @fail="onCaptchaFail"
      />
    </div>

    <div class="form-row">
      <label class="remember">
        <input
          type="checkbox"
          :checked="remember"
          @change="updateRemember"
        />
        <span>记住账号</span>
      </label>
      <span class="account-tip">账号由系统管理员统一分配</span>
    </div>

    <button 
      class="login-btn" 
      type="submit" 
      :disabled="loading || (captchaRequired && !captchaVerified)"
    >
      <span v-if="loading">登录中...</span>
      <span v-else-if="captchaRequired && !captchaVerified">请先完成安全验证</span>
      <span v-else>登录并进入工作台</span>
    </button>

    <div v-if="errorMsg" class="login-error">{{ errorMsg }}</div>

    <div class="login-note">
      如需开通、停用或重置账号，请联系对应的系统管理员。
    </div>
  </form>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import type { LoginRequest } from '@/api/auth'
import { getCaptchaConfig } from '@/api/auth'
import AliyunCaptcha from '@/components/captcha/AliyunCaptcha.vue'

const props = defineProps<{
  modelValue: LoginRequest
  remember: boolean
  loading: boolean
  errorMsg: string
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: LoginRequest): void
  (event: 'update:remember', value: boolean): void
  (event: 'submit'): void
}>()

const captchaVerified = ref(false)
const captchaRequired = ref(true)
const captchaRef = ref<InstanceType<typeof AliyunCaptcha> | null>(null)

onMounted(async () => {
  try {
    const config = await getCaptchaConfig()
    captchaRequired.value = config.enabled && config.provider === 'aliyun'
    if (!captchaRequired.value) {
      captchaVerified.value = true
    }
  } catch {
    // 拉取配置失败时保持默认要求验证码，避免绕过安全校验
  }
})

function onCaptchaSuccess(token: string) {
  captchaVerified.value = true
  emit('update:modelValue', {
    ...props.modelValue,
    captchaVerifyParam: token
  })
}

function onCaptchaFail() {
  captchaVerified.value = false
  emit('update:modelValue', {
    ...props.modelValue,
    captchaVerifyParam: undefined
  })
}

function resetCaptcha() {
  onCaptchaFail()
  captchaRef.value?.reset()
}

function handleSubmit() {
  if (!captchaVerified.value) return
  emit('submit')
}

function updateField(field: keyof LoginRequest, event: Event) {
  const target = event.target as HTMLInputElement
  emit('update:modelValue', {
    ...props.modelValue,
    [field]: target.value
  })
}

function updateRemember(event: Event) {
  const target = event.target as HTMLInputElement
  emit('update:remember', target.checked)
}

defineExpose({ resetCaptcha })
</script>

<style scoped>
.login-card {
  padding: 32px;
  border: 1px solid rgba(7, 59, 54, 0.08);
  border-radius: 26px;
  background: rgba(255, 255, 255, 0.94);
  box-shadow: 0 30px 80px rgba(7, 59, 54, 0.12);
}

.card-header h2 {
  margin: 0 0 8px;
  color: #073b36;
  font-size: 28px;
  letter-spacing: -0.04em;
}

.card-header p {
  margin: 0 0 20px;
  color: #6d7f7b;
  font-size: 13px;
  line-height: 1.6;
  font-weight: 600;
}

.login-field {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin: 12px 0;
}

.login-field label {
  color: #073b36;
  font-size: 13px;
  font-weight: 900;
}

.login-field input {
  height: 46px;
  padding: 0 15px;
  border: 1px solid #e2e8e5;
  border-radius: 12px;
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

.captcha-section {
  margin: 16px 0;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.captcha-label {
  align-self: flex-start;
  color: #073b36;
  font-size: 13px;
  font-weight: 900;
  margin-bottom: 8px;
}

.form-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin: 14px 0;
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
  height: 50px;
  border: 0;
  border-radius: 14px;
  background: #073b36;
  color: #fff;
  font-size: 15px;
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
  opacity: 0.65;
  background: #94a3b8;
  cursor: not-allowed;
  box-shadow: none;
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
  margin-top: 14px;
  padding: 11px 14px;
  border-radius: 12px;
  background: #f2f8f5;
  color: #526b66;
  font-size: 12px;
  line-height: 1.6;
}

@media (max-width: 560px) {
  .login-card {
    padding: 24px;
  }

  .form-row {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
