<template>
  <div v-if="modelValue" class="dialog-mask" @click.self="closeDialog">
    <section class="dialog csv-dialog">
      <div class="dialog-head">
        <div>
          <div class="eyebrow">CSV IMPORT</div>
          <h2>CSV 导入关键词 / 问题</h2>
          <p>批量导入已有词库，重复项会自动跳过。</p>
        </div>
        <button class="ghost-btn" type="button" @click="closeDialog">关闭</button>
      </div>

      <div class="csv-template">
        <p>CSV 字段：text, itemType, keywordType, questionType, intent, clusterName, scenario, priority</p>
        <button class="link-btn" type="button" @click="$emit('download-template')">下载模板</button>
      </div>

      <div
        class="upload-dropzone"
        :class="{ active: dragging }"
        @dragenter.prevent="dragging = true"
        @dragover.prevent="dragging = true"
        @dragleave.prevent="dragging = false"
        @drop.prevent="handleDrop"
        @click="fileInputRef?.click()"
      >
        <input ref="fileInputRef" type="file" accept=".csv" hidden @change="handleFileChange" />
        <div v-if="file" class="upload-file">
          <strong>{{ file.name }}</strong>
          <span>{{ formatFileSize(file.size) }}</span>
        </div>
        <div v-else class="upload-placeholder">
          <strong>点击选择 CSV 文件或拖拽到此处</strong>
          <span>仅支持 .csv 格式，建议单次 1000 条以内</span>
        </div>
      </div>

      <div v-if="errorMessage" class="upload-error">{{ errorMessage }}</div>
      <div v-if="notice" class="upload-success">{{ notice }}</div>

      <div class="dialog-actions">
        <button class="secondary-btn" type="button" @click="closeDialog">取消</button>
        <button class="primary-btn" type="button" :disabled="!file || uploading" @click="submitFile">
          {{ uploading ? '导入中...' : '开始导入' }}
        </button>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { formatFileSize } from '../utils'

const props = defineProps<{
  modelValue: boolean
  uploading: boolean
  errorMessage: string
  notice: string
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: boolean): void
  (event: 'submit', file: File): void
  (event: 'download-template'): void
}>()

const fileInputRef = ref<HTMLInputElement | null>(null)
const file = ref<File | null>(null)
const dragging = ref(false)

watch(
  () => props.modelValue,
  (visible) => {
    if (!visible) resetFile()
  }
)

function closeDialog() {
  emit('update:modelValue', false)
}

function handleFileChange(event: Event) {
  const target = event.target as HTMLInputElement
  const selected = target.files?.[0]
  if (selected) file.value = selected
}

function handleDrop(event: DragEvent) {
  dragging.value = false
  const selected = event.dataTransfer?.files?.[0]
  if (selected) file.value = selected
}

function submitFile() {
  if (file.value) emit('submit', file.value)
}

function resetFile() {
  file.value = null
  dragging.value = false
  if (fileInputRef.value) fileInputRef.value.value = ''
}
</script>

<style scoped>
.dialog-mask {
  position: fixed;
  inset: 0;
  z-index: 100;
  display: flex;
  justify-content: flex-end;
  background: rgba(15, 23, 42, 0.36);
  backdrop-filter: blur(4px);
}

.dialog {
  width: min(760px, 88vw);
  height: 100vh;
  overflow: auto;
  background: #ffffff;
  padding: 26px;
  box-sizing: border-box;
  box-shadow: -24px 0 60px rgba(15, 23, 42, 0.22);
}

.csv-dialog {
  width: min(560px, 88vw);
}

.dialog-head {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  padding-bottom: 18px;
  border-bottom: 1px solid #e5e7eb;
  margin-bottom: 18px;
}

.eyebrow {
  margin-bottom: 8px;
  font-size: 12px;
  letter-spacing: 0.12em;
  color: #64748b;
  font-weight: 800;
}

h2,
p {
  margin: 0;
}

.csv-template {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin: 12px 0 6px;
  padding: 12px 14px;
  border-radius: 12px;
  background: #f8fafc;
  border: 1px solid #e6dccb;
}

.csv-template p {
  font-size: 13px;
  color: #475569;
  line-height: 1.6;
}

.upload-dropzone {
  margin: 14px 0;
  padding: 32px;
  border: 2px dashed #d1d5db;
  border-radius: 18px;
  background: #f9fafb;
  cursor: pointer;
  transition: all 0.2s ease;
  text-align: center;
}

.upload-dropzone.active {
  border-color: #be123c;
  background: #fde9ec;
}

.upload-file strong,
.upload-placeholder strong {
  display: block;
  font-size: 16px;
  color: #2a1a12;
}

.upload-file span,
.upload-placeholder span {
  display: block;
  margin-top: 8px;
  font-size: 13px;
  color: #6b7280;
}

.upload-error,
.upload-success {
  margin-bottom: 14px;
  padding: 10px 12px;
  border-radius: 12px;
  font-weight: 800;
  font-size: 13px;
}

.upload-error {
  background: #fef2f2;
  border: 1px solid #fecaca;
  color: #dc2626;
}

.upload-success {
  background: #f0fdf4;
  border: 1px solid #a7f3d0;
  color: #047857;
}

.dialog-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 20px;
  padding-top: 18px;
  border-top: 1px solid #e5e7eb;
}

.primary-btn,
.secondary-btn,
.ghost-btn,
.link-btn {
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 800;
}

.primary-btn {
  padding: 12px 18px;
  background: #2a1a12;
  color: #ffffff;
}

.secondary-btn {
  padding: 12px 18px;
  background: #fde9ec;
  color: #1f2937;
}

.ghost-btn {
  padding: 10px 14px;
  background: #f3f4f6;
  color: #3b342b;
}

.link-btn {
  background: transparent;
  color: #be123c;
}
</style>
