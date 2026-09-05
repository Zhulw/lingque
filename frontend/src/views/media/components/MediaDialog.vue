<template>
  <div v-if="modelValue" class="dialog-overlay" @click.self="closeDialog">
    <div class="dialog dialog-large">
      <h3>{{ editing ? '编辑媒体' : '添加媒体' }}</h3>
      <div class="dialog-field">
        <label>媒体编码 *</label>
        <input v-model="localForm.code" placeholder="请输入媒体编码" :disabled="editing" />
      </div>
      <div class="dialog-field">
        <label>媒体名称 *</label>
        <input v-model="localForm.name" placeholder="请输入媒体名称" />
      </div>
      <div class="dialog-field">
        <label>分类 *</label>
        <select v-model="localForm.category" class="filter-select" style="width:100%">
          <option value="PAID_OFFICIAL">付费官媒</option>
          <option value="THIRD_PARTY">第三方媒体</option>
          <option value="COMMERCIAL">商业媒体</option>
          <option value="SELF_MEDIA">自媒体平台</option>
        </select>
      </div>
      <div class="dialog-field">
        <label>地区</label>
        <input v-model="localForm.region" placeholder="如：北京/上海" />
      </div>
      <div class="dialog-field">
        <label>价格</label>
        <input type="number" v-model="localForm.price" placeholder="媒体价格" />
      </div>
      <div class="dialog-field">
        <label>交付时间</label>
        <input v-model="localForm.deliveryTime" placeholder="如：3-5个工作日" />
      </div>
      <div class="dialog-field">
        <label>标签（逗号分隔）</label>
        <input :value="tags" placeholder="科技,财经,新闻" @input="updateTags" />
      </div>
      <div class="dialog-field">
        <label>备注</label>
        <textarea v-model="localForm.notes" rows="2" placeholder="备注信息"></textarea>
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
import type { MediaCreateRequest } from '@/api/media'
import { createDefaultMediaForm } from '../utils'

const props = defineProps<{
  modelValue: boolean
  editing: boolean
  saving: boolean
  form: MediaCreateRequest
  tags: string
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: boolean): void
  (event: 'update:tags', value: string): void
  (event: 'submit', payload: MediaCreateRequest): void
}>()

const localForm = reactive<MediaCreateRequest>(createDefaultMediaForm())

watch(
  () => props.form,
  (value) => {
    Object.assign(localForm, createDefaultMediaForm(), value)
  },
  { immediate: true, deep: true }
)

function closeDialog() {
  emit('update:modelValue', false)
}

function updateTags(event: Event) {
  const target = event.target as HTMLInputElement
  emit('update:tags', target.value)
}

function submitForm() {
  emit('submit', { ...localForm })
}
</script>

<style scoped>
.filter-select { border: 1px solid #e7ebe7; border-radius: 8px; padding: 8px 12px; font-size: 13px; background: #fff; }
.dialog-overlay { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(7, 59, 54, 0.2); display: flex; align-items: center; justify-content: center; z-index: 1000; }
.dialog { background: #fff; border-radius: 16px; padding: 24px; width: 400px; max-width: 90vw; }
.dialog-large { width: 560px; }
.dialog h3 { margin: 0 0 16px; font-size: 18px; }
.dialog-field { margin-bottom: 14px; }
.dialog-field label { display: block; font-size: 13px; font-weight: 600; margin-bottom: 6px; color: #2a1a12; }
.dialog-field input, .dialog-field textarea, .dialog-field select { width: 100%; border: 1px solid #e7ebe7; border-radius: 10px; padding: 10px 12px; font-size: 14px; outline: none; font-family: inherit; }
.dialog-field input:focus, .dialog-field textarea:focus { border-color: #be123c; }
.dialog-field input:disabled { background: #f5f5f5; color: #999; }
.dialog-actions { display: flex; gap: 12px; justify-content: flex-end; }
</style>
