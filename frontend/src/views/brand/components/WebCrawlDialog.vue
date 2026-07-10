<template>
  <teleport to="body">
    <div v-if="visible" class="dialog-overlay" @click.self="$emit('update:visible', false)">
      <div class="dialog crawl-dialog">
        <header>
          <h3>网页采集</h3>
          <button class="close-btn" @click="$emit('update:visible', false)">&times;</button>
        </header>

        <div class="crawl-body">
          <!-- 步骤1: 输入 URL -->
          <div v-if="step === 'input'" class="step-input">
            <label>输入网页地址（每行一个 URL，最多 10 个）</label>
            <textarea
              v-model="urlText"
              rows="5"
              placeholder="https://example.com/about&#10;https://example.com/products&#10;https://example.com/faq"
            />
            <p class="hint">支持官网、产品页、关于我们、FAQ 等页面</p>
            <div class="actions">
              <button class="primary-btn" :disabled="!canExtract || extracting" @click="doExtract">
                {{ extracting ? '采集中...' : '开始采集' }}
              </button>
            </div>
            <p v-if="errorText" class="error">{{ errorText }}</p>
          </div>

          <!-- 步骤2: 预览结果 -->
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

          <!-- 步骤3: 完成 -->
          <div v-else-if="step === 'done'" class="step-done">
            <p>成功导入 <strong>{{ importedCount }}</strong> 条知识项到品牌知识库</p>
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
  importCrawledKnowledge,
  type WebCrawlExtractResult
} from '@/api/knowledge'

const props = defineProps<{
  visible: boolean
  brandProfileId?: string | number
}>()

const emit = defineEmits<{
  'update:visible': [value: boolean]
  imported: []
}>()

const step = ref<'input' | 'preview' | 'done'>('input')
const urlText = ref('')
const extracting = ref(false)
const importing = ref(false)
const errorText = ref('')
const results = ref<WebCrawlExtractResult[]>([])
const importedCount = ref(0)

// checkedKeys: url:idx -> boolean
const checkedMap = ref<Record<string, boolean>>({})

watch(() => props.visible, (v) => {
  if (v) {
    step.value = 'input'
    urlText.value = ''
    results.value = []
    checkedMap.value = {}
    errorText.value = ''
    importedCount.value = 0
  }
})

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

async function doExtract() {
  extracting.value = true
  errorText.value = ''
  try {
    const res = await extractKnowledgeFromUrls({
      urls: urls.value,
      brandProfileId: props.brandProfileId != null ? String(props.brandProfileId) : undefined
    })
    results.value = res
    // 默认全选
    checkedMap.value = {}
    for (const r of res) {
      for (let i = 0; i < r.items.length; i++) {
        checkedMap.value[checkKey(r.url, i)] = true
      }
    }
    step.value = 'preview'
  } catch (e: any) {
    errorText.value = e?.response?.data?.message || e?.message || '采集失败'
  } finally {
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
    step.value = 'done'
  } catch (e: any) {
    errorText.value = e?.response?.data?.message || e?.message || '导入失败'
  } finally {
    importing.value = false
  }
}

function close() {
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
</style>
