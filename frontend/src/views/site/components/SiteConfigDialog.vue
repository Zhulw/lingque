<template>
  <div v-if="modelValue" class="dialog-overlay" @click.self="closeDialog">
    <div class="dialog dialog-large">
      <h3>{{ editing ? '编辑站点' : '新建站点' }}</h3>
      <div class="dialog-field">
        <label>站点名称 *</label>
        <input v-model="localForm.siteName" placeholder="请输入站点名称" />
      </div>
      <div class="dialog-field">
        <label>域名</label>
        <input v-model="localForm.domain" placeholder="如：brand.example.com" />
      </div>
      <div class="dialog-field">
        <label>站点描述</label>
        <textarea v-model="localForm.siteDescription" rows="2" placeholder="站点描述"></textarea>
      </div>
      <div class="dialog-field">
        <label>Logo URL</label>
        <input v-model="localForm.logoUrl" placeholder="Logo图片地址" />
      </div>
      <div class="dialog-field">
        <label>SEO关键词（逗号分隔）</label>
        <input v-model="localForm.seoKeywords" placeholder="GEO,品牌增长,AI搜索" />
      </div>
      <div class="dialog-field">
        <label>SEO描述</label>
        <input v-model="localForm.seoDescription" placeholder="SEO描述" />
      </div>
      <div class="dialog-field">
        <label>社交链接</label>
        <input v-model="localForm.socialLinks" placeholder='如：{"wechat":"","weibo":""}' />
      </div>
      <div class="dialog-field">
        <label>联系信息</label>
        <input v-model="localForm.contactInfo" placeholder="联系方式" />
      </div>
      <div class="dialog-field">
        <label>
          <input type="checkbox" v-model="localForm.isActive" /> 启用站点
        </label>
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
import type { SiteConfigCreateRequest } from '@/api/site'
import { createDefaultSiteForm } from '../utils'

const props = defineProps<{
  modelValue: boolean
  editing: boolean
  saving: boolean
  form: SiteConfigCreateRequest
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: boolean): void
  (event: 'submit', payload: SiteConfigCreateRequest): void
}>()

const localForm = reactive<SiteConfigCreateRequest>(createDefaultSiteForm())

watch(
  () => props.form,
  (value) => {
    Object.assign(localForm, createDefaultSiteForm(), value)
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
.dialog-overlay { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(7, 59, 54, 0.2); display: flex; align-items: center; justify-content: center; z-index: 1000; }
.dialog { background: #fff; border-radius: 16px; padding: 24px; width: 400px; max-width: 90vw; }
.dialog-large { width: 560px; max-height: 85vh; overflow-y: auto; }
.dialog h3 { margin: 0 0 16px; font-size: 18px; }
.dialog-field { margin-bottom: 14px; }
.dialog-field label { display: block; font-size: 13px; font-weight: 600; margin-bottom: 6px; color: #073b36; }
.dialog-field input, .dialog-field textarea { width: 100%; border: 1px solid #e7ebe7; border-radius: 10px; padding: 10px 12px; font-size: 14px; outline: none; font-family: inherit; }
.dialog-field input:focus, .dialog-field textarea:focus { border-color: #29a78f; }
.dialog-field input[type="checkbox"] { width: auto; margin-right: 8px; }
.dialog-actions { display: flex; gap: 12px; justify-content: flex-end; }
</style>
