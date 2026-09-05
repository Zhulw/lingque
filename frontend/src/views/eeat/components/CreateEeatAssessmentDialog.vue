<template>
  <div v-if="modelValue" class="overlay" @click.self="closeDialog">
    <div class="dialog">
      <div class="dialog-head">
        <h3>新建 E-E-A-T 评估</h3>
        <button class="btn-close" type="button" @click="closeDialog">×</button>
      </div>

      <div class="dialog-body">
        <label>
          <span>任务名称</span>
          <input v-model.trim="form.name" placeholder="例如：灵雀数据E-E-A-T评估" />
        </label>

        <label>
          <span>品牌名称</span>
          <input v-model.trim="form.brandName" placeholder="例如：灵雀数据科技" />
        </label>

        <label>
          <span>官网地址</span>
          <input v-model.trim="form.websiteUrl" placeholder="例如：https://www.lingquegeo.com" />
        </label>

        <label>
          <span>所属行业</span>
          <input v-model.trim="form.industry" placeholder="例如：GEO优化和AI搜索增长" />
        </label>

        <label>
          <span>内容摘要（可选）</span>
          <textarea
            v-model.trim="form.contentSummary"
            rows="4"
            placeholder="简要描述品牌的核心业务、产品服务、目标客户和竞争优势等信息..."
          ></textarea>
        </label>

        <div v-if="errorMessage" class="form-error">{{ errorMessage }}</div>
      </div>

      <div class="dialog-footer">
        <button class="btn btn-soft" type="button" @click="closeDialog">取消</button>
        <button class="btn btn-dark" type="button" :disabled="creating" @click="submitForm">
          {{ creating ? '评估中...' : '开始评估' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, watch } from 'vue'
import type { EeatAssessmentCreateRequest } from '@/api/eeat'
import { defaultAssessmentForm } from '../utils'

const props = defineProps<{
  modelValue: boolean
  creating: boolean
  errorMessage: string
  resetKey: number
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: boolean): void
  (event: 'submit', payload: EeatAssessmentCreateRequest): void
}>()

const form = reactive({ ...defaultAssessmentForm })

watch(
  () => props.resetKey,
  () => {
    resetForm()
  }
)

function closeDialog() {
  emit('update:modelValue', false)
}

function submitForm() {
  emit('submit', {
    name: form.name,
    brandName: form.brandName,
    websiteUrl: form.websiteUrl || undefined,
    industry: form.industry || undefined,
    contentSummary: form.contentSummary || undefined
  })
}

function resetForm() {
  Object.assign(form, defaultAssessmentForm)
}
</script>

<style scoped>
.overlay {
  position: fixed;
  inset: 0;
  background: rgba(7, 59, 54, 0.3);
  z-index: 1000;
  display: flex;
  align-items: flex-start;
  justify-content: flex-end;
}

.dialog {
  width: min(560px, 92vw);
  background: #fff;
  border-radius: 16px;
  margin: auto;
  max-height: 90vh;
  overflow-y: auto;
}

.dialog-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 24px;
  border-bottom: 1px solid #e7ebe7;
}

.dialog-head h3 {
  margin: 0;
  font-size: 18px;
}

.btn-close {
  border: none;
  background: transparent;
  font-size: 24px;
  cursor: pointer;
  color: #6b5c4a;
  line-height: 1;
}

.dialog-body {
  padding: 20px 24px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.dialog-body label {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.dialog-body label span {
  font-size: 13px;
  font-weight: 700;
  color: #2a1a12;
}

.dialog-body input,
.dialog-body textarea {
  width: 100%;
  border: 1px solid #e7ebe7;
  border-radius: 10px;
  padding: 10px 12px;
  font: inherit;
  font-size: 14px;
  color: #2a1a12;
  background: #fff;
  outline: none;
}

.dialog-body input:focus,
.dialog-body textarea:focus {
  border-color: #be123c;
}

.dialog-body textarea {
  resize: vertical;
  line-height: 1.6;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 16px 24px;
  border-top: 1px solid #e7ebe7;
}

.form-error {
  padding: 10px 12px;
  border-radius: 10px;
  background: #fef2f2;
  color: #dc2626;
  font-size: 13px;
}
</style>
