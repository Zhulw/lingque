<template>
  <form class="login-card" @submit.prevent="$emit('submit')">
    <div class="card-header">
      <h2>账号登录</h2>
      <p>请输入账号密码进入灵雀 GEO 工作台</p>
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

    <button class="login-btn" type="submit" :disabled="loading">
      {{ loading ? '登录中...' : '登录并进入工作台' }}
    </button>

    <div v-if="errorMsg" class="login-error">{{ errorMsg }}</div>

    <div class="login-note">
      如需开通、停用或重置账号，请联系对应的系统管理员。
    </div>
  </form>
</template>

<script setup lang="ts">
import type { LoginRequest } from '@/api/auth'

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
</script>

<style scoped>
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

@media (max-width: 560px) {
  .login-card {
    padding: 28px;
  }

  .form-row {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
