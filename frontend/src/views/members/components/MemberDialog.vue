<template>
  <div v-if="modelValue" class="dialog-overlay" @click.self="closeDialog">
    <div class="dialog">
      <div class="dialog-header">
        <h3>{{ editing ? '编辑成员权限' : '添加团队成员' }}</h3>
        <button class="close-btn" @click="closeDialog" title="关闭">&times;</button>
      </div>

      <div class="dialog-body">
        <!-- 如果是超级管理员，且处于创建模式，显示所属租户/企业选择框 -->
        <div v-if="!editing && authStore.isPlatformAdmin" class="dialog-field">
          <label>所属企业 / 租户 <span class="required">*</span></label>
          <select v-model="localForm.tenantId" class="filter-select select-full">
            <option :value="undefined">-- 当前激活团队 / 默认企业 --</option>
            <option v-for="t in tenants" :key="t.id" :value="t.id">
              {{ t.name }} (ID: {{ t.id }})
            </option>
          </select>
          <small class="field-hint">超级管理员可将新成员指派给特定租户，若留空则自动继承当前环境指派</small>
        </div>

        <div v-if="!editing" class="dialog-field">
          <label>登录用户名 <span class="required">*</span></label>
          <input v-model="localForm.username" placeholder="请输入唯一登录账号（如 zhangsan）" />
        </div>

        <div v-if="!editing" class="dialog-field">
          <div class="label-row">
            <label>登录密码 <span class="required">*</span></label>
            <button type="button" class="text-link-btn" @click="generatePassword">
              ✨ 生成强随机密码
            </button>
          </div>
          <div class="input-with-action">
            <input
              :type="showPassword ? 'text' : 'password'"
              v-model="localForm.password"
              placeholder="请输入至少 6 位登录密码"
            />
            <button type="button" class="icon-toggle-btn" @click="showPassword = !showPassword" :title="showPassword ? '隐藏密码' : '显示密码'">
              {{ showPassword ? '🙈' : '👁️' }}
            </button>
          </div>
        </div>

        <div class="dialog-grid-2">
          <div class="dialog-field">
            <label>真实姓名 / 称呼</label>
            <input v-model="localForm.realName" placeholder="如：张三" />
          </div>
          <div class="dialog-field">
            <label>手机号码</label>
            <input v-model="localForm.phone" placeholder="13800138000" />
          </div>
        </div>

        <div class="dialog-field">
          <label>工作邮箱</label>
          <input v-model="localForm.email" type="email" placeholder="example@company.com" />
        </div>

        <div class="dialog-field">
          <label>分配角色 <span class="required">*</span></label>
          <select v-model="localForm.role" class="filter-select select-full">
            <option v-if="authStore.isPlatformAdmin" value="PLATFORM_ADMIN">超级管理员 (Platform Admin)</option>
            <option value="TENANT_ADMIN">租户管理员 (Tenant Admin)</option>
            <option value="TENANT_MEMBER">普通成员 (Member)</option>
          </select>
          <div class="role-desc-card">
            <span class="role-desc-icon">ℹ️</span>
            <span class="role-desc-text">{{ currentRoleDescription }}</span>
          </div>
        </div>

        <div v-if="editing" class="dialog-field">
          <label>账号状态</label>
          <select v-model="localForm.status" class="filter-select select-full">
            <option value="ACTIVE">🟢 正常启用</option>
            <option value="DISABLED">🔴 冻结 / 禁用</option>
          </select>
        </div>
      </div>

      <div class="dialog-actions">
        <button class="btn btn-soft" @click="closeDialog">取消</button>
        <button class="btn btn-primary" @click="submitForm" :disabled="saving">
          <span v-if="saving" class="spinner-sm"></span>
          {{ saving ? '正在保存...' : '确认保存' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, watch, ref, computed, onMounted } from 'vue'
import { createDefaultMemberForm, type MemberForm } from '../utils'
import { useAuthStore } from '@/stores/auth'
import { getTenants, type CurrentTenant } from '@/api/tenant'

const props = defineProps<{
  modelValue: boolean
  editing: boolean
  saving: boolean
  form: MemberForm
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: boolean): void
  (event: 'submit', payload: MemberForm): void
}>()

const authStore = useAuthStore()
const localForm = reactive<MemberForm>(createDefaultMemberForm())
const showPassword = ref(false)
const tenants = ref<CurrentTenant[]>([])

onMounted(async () => {
  if (authStore.isPlatformAdmin) {
    try {
      const res = await getTenants({ pageSize: 100 })
      tenants.value = res.records || []
    } catch (err) {
      console.error('加载租户列表失败', err)
    }
  }
})

const currentRoleDescription = computed(() => {
  switch (localForm.role) {
    case 'PLATFORM_ADMIN':
      return '拥有系统最高控制权限、全平台跨租户治理与配置管理权限。'
    case 'TENANT_ADMIN':
      return '拥有本企业/租户下的成员管理、算力充值、知识库与全局参数配置权限。'
    case 'TENANT_MEMBER':
    default:
      return '拥有本企业基础功能的日常使用权限（如 AI 诊断、内容生成、效果监控等）。'
  }
})

watch(
  () => props.form,
  (value) => {
    Object.assign(localForm, createDefaultMemberForm(), value)
    showPassword.value = false
  },
  { immediate: true, deep: true }
)

function generatePassword() {
  const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789!@#$%^&*()'
  let pwd = ''
  for (let i = 0; i < 12; i++) {
    pwd += chars.charAt(Math.floor(Math.random() * chars.length))
  }
  localForm.password = pwd
  showPassword.value = true
}

function closeDialog() {
  emit('update:modelValue', false)
}

function submitForm() {
  emit('submit', { ...localForm })
}
</script>

<style scoped>
.dialog-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(7, 30, 26, 0.4);
  backdrop-filter: blur(4px);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  animation: fadeIn 0.2s ease;
}

.dialog {
  background: #ffffff;
  border-radius: 18px;
  padding: 24px 28px;
  width: 480px;
  max-width: 92vw;
  box-shadow: 0 20px 40px rgba(0, 0, 0, 0.12), 0 0 0 1px rgba(7, 59, 54, 0.08);
}

.dialog-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.dialog-header h3 {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: #073b36;
}

.close-btn {
  background: transparent;
  border: none;
  font-size: 24px;
  line-height: 1;
  color: #889995;
  cursor: pointer;
  border-radius: 6px;
  padding: 2px 6px;
  transition: all 0.2s;
}
.close-btn:hover {
  background: #f0f4f3;
  color: #073b36;
}

.dialog-body {
  display: flex;
  flex-direction: column;
  gap: 16px;
  max-height: 70vh;
  overflow-y: auto;
  padding-right: 4px;
}

.dialog-grid-2 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.dialog-field {
  display: flex;
  flex-direction: column;
}

.dialog-field label {
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 6px;
  color: #073b36;
}

.label-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.label-row label {
  margin-bottom: 0;
}

.required {
  color: #e53935;
}

.field-hint {
  font-size: 12px;
  color: #66807a;
  margin-top: 4px;
}

.text-link-btn {
  background: none;
  border: none;
  color: #10937d;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  padding: 0;
}
.text-link-btn:hover {
  text-decoration: underline;
}

.input-with-action {
  position: relative;
  display: flex;
  align-items: center;
}

.input-with-action input {
  padding-right: 40px !important;
}

.icon-toggle-btn {
  position: absolute;
  right: 8px;
  background: none;
  border: none;
  font-size: 14px;
  cursor: pointer;
  padding: 4px;
}

.dialog-field input,
.select-full {
  width: 100%;
  border: 1px solid #d8e2df;
  border-radius: 10px;
  padding: 10px 14px;
  font-size: 14px;
  outline: none;
  font-family: inherit;
  background: #fbfdfc;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.dialog-field input:focus,
.select-full:focus {
  border-color: #29a78f;
  box-shadow: 0 0 0 3px rgba(41, 167, 143, 0.15);
  background: #ffffff;
}

.role-desc-card {
  margin-top: 8px;
  padding: 10px 12px;
  background: #f0f7f5;
  border: 1px dashed #bce3db;
  border-radius: 8px;
  font-size: 12px;
  color: #0d5c52;
  display: flex;
  gap: 8px;
  align-items: flex-start;
  line-height: 1.4;
}

.dialog-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
  margin-top: 24px;
  padding-top: 16px;
  border-top: 1px solid #f0f4f3;
}

.btn {
  border-radius: 10px;
  padding: 10px 20px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s ease;
  border: none;
}

.btn-soft {
  background: #f0f4f3;
  color: #3f5e58;
}
.btn-soft:hover {
  background: #e2ebe8;
}

.btn-primary {
  background: linear-gradient(135deg, #10937d 0%, #075247 100%);
  color: #ffffff;
  box-shadow: 0 4px 12px rgba(16, 147, 125, 0.25);
}
.btn-primary:hover {
  opacity: 0.94;
  box-shadow: 0 6px 16px rgba(16, 147, 125, 0.35);
}
.btn-primary:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

@keyframes fadeIn {
  from { opacity: 0; transform: scale(0.97); }
  to { opacity: 1; transform: scale(1); }
}
</style>
