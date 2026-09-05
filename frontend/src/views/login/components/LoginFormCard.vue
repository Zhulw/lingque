<template>
  <form class="login-form" novalidate @submit.prevent="handleSubmit">
    <div class="form-header">
      <h1>登录灵雀 GEO</h1>
      <p>进入企业 GEO 工作台</p>
    </div>

    <div class="form-fields">
      <div class="form-field">
        <label for="login-username">账号</label>
        <input
          id="login-username"
          :value="modelValue.username"
          name="username"
          type="text"
          placeholder="请输入账号"
          autocomplete="username"
          :disabled="loading"
          @input="updateField('username', $event)"
        />
      </div>

      <div class="form-field">
        <label for="login-password">密码</label>

        <div class="password-control">
          <input
            id="login-password"
            :value="modelValue.password"
            name="password"
            :type="showPassword ? 'text' : 'password'"
            placeholder="请输入密码"
            autocomplete="current-password"
            :disabled="loading"
            @input="updateField('password', $event)"
          />

          <button
            class="password-toggle"
            type="button"
            :aria-label="showPassword ? '隐藏密码' : '显示密码'"
            :title="showPassword ? '隐藏密码' : '显示密码'"
            @click="showPassword = !showPassword"
          >
            <svg
              v-if="showPassword"
              viewBox="0 0 24 24"
              aria-hidden="true"
            >
              <path
                d="M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6S2 12 2 12Z"
              />
              <circle cx="12" cy="12" r="2.5" />
            </svg>

            <svg v-else viewBox="0 0 24 24" aria-hidden="true">
              <path
                d="M3 3l18 18M10.6 6.2A10.8 10.8 0 0 1 12 6c6.5 0 10 6 10 6a17.8 17.8 0 0 1-3 3.7M6.6 6.7C3.6 8.5 2 12 2 12s3.5 6 10 6a10.4 10.4 0 0 0 4.2-.9M9.9 9.8a3 3 0 0 0 4.3 4.3"
              />
            </svg>
          </button>
        </div>
      </div>

      <div v-if="captchaRequired" class="captcha-section">
        <label>安全验证</label>

        <AliyunCaptcha
          ref="captchaRef"
          @success="onCaptchaSuccess"
          @fail="onCaptchaFail"
        />
      </div>
    </div>

    <div class="form-options">
      <label class="remember-option">
        <input
          type="checkbox"
          :checked="remember"
          :disabled="loading"
          @change="updateRemember"
        />
        <span>记住账号</span>
      </label>

      <span class="account-help">联系管理员</span>
    </div>

    <button
      class="login-button"
      type="submit"
      :disabled="loading || (captchaRequired && !captchaVerified)"
    >
      <span
        v-if="loading"
        class="button-loading"
        aria-hidden="true"
      ></span>
      <span>{{ buttonText }}</span>
    </button>

    <p v-if="errorMsg" class="login-error" role="alert">
      {{ errorMsg }}
    </p>
  </form>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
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
const showPassword = ref(false)

const buttonText = computed(() => {
  if (props.loading) return '正在登录'

  if (captchaRequired.value && !captchaVerified.value) {
    return '请先完成安全验证'
  }

  return '登录'
})

onMounted(async () => {
  try {
    const config = await getCaptchaConfig()

    captchaRequired.value =
      config.enabled && config.provider === 'aliyun'

    if (!captchaRequired.value) {
      captchaVerified.value = true
    }
  } catch {
    // 配置读取失败时继续要求验证，避免绕过安全校验。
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
  if (
    props.loading ||
    (captchaRequired.value && !captchaVerified.value)
  ) {
    return
  }

  emit('submit')
}

function updateField(
  field: 'username' | 'password',
  event: Event
) {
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
.login-form {
  width: 100%;
}

.form-header {
  margin-bottom: 30px;
  text-align: center;
}

.form-header h1 {
  margin: 0;
  color: #172033;
  font-size: 28px;
  font-weight: 760;
  line-height: 1.25;
  letter-spacing: -0.025em;
}

.form-header p {
  margin: 8px 0 0;
  color: #7c8aa0;
  font-size: 14px;
  line-height: 1.5;
}

.form-fields {
  display: grid;
  gap: 18px;
}

.form-field,
.captcha-section {
  display: grid;
  gap: 8px;
}

.form-field > label,
.captcha-section > label {
  color: #334155;
  font-size: 13px;
  font-weight: 650;
  line-height: 1.4;
}

.form-field input {
  box-sizing: border-box;
  width: 100%;
  height: 48px;
  padding: 0 14px;
  border: 1px solid #dbe3ee;
  border-radius: 10px;
  outline: none;
  background: #ffffff;
  color: #172033;
  font: inherit;
  font-size: 14px;
  transition:
    border-color 160ms ease,
    box-shadow 160ms ease,
    background-color 160ms ease;
}

.form-field input::placeholder {
  color: #a3afc0;
}

.form-field input:hover:not(:disabled) {
  border-color: #bdc9da;
}

.form-field input:focus {
  border-color: #2563eb;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
}

.form-field input:disabled {
  background: #f8fafc;
  cursor: not-allowed;
}

.password-control {
  position: relative;
}

.password-control input {
  padding-right: 46px;
}

.password-toggle {
  position: absolute;
  top: 50%;
  right: 10px;
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  padding: 0;
  border: 0;
  border-radius: 7px;
  background: transparent;
  color: #8a98ac;
  cursor: pointer;
  transform: translateY(-50%);
}

.password-toggle:hover {
  background: #f1f5f9;
  color: #475569;
}

.password-toggle svg {
  width: 18px;
  height: 18px;
  fill: none;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.7;
}

.captcha-section :deep(.captcha-shell) {
  box-sizing: border-box;
  min-height: 76px;
  padding: 12px 14px;
  border-color: #dbe3ee;
  border-radius: 10px;
  background: #ffffff;
}

.captcha-section :deep(.captcha-header) {
  color: #64748b;
  font-weight: 600;
}

.captcha-section :deep(.refresh-btn:hover:not(:disabled)) {
  background: #eff6ff;
  color: #2563eb;
}

.form-options {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin: 18px 0 20px;
}

.remember-option {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #64748b;
  font-size: 13px;
  cursor: pointer;
  user-select: none;
}

.remember-option input {
  width: 16px;
  height: 16px;
  margin: 0;
  accent-color: #2563eb;
}

.account-help {
  color: #7c8aa0;
  font-size: 13px;
}

.login-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
  width: 100%;
  height: 48px;
  padding: 0 18px;
  border: 1px solid #2563eb;
  border-radius: 10px;
  background: #2563eb;
  box-shadow: 0 8px 18px rgba(37, 99, 235, 0.16);
  color: #ffffff;
  font: inherit;
  font-size: 14px;
  font-weight: 700;
  cursor: pointer;
  transition:
    background-color 160ms ease,
    border-color 160ms ease,
    box-shadow 160ms ease,
    transform 160ms ease;
}

.login-button:hover:not(:disabled) {
  border-color: #1d4ed8;
  background: #1d4ed8;
  box-shadow: 0 10px 22px rgba(37, 99, 235, 0.22);
  transform: translateY(-1px);
}

.login-button:active:not(:disabled) {
  box-shadow: 0 5px 12px rgba(37, 99, 235, 0.16);
  transform: translateY(0);
}

.login-button:disabled {
  border-color: #e2e8f0;
  background: #eef2f7;
  box-shadow: none;
  color: #94a3b8;
  cursor: not-allowed;
  transform: none;
}

.button-loading {
  width: 15px;
  height: 15px;
  border: 2px solid rgba(255, 255, 255, 0.42);
  border-top-color: #ffffff;
  border-radius: 50%;
  animation: button-spin 700ms linear infinite;
}

.login-error {
  margin: 14px 0 0;
  padding: 10px 12px;
  border: 1px solid #fecaca;
  border-radius: 9px;
  background: #fff7f7;
  color: #c62828;
  font-size: 13px;
  line-height: 1.5;
}

@keyframes button-spin {
  to {
    transform: rotate(360deg);
  }
}

@media (max-width: 480px) {
  .form-header {
    margin-bottom: 26px;
  }

  .form-header h1 {
    font-size: 24px;
  }

  .form-fields {
    gap: 16px;
  }

  .captcha-section :deep(.captcha-shell) {
    overflow-x: auto;
  }
}

@media (prefers-reduced-motion: reduce) {
  .form-field input,
  .login-button {
    transition: none;
  }

  .button-loading {
    animation-duration: 1.4s;
  }
}
</style>