<template>
  <div v-if="modelValue" class="dialog-overlay" @click.self="closeDialog">
    <div class="dialog">
      <h3>{{ editing ? '编辑成员' : '添加成员' }}</h3>
      <div v-if="!editing" class="dialog-field">
        <label>用户名 *</label>
        <input v-model="localForm.username" placeholder="请输入用户名" />
      </div>
      <div v-if="!editing" class="dialog-field">
        <label>密码 *</label>
        <input type="password" v-model="localForm.password" placeholder="请输入密码" />
      </div>
      <div class="dialog-field">
        <label>姓名</label>
        <input v-model="localForm.realName" placeholder="请输入姓名" />
      </div>
      <div class="dialog-field">
        <label>邮箱</label>
        <input v-model="localForm.email" placeholder="请输入邮箱" />
      </div>
      <div class="dialog-field">
        <label>手机</label>
        <input v-model="localForm.phone" placeholder="请输入手机号" />
      </div>
      <div class="dialog-field">
        <label>角色 *</label>
        <select v-model="localForm.role" class="filter-select" style="width:100%">
          <option value="TENANT_MEMBER">普通成员</option>
          <option value="TENANT_ADMIN">租户管理员</option>
        </select>
      </div>
      <div v-if="editing" class="dialog-field">
        <label>状态</label>
        <select v-model="localForm.status" class="filter-select" style="width:100%">
          <option value="ACTIVE">正常</option>
          <option value="INACTIVE">停用</option>
        </select>
      </div>
      <div class="dialog-actions">
        <button class="btn btn-soft" @click="closeDialog">取消</button>
        <button class="btn btn-primary" @click="submitForm" :disabled="saving">{{ saving ? '保存中...' : '保存' }}</button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, watch } from 'vue'
import { createDefaultMemberForm, type MemberForm } from '../utils'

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

const localForm = reactive<MemberForm>(createDefaultMemberForm())

watch(
  () => props.form,
  (value) => {
    Object.assign(localForm, createDefaultMemberForm(), value)
  },
  { immediate: true, deep: true }
)

function closeDialog() {
  emit('update:modelValue', false)
}

function submitForm() {
  emit('submit', { ...localForm })
}
</script>

<style scoped>
.filter-select { border: 1px solid #e7ebe7; border-radius: 8px; padding: 8px 12px; font-size: 13px; background: #fff; }
.dialog-overlay { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(7, 59, 54, 0.2); display: flex; align-items: center; justify-content: center; z-index: 1000; }
.dialog { background: #fff; border-radius: 16px; padding: 24px; width: 440px; max-width: 90vw; }
.dialog h3 { margin: 0 0 16px; font-size: 18px; }
.dialog-field { margin-bottom: 14px; }
.dialog-field label { display: block; font-size: 13px; font-weight: 600; margin-bottom: 6px; color: #073b36; }
.dialog-field input, .dialog-field select { width: 100%; border: 1px solid #e7ebe7; border-radius: 10px; padding: 10px 12px; font-size: 14px; outline: none; font-family: inherit; }
.dialog-field input:focus, .dialog-field select:focus { border-color: #29a78f; }
.dialog-actions { display: flex; gap: 12px; justify-content: flex-end; }
</style>
