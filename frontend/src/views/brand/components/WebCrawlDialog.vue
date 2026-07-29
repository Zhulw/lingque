<template>
  <teleport to="body">
    <div v-if="visible" class="dialog-overlay" @click.self="$emit('update:visible', false)">
      <div class="dialog crawl-dialog">
        <header>
          <h3>网页采集</h3>
          <button class="close-btn" @click="closeDialog">&times;</button>
        </header>

        <div class="crawl-body">
          <!-- 步骤1: 输入 URL -->
          <div v-if="step === 'input'" class="step-input">
            <div class="crawl-notice">
              <span class="notice-icon">💡</span>
              <span>温馨提示：支持常见公开网页采集。如目标网站设置了强防护机制，您可随时通过【知识库-添加项】切换为直接文本粘贴模式。</span>
            </div>
            <label>输入网页地址（每行一个 URL，最多 10 个）</label>
            <textarea
              v-model="urlText"
              rows="5"
              placeholder="https://example.com/about&#10;https://example.com/products&#10;https://example.com/faq"
            />
            <p class="hint">支持官网、产品页、关于我们、FAQ 等页面</p>
            <div class="actions">
              <button class="primary-btn" :disabled="!canExtract || extracting" @click="doExtract">
                {{ extracting ? '提交中...' : '开始采集' }}
              </button>
            </div>
            <p v-if="errorText" class="error">{{ errorText }}</p>
          </div>

          <!-- 步骤2: 采集进度 -->
          <div v-else-if="step === 'progress'" class="step-progress">
            <div class="progress-card">
              <div class="progress-head">
                <span class="progress-stage">{{ stageLabel }}</span>
                <span class="progress-percent">{{ progress }}%</span>
              </div>
              <div class="progress-track">
                <div class="progress-fill" :style="{ width: `${progress}%` }" />
              </div>
              <p v-if="progressMessage" class="progress-message">{{ progressMessage }}</p>
              <p v-else-if="task" class="progress-message">
                正在采集 {{ task.completedUrls || 0 }} / {{ task.totalUrls }} 个页面
              </p>
            </div>
            <p v-if="errorText" class="error">{{ errorText }}</p>
          </div>

          <!-- 步骤3: 预览结果 -->
          <div v-else-if="step === 'preview'" class="step-preview">
            <div v-if="results.length === 0" class="empty">未提取到任何知识项</div>

            <div v-for="r in results" :key="r.url" class="result-group">
              <h4>{{ r.pageTitle || r.url }}</h4>
              <p class="url-text">{{ r.url }}</p>

              <div v-if="r.items.length === 0" class="empty-sm">该页面未提取到知识项</div>

              <label
                v-for="(item, idx) in r.items"
                :key="idx"
                class="check-item"
                :class="{ unchecked: !isChecked(r.url, idx) }"
              >
                <input
                  type="checkbox"
                  :checked="isChecked(r.url, idx)"
                  @change="toggleCheck(r.url, idx)"
                />
                <div class="check-content">
                  <span class="pill">{{ categoryLabel(item.category) }}</span>
                  <strong>{{ item.title }}</strong>
                  <p>{{ item.content }}</p>
                  <span class="confidence">置信度 {{ item.confidenceScore }}%</span>
                </div>
              </label>
            </div>

            <div class="actions">
              <button class="ghost-btn" @click="step = 'input'">返回修改</button>
              <button class="primary-btn" :disabled="selectedCount === 0 || importing" @click="doImport">
                {{ importing ? '导入中...' : `导入选中项 (${selectedCount})` }}
              </button>
            </div>
            <p v-if="errorText" class="error">{{ errorText }}</p>
          </div>

          <!-- 步骤4: 完成 -->
          <div v-else-if="step === 'done'" class="step-done">
            <p>成功导入 <strong>{{ importedCount }}</strong> 条知识项到企业知识库</p>
            <p v-if="skippedCount > 0" class="skip-hint">已跳过 {{ skippedCount }} 条重复项</p>
            <div class="actions">
              <button class="primary-btn" @click="close">完成</button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </teleport>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import {
  extractKnowledgeFromUrls,
  getWebCrawlProgressSseUrl,
  getWebCrawlTask,
  importCrawledKnowledge,
  type WebCrawlExtractResult,
  type WebCrawlTask
} from '@/api/knowledge'
import { AuthorizedEventSource } from '@/utils/authorized-event-source'

const props = defineProps<{
  visible: boolean
  brandProfileId?: string | number
}>()

const emit = defineEmits<{
  'update:visible': [value: boolean]
  imported: []
}>()

const step = ref<'input' | 'progress' | 'preview' | 'done'>('input')
const urlText = ref('')
const extracting = ref(false)
const importing = ref(false)
const errorText = ref('')
const results = ref<WebCrawlExtractResult[]>([])
const importedCount = ref(0)
const skippedCount = ref(0)

const task = ref<WebCrawlTask | null>(null)
const progress = ref(0)
const progressStage = ref('')
const progressMessage = ref('')

let eventSource: AuthorizedEventSource | null = null
let pollingTimer: number | undefined

// checkedKeys: url:idx -> boolean
const checkedMap = ref<Record<string, boolean>>({})

watch(() => props.visible, (v) => {
  if (v) {
    reset()
  }
})

function reset() {
  step.value = 'input'
  urlText.value = ''
  extracting.value = false
  importing.value = false
  errorText.value = ''
  results.value = []
  importedCount.value = 0
  skippedCount.value = 0
  task.value = null
  progress.value = 0
  progressStage.value = ''
  progressMessage.value = ''
  checkedMap.value = {}
  stopTracking()
}

function stopTracking() {
  if (eventSource) {
    eventSource.close()
    eventSource = null
  }
  if (pollingTimer) {
    window.clearInterval(pollingTimer)
    pollingTimer = undefined
  }
}

const urls = computed(() =>
  urlText.value
    .split('\n')
    .map((s) => s.trim())
    .filter((s) => s.length > 0 && (s.startsWith('http://') || s.startsWith('https://')))
)

const canExtract = computed(() => urls.value.length > 0 && urls.value.length <= 10)

const selectedCount = computed(() => {
  let count = 0
  for (const r of results.value) {
    for (let i = 0; i < r.items.length; i++) {
      if (isChecked(r.url, i)) count++
    }
  }
  return count
})

const stageLabel = computed(() => {
  const labels: Record<string, string> = {
    start: '准备执行',
    running: '正在采集',
    complete: '采集完成',
    failed: '采集失败',
    unknown: '等待中',
    pending: '等待开始'
  }
  return labels[progressStage.value] || progressStage.value || '等待中'
})

function checkKey(url: string, idx: number) {
  return `${url}::${idx}`
}

function isChecked(url: string, idx: number) {
  const key = checkKey(url, idx)
  return checkedMap.value[key] !== false // default checked
}

function toggleCheck(url: string, idx: number) {
  const key = checkKey(url, idx)
  checkedMap.value[key] = !isChecked(url, idx)
}

function startPollingFallback(taskId: number) {
  pollingTimer = window.setInterval(async () => {
    try {
      const updated = await getWebCrawlTask(taskId)
      task.value = updated
      progress.value = updated.progress || 0
      progressStage.value = updated.progressStage || ''
      if (updated.status === 'COMPLETED' || updated.status === 'FAILED') {
        stopTracking()
        onTaskCompleted(updated)
      }
    } catch {
      // ignore
    }
  }, 3000)
}

function trackProgress(taskId: number) {
  stopTracking()
  progress.value = 0
  progressStage.value = 'pending'
  progressMessage.value = '任务已提交'

  if (typeof fetch === 'undefined') {
    startPollingFallback(taskId)
    return
  }

  try {
    eventSource = new AuthorizedEventSource(getWebCrawlProgressSseUrl(taskId))

    eventSource.addEventListener('progress', (e: MessageEvent) => {
      try {
        const data = JSON.parse(e.data)
        progress.value = Math.max(0, Math.min(100, data.percent ?? 0))
        progressStage.value = data.stage || ''
        progressMessage.value = data.message || ''

        if (data.status === 'success' || data.status === 'failed') {
          stopTracking()
          getWebCrawlTask(taskId).then(onTaskCompleted).catch(() => {})
        }
      } catch {
        // ignore malformed events
      }
    })

    eventSource.onerror = () => {
      stopTracking()
      startPollingFallback(taskId)
    }
  } catch {
    startPollingFallback(taskId)
  }
}

function onTaskCompleted(updated: WebCrawlTask) {
  task.value = updated
  progress.value = updated.progress || 0
  progressStage.value = updated.progressStage || ''

  if (updated.status === 'FAILED') {
    errorText.value = updated.errorMessage || '采集失败'
    step.value = 'input'
    extracting.value = false
    return
  }

  results.value = updated.results || []
  checkedMap.value = {}
  for (const r of results.value) {
    for (let i = 0; i < r.items.length; i++) {
      checkedMap.value[checkKey(r.url, i)] = true
    }
  }
  step.value = 'preview'
  extracting.value = false
}

async function doExtract() {
  extracting.value = true
  errorText.value = ''
  step.value = 'progress'
  try {
    const created = await extractKnowledgeFromUrls({
      urls: urls.value,
      brandProfileId: props.brandProfileId != null ? String(props.brandProfileId) : undefined
    })
    task.value = created
    trackProgress(created.id)
  } catch (e: any) {
    errorText.value = e?.response?.data?.message || e?.message || '采集失败'
    step.value = 'input'
    extracting.value = false
  }
}

async function doImport() {
  importing.value = true
  errorText.value = ''
  try {
    const items: { category: string; title: string; content: string; sourceName: string; confidenceScore: number }[] = []
    for (const r of results.value) {
      for (let i = 0; i < r.items.length; i++) {
        if (isChecked(r.url, i)) {
          const item = r.items[i]
          items.push({
            category: item.category,
            title: item.title,
            content: item.content,
            sourceName: r.url,
            confidenceScore: item.confidenceScore
          })
        }
      }
    }
    const res = await importCrawledKnowledge({
      brandProfileId: props.brandProfileId != null ? String(props.brandProfileId) : undefined,
      items
    })
    importedCount.value = res.importedCount
    skippedCount.value = res.skippedDuplicateCount || 0
    step.value = 'done'
  } catch (e: any) {
    errorText.value = e?.response?.data?.message || e?.message || '导入失败'
  } finally {
    importing.value = false
  }
}

function closeDialog() {
  stopTracking()
  emit('update:visible', false)
}

function close() {
  stopTracking()
  emit('update:visible', false)
  if (importedCount.value > 0) {
    emit('imported')
  }
}

const categoryMap: Record<string, string> = {
  company: '企业',
  product: '产品',
  advantage: '优势',
  case: '案例',
  proof: '资质',
  faq: 'FAQ',
  term: '术语'
}

function categoryLabel(c: string) {
  return categoryMap[c] || c
}
</script>

<style scoped>
.dialog-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.crawl-dialog {
  background: #fff;
  border-radius: 12px;
  width: 720px;
  max-width: 90vw;
  max-height: 80vh;
  display: flex;
  flex-direction: column;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);
}

header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  border-bottom: 1px solid #eee;
}

header h3 {
  margin: 0;
  font-size: 18px;
}

.close-btn {
  background: none;
  border: none;
  font-size: 22px;
  cursor: pointer;
  color: #888;
}

.crawl-body {
  padding: 20px;
  overflow-y: auto;
  flex: 1;
}

.step-input label {
  font-weight: 500;
  display: block;
  margin-bottom: 8px;
}

textarea {
  width: 100%;
  border: 1px solid #ddd;
  border-radius: 8px;
  padding: 10px;
  font-size: 14px;
  resize: vertical;
  box-sizing: border-box;
}

.hint {
  color: #888;
  font-size: 13px;
  margin: 6px 0 12px;
}

.actions {
  display: flex;
  gap: 10px;
  justify-content: flex-end;
  margin-top: 16px;
}

.error {
  color: #e53e3e;
  margin-top: 8px;
  font-size: 14px;
}

.progress-card {
  padding: 16px 18px;
  border: 1px solid #dbeafe;
  border-radius: 16px;
  background: #f8fbff;
}

.progress-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.progress-stage {
  font-weight: 700;
  color: #1e40af;
}

.progress-percent {
  font-size: 14px;
  color: #3b82f6;
  font-weight: 800;
}

.progress-track {
  height: 10px;
  border-radius: 999px;
  background: #dbeafe;
  overflow: hidden;
}

.progress-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #3b82f6, #2563eb);
  transition: width 0.4s ease;
}

.progress-message {
  margin: 10px 0 0;
  font-size: 13px;
  color: #4b5563;
}

.result-group {
  margin-bottom: 20px;
}

.result-group h4 {
  margin: 0 0 4px;
  font-size: 15px;
}

.url-text {
  color: #888;
  font-size: 12px;
  margin: 0 0 10px;
  word-break: break-all;
}

.empty,
.empty-sm {
  color: #999;
  text-align: center;
  padding: 20px;
}

.empty-sm {
  padding: 10px;
  font-size: 13px;
}

.check-item {
  display: flex;
  gap: 10px;
  padding: 10px;
  border: 1px solid #e8e8e8;
  border-radius: 8px;
  margin-bottom: 8px;
  cursor: pointer;
  transition: background 0.15s;
}

.check-item:hover {
  background: #f9f9f9;
}

.check-item.unchecked {
  opacity: 0.5;
}

.check-item input[type='checkbox'] {
  margin-top: 4px;
  flex-shrink: 0;
}

.check-content {
  flex: 1;
  min-width: 0;
}

.check-content strong {
  display: block;
  margin: 4px 0;
}

.check-content p {
  margin: 4px 0;
  font-size: 13px;
  color: #555;
  line-height: 1.5;
}

.pill {
  display: inline-block;
  background: #edf2f7;
  color: #4a5568;
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 10px;
}

.confidence {
  font-size: 12px;
  color: #a0aec0;
}

.step-done {
  text-align: center;
  padding: 30px 0;
}

.step-done p {
  font-size: 16px;
  margin-bottom: 20px;
}

.skip-hint {
  font-size: 13px;
  color: #888;
  margin-top: -12px;
}

.primary-btn {
  background: #3182ce;
  color: #fff;
  border: none;
  padding: 8px 20px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
}

.primary-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.ghost-btn {
  background: none;
  border: 1px solid #ddd;
  padding: 8px 20px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
}

.crawl-notice {
  display: flex;
  align-items: center;
  gap: 8px;
  background: #ebf8ff;
  border: 1px solid #bee3f8;
  color: #2b6cb0;
  padding: 10px 14px;
  border-radius: 8px;
  font-size: 13px;
  margin-bottom: 14px;
  line-height: 1.4;
}

.crawl-notice .notice-icon {
  font-size: 16px;
  flex-shrink: 0;
}
</style>
