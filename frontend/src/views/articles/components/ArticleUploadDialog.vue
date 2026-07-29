<template>
  <teleport to="body">
    <div v-if="visible" class="article-upload-mask" @click.self="close">
      <section class="article-upload-dialog" role="dialog" aria-modal="true" aria-labelledby="article-upload-title">
        <div class="dialog-head">
          <div>
            <span>UPLOAD ARTICLE</span>
            <h2 id="article-upload-title">上传文章</h2>
            <p>支持 Markdown / Word / TXT / PDF，系统会自动解析标题、正文和标签。</p>
          </div>
          <button class="ghost-btn" type="button" :disabled="uploading" @click="close">关闭</button>
        </div>

        <div
          class="upload-dropzone"
          :class="{ active: isDragging }"
          @dragenter.prevent="isDragging = true"
          @dragover.prevent="isDragging = true"
          @dragleave.prevent="isDragging = false"
          @drop.prevent="handleDrop"
          @click="fileInputRef?.click()"
        >
          <input
            ref="fileInputRef"
            type="file"
            accept=".md,.markdown,.doc,.docx,.txt,.pdf"
            hidden
            @change="handleFileChange"
          />
          <div v-if="uploadFile" class="upload-file">
            <strong>{{ uploadFile.name }}</strong>
            <span>{{ formatFileSize(uploadFile.size) }}</span>
          </div>
          <div v-else class="upload-placeholder">
            <strong>点击选择文件或拖拽到此处</strong>
            <span>支持 .md .doc .docx .txt .pdf，单个文件不超过 20MB</span>
          </div>
        </div>

        <div v-if="uploadError" class="upload-error">{{ uploadError }}</div>

        <div class="dialog-actions">
          <button class="secondary-btn" type="button" :disabled="uploading" @click="close">取消</button>
          <button class="primary-btn" type="button" :disabled="!uploadFile || uploading" @click="handleUpload">
            {{ uploading ? '上传解析中...' : '开始上传' }}
          </button>
        </div>
      </section>
    </div>
  </teleport>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { uploadArticle } from '@/api/content'
import { notifyError, notifySuccess } from '@/utils/feedback'

const visible = defineModel<boolean>({ default: false })
const emit = defineEmits<{
  uploaded: []
}>()

const fileInputRef = ref<HTMLInputElement | null>(null)
const uploadFile = ref<File | null>(null)
const uploading = ref(false)
const uploadError = ref('')
const isDragging = ref(false)

watch(visible, (isVisible) => {
  if (isVisible) reset()
})

function reset() {
  uploadFile.value = null
  uploadError.value = ''
  isDragging.value = false
  if (fileInputRef.value) fileInputRef.value.value = ''
}

function close() {
  if (uploading.value) return
  visible.value = false
  reset()
}

function selectFile(file?: File) {
  if (!file) return
  uploadFile.value = file
  uploadError.value = ''
}

function handleFileChange(event: Event) {
  selectFile((event.target as HTMLInputElement).files?.[0])
}

function handleDrop(event: DragEvent) {
  isDragging.value = false
  selectFile(event.dataTransfer?.files?.[0])
}

function formatFileSize(size: number) {
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / (1024 * 1024)).toFixed(1)} MB`
}

async function handleUpload() {
  if (!uploadFile.value) return
  uploading.value = true
  uploadError.value = ''

  try {
    const result = await uploadArticle(uploadFile.value)
    notifySuccess(`文章上传成功：${result.title || result.articleId}`)
    emit('uploaded')
    visible.value = false
    reset()
  } catch (error) {
    uploadError.value = error instanceof Error
      ? error.message
      : '上传解析失败，请检查文件格式或稍后重试'
    notifyError(error, '上传解析失败，请检查文件格式或稍后重试')
  } finally {
    uploading.value = false
  }
}
</script>

<style scoped>
.article-upload-mask {
  position: fixed;
  inset: 0;
  z-index: 120;
  display: grid;
  place-items: center;
  padding: 24px;
  background: rgba(15, 23, 42, 0.42);
  backdrop-filter: blur(4px);
}

.article-upload-dialog {
  width: min(560px, 100%);
  padding: 24px;
  border: 1px solid #e5e7eb;
  border-radius: 20px;
  background: #fff;
  box-shadow: 0 24px 70px rgba(15, 23, 42, 0.2);
}

.dialog-head,
.dialog-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.dialog-head span {
  color: #6b7280;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.12em;
}

.dialog-head h2,
.dialog-head p {
  margin: 0;
}

.dialog-head h2 {
  margin-top: 5px;
  color: #111827;
  font-size: 22px;
}

.dialog-head p {
  margin-top: 8px;
  color: #6b7280;
  font-size: 13px;
  line-height: 1.6;
}

.upload-dropzone {
  margin: 20px 0;
  padding: 32px;
  border: 2px dashed #d1d5db;
  border-radius: 16px;
  background: #f9fafb;
  text-align: center;
  cursor: pointer;
  transition: 160ms ease;
}

.upload-dropzone.active {
  border-color: #4f5bff;
  background: #f1f3ff;
}

.upload-file strong,
.upload-placeholder strong,
.upload-file span,
.upload-placeholder span {
  display: block;
}

.upload-file strong,
.upload-placeholder strong {
  color: #111827;
  font-size: 16px;
}

.upload-file span,
.upload-placeholder span {
  margin-top: 8px;
  color: #6b7280;
  font-size: 13px;
}

.upload-error {
  margin-bottom: 14px;
  padding: 10px 12px;
  border: 1px solid #fecaca;
  border-radius: 10px;
  background: #fef2f2;
  color: #dc2626;
  font-size: 13px;
  font-weight: 700;
}

.dialog-actions {
  justify-content: flex-end;
}

.primary-btn,
.secondary-btn,
.ghost-btn {
  padding: 10px 16px;
  border: 0;
  border-radius: 10px;
  font-weight: 700;
  cursor: pointer;
}

.primary-btn {
  background: #111827;
  color: #fff;
}

.secondary-btn,
.ghost-btn {
  background: #f3f4f6;
  color: #374151;
}

button:disabled {
  cursor: not-allowed;
  opacity: 0.55;
}
</style>
