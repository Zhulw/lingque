<template>
  <div v-if="modelValue" class="dialog-mask" @click.self="closeDialog">
    <section class="dialog expand-dialog">
      <div class="dialog-head">
        <div>
          <div class="eyebrow">KEYWORD EXPANSION</div>
          <h2>智能扩词</h2>
          <p>基于种子关键词，由 AI 生成同义变体、长尾问题、对比与决策类问题。</p>
        </div>
        <button class="ghost-btn" type="button" @click="closeDialog">关闭</button>
      </div>

      <label class="full-field">
        <span>种子关键词（逗号分隔）</span>
        <input v-model="form.seedKeywords" placeholder="GEO优化, AI可见度, 品牌搜索优化" />
      </label>

      <div class="form-grid">
        <label>
          <span>扩展数量</span>
          <input v-model.number="form.count" type="number" min="5" max="50" />
        </label>
        <label>
          <span>语言风格</span>
          <select v-model="form.tone">
            <option v-for="option in toneOptions" :key="option.value" :value="option.value">
              {{ option.label }}
            </option>
          </select>
        </label>
      </div>

      <div class="dialog-actions">
        <button class="secondary-btn" type="button" @click="closeDialog">取消</button>
        <button class="primary-btn" type="button" :disabled="expanding" @click="$emit('expand', { ...form })">
          {{ expanding ? '扩词中...' : '开始扩词' }}
        </button>
      </div>

      <div v-if="errorMessage" class="upload-error">{{ errorMessage }}</div>

      <div v-if="candidates.length > 0" class="expand-results">
        <div class="expand-results-head">
          <strong>候选词（{{ selectedCandidateIds.length }} / {{ candidates.length }} 已选）</strong>
          <div>
            <button class="ghost-btn" type="button" @click="$emit('select-all')">全选</button>
            <button class="ghost-btn" type="button" @click="$emit('clear-selection')">清空</button>
          </div>
        </div>

        <label
          v-for="candidate in candidates"
          :key="candidate.text"
          class="expand-row"
          :class="{ checked: selectedCandidateIds.includes(candidate.text) }"
        >
          <input
            type="checkbox"
            :checked="selectedCandidateIds.includes(candidate.text)"
            @change="$emit('toggle-candidate', candidate.text)"
          />
          <div>
            <strong>{{ candidate.text }}</strong>
            <span>{{ itemTypeLabel(candidate.itemType) }} · {{ keywordTypeLabel(candidate.keywordType) }} · {{ candidate.intent || '未知意图' }}</span>
          </div>
        </label>

        <button
          class="primary-btn"
          type="button"
          :disabled="selectedCandidateIds.length === 0 || importingCandidates"
          @click="$emit('import-candidates')"
        >
          {{ importingCandidates ? '导入中...' : `导入 ${selectedCandidateIds.length} 条到我的库` }}
        </button>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { reactive, watch } from 'vue'
import type { KeywordExpandCandidate } from '@/api/knowledge'
import {
  defaultExpandForm,
  itemTypeLabel,
  keywordTypeLabel,
  toneOptions,
  type KeywordExpandForm
} from '../utils'

const props = defineProps<{
  modelValue: boolean
  initialForm: KeywordExpandForm
  resetKey: number
  expanding: boolean
  errorMessage: string
  candidates: KeywordExpandCandidate[]
  selectedCandidateIds: string[]
  importingCandidates: boolean
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: boolean): void
  (event: 'expand', payload: KeywordExpandForm): void
  (event: 'toggle-candidate', text: string): void
  (event: 'select-all'): void
  (event: 'clear-selection'): void
  (event: 'import-candidates'): void
}>()

const form = reactive<KeywordExpandForm>({ ...defaultExpandForm })

watch(
  () => props.resetKey,
  () => {
    Object.assign(form, props.initialForm)
  },
  { immediate: true }
)

function closeDialog() {
  emit('update:modelValue', false)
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

.expand-dialog {
  width: min(640px, 88vw);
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

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(220px, 1fr));
  gap: 16px;
}

.full-field {
  display: block;
  margin-top: 16px;
}

label span {
  display: block;
  margin-bottom: 8px;
  font-size: 14px;
  font-weight: 800;
  color: #334155;
}

input,
select {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #d1d5db;
  border-radius: 12px;
  padding: 12px 14px;
  font: inherit;
  background: #ffffff;
  color: #111827;
}

.dialog-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 20px;
  padding-top: 18px;
  border-top: 1px solid #e5e7eb;
}

.upload-error {
  margin: 14px 0;
  padding: 10px 12px;
  border-radius: 12px;
  background: #fef2f2;
  border: 1px solid #fecaca;
  color: #dc2626;
  font-weight: 800;
  font-size: 13px;
}

.expand-results {
  margin-top: 20px;
  padding-top: 20px;
  border-top: 1px solid #e5e7eb;
}

.expand-results-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.expand-results-head > div {
  display: flex;
  gap: 8px;
}

.expand-row {
  display: grid;
  grid-template-columns: auto 1fr;
  gap: 12px;
  padding: 12px;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  margin-bottom: 10px;
  cursor: pointer;
  background: #ffffff;
}

.expand-row.checked {
  background: #f0fdf4;
  border-color: #86efac;
}

.expand-row input {
  width: auto;
  margin-top: 4px;
}

.expand-row strong {
  display: block;
  font-size: 15px;
  color: #111827;
}

.expand-row span {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  color: #64748b;
}

.primary-btn,
.secondary-btn,
.ghost-btn {
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 800;
}

.primary-btn {
  padding: 12px 18px;
  background: #111827;
  color: #ffffff;
}

.secondary-btn {
  padding: 12px 18px;
  background: #eef2ff;
  color: #1f2937;
}

.ghost-btn {
  padding: 10px 14px;
  background: #f3f4f6;
  color: #374151;
}

@media (max-width: 1100px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
