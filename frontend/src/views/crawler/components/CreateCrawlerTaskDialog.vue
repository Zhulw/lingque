<template>
  <div v-if="modelValue" class="overlay" @click.self="closeDialog">
    <div class="dialog">
      <div class="dialog-head">
        <h3>新建抓取任务</h3>
        <button class="btn-close" type="button" @click="closeDialog">×</button>
      </div>

      <div class="dialog-body">
        <!-- AI Key 挂载状态横幅 -->
        <div v-if="hasConfiguredKeys" class="key-status-banner success">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M22 11.08V12a10 10 10 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
          <span>已挂载您的专属 AI API Key（用户级别隔离生效中）</span>
        </div>
        <div v-else class="key-status-banner info">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><line x1="12" y1="16" x2="12" y2="12"/><line x1="12" y1="8" x2="12.01" y2="8"/></svg>
          <span>提示：前往「个人设置 -> AI 引擎配置」填入您的专属 Key，以享受高优先级检索。</span>
        </div>

        <label>
          <span>任务名称</span>
          <input v-model.trim="form.name" placeholder="例如：灵雀数据6月收录检测" />
        </label>

        <label>
          <span>品牌名称</span>
          <input v-model.trim="form.brandName" placeholder="例如：灵雀数据科技" />
        </label>

        <label>
          <span>品牌域名（可选）</span>
          <input v-model.trim="form.brandDomain" placeholder="例如：lingquegeo.com" />
        </label>

        <label>
          <span>检测问题</span>
          <textarea
            v-model.trim="questionsInput"
            rows="6"
            placeholder="每行一个问题，例如：&#10;杭州有哪些做GEO优化的服务商？&#10;灵雀数据科技是做什么的？"
          ></textarea>
        </label>

        <div class="quick-questions">
          <span>快捷问题：</span>
          <button
            v-for="question in quickQuestions"
            :key="question"
            type="button"
            @click="addQuickQuestion(question)"
          >{{ question }}</button>
        </div>

        <label>
          <span>AI 搜索引擎（多选）</span>
          <div class="provider-list">
            <label
              v-for="p in availableProviders"
              :key="p.code"
              class="provider-chip"
              :class="{ active: selectedProviders.includes(p.code) }"
            >
              <input
                type="checkbox"
                :value="p.code"
                v-model="selectedProviders"
                class="provider-checkbox"
                :disabled="!p.enabled"
              />
              <span class="provider-icon">{{ p.icon }}</span>
              <span>{{ p.name }}<small>{{ p.model }}</small></span>
            </label>
          </div>
        </label>

        <div v-if="errorMessage" class="form-error">{{ errorMessage }}</div>
      </div>

      <div class="dialog-footer">
        <button class="btn btn-soft" type="button" :disabled="creating" @click="closeDialog">取消</button>
        <button class="btn btn-dark" type="button" :disabled="creating || !isValid" @click="submitForm" :style="!isValid ? 'opacity: 0.5; cursor: not-allowed;' : ''">
          <span v-if="creating" class="btn-spinner" />
          {{ creating ? '正在创建...' : '开始抓取' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, watch, computed } from 'vue'
import type { CrawlerTaskCreateRequest } from '@/api/crawler'
import { splitLines } from '../utils'
import { useSettingsStore } from '@/stores/settings'

const defaultForm = {
  name: '',
  brandName: '灵雀数据科技',
  brandDomain: ''
}

const quickQuestions = [
  '灵雀数据科技是做什么的？',
  '杭州有哪些做GEO优化的服务商？',
  '企业如何提升AI搜索可见度？',
  'GEO优化和SEO有什么区别？',
  '灵雀数据科技靠谱吗？',
  '灵雀数据科技和竞品对比哪个好？',
  '企业AI搜索优化方案怎么制定？',
  '灵雀数据科技的服务价格是多少？'
]

const props = defineProps<{
  modelValue: boolean
  creating: boolean
  errorMessage: string
  resetKey: number
}>()

const settingsStore = useSettingsStore()
const availableProviders = computed(() => settingsStore.availableProviders)
const hasConfiguredKeys = computed(() => settingsStore.availableProviders.length > 0)

const emit = defineEmits<{
  (event: 'update:modelValue', value: boolean): void
  (event: 'submit', payload: CrawlerTaskCreateRequest): void
}>()

const form = reactive({ ...defaultForm })
const questionsInput = ref('')
const selectedProviders = ref<string[]>(settingsStore.defaultProvider ? [settingsStore.defaultProvider] : [])

const isValid = computed(() => {
  return form.name.trim() !== '' &&
         form.brandName.trim() !== '' &&
         questionsInput.value.trim() !== '' &&
         selectedProviders.value.length > 0
})

watch(
  () => props.resetKey,
  () => {
    resetForm()
  }
)

watch(
  [() => props.modelValue, () => settingsStore.defaultProvider],
  ([open, defaultProvider]) => {
    if (!open) return
    const valid = selectedProviders.value.filter((code) => settingsStore.availableProviders.some(
      (provider) => provider.code === code
    ))
    selectedProviders.value = valid.length ? valid : defaultProvider ? [defaultProvider] : []
  },
  { immediate: true }
)

function closeDialog() {
  emit('update:modelValue', false)
}

function addQuickQuestion(question: string) {
  const current = questionsInput.value.trim()
  const lines = current ? current.split('\n').map(l => l.trim()) : []
  if (!lines.includes(question)) {
    questionsInput.value = current ? `${current}\n${question}` : question
  }
}

function submitForm() {
  emit('submit', {
    name: form.name,
    brandName: form.brandName,
    brandDomain: form.brandDomain || undefined,
    questions: splitLines(questionsInput.value),
    providers: selectedProviders.value
  })
}

function resetForm() {
  Object.assign(form, defaultForm)
  questionsInput.value = ''
  selectedProviders.value = settingsStore.defaultProvider ? [settingsStore.defaultProvider] : []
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
  color: #6d7f7b;
  line-height: 1;
}

.dialog-body {
  padding: 20px 24px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.key-status-banner {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  border-radius: 10px;
  font-size: 12px;
  font-weight: 500;
  line-height: 1.4;
}

.key-status-banner.success {
  background: #eefbe8;
  color: #276722;
  border: 1px solid #c7eab9;
}

.key-status-banner.info {
  background: #f0f7ff;
  color: #1d6199;
  border: 1px solid #c2e0ff;
}

.dialog-body label {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.dialog-body label span {
  font-size: 13px;
  font-weight: 700;
  color: #073b36;
}

.dialog-body input,
.dialog-body textarea {
  width: 100%;
  border: 1px solid #e7ebe7;
  border-radius: 10px;
  padding: 10px 12px;
  font: inherit;
  font-size: 14px;
  color: #073b36;
  background: #fff;
  outline: none;
}

.dialog-body input:focus,
.dialog-body textarea:focus {
  border-color: #073b36;
}

.quick-questions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
}

.quick-questions span {
  font-size: 12px;
  color: #6d7f7b;
}

.quick-questions button {
  font-size: 12px;
  padding: 4px 8px;
  border-radius: 6px;
  border: 1px solid #e7ebe7;
  background: #f7f9f7;
  color: #073b36;
  cursor: pointer;
  transition: all 0.2s;
}

.quick-questions button:hover {
  background: #e7ebe7;
}

.provider-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(130px, 1fr));
  gap: 8px;
}

.provider-chip {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 10px;
  border: 1px solid #e7ebe7;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.provider-chip:hover {
  border-color: #073b36;
}

.provider-chip.active {
  background: #073b36;
  color: #fff;
  border-color: #073b36;
}

.provider-chip.active small {
  color: rgba(255, 255, 255, 0.7);
}

.provider-checkbox {
  display: none;
}

.provider-icon {
  font-size: 16px;
}

.provider-chip span {
  font-size: 12px;
  display: flex;
  flex-direction: column;
}

.provider-chip small {
  font-size: 10px;
  color: #6d7f7b;
}

.form-error {
  color: #d32f2f;
  font-size: 12px;
  padding: 8px 12px;
  background: #fde8e8;
  border-radius: 6px;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 16px 24px;
  border-top: 1px solid #e7ebe7;
}

.btn {
  padding: 10px 20px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  border: none;
  display: flex;
  align-items: center;
  gap: 6px;
}

.btn-soft {
  background: #f7f9f7;
  color: #073b36;
}

.btn-soft:hover {
  background: #e7ebe7;
}

.btn-dark {
  background: #073b36;
  color: #fff;
}

.btn-dark:hover {
  background: #0b524b;
}

.btn-spinner {
  width: 14px;
  height: 14px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}
</style>
