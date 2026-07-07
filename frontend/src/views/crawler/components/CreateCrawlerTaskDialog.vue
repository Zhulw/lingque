<template>
  <div v-if="modelValue" class="overlay" @click.self="closeDialog">
    <div class="dialog">
      <div class="dialog-head">
        <h3>新建抓取任务</h3>
        <button class="btn-close" type="button" @click="closeDialog">×</button>
      </div>

      <div class="dialog-body">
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

        <div v-if="errorMessage" class="form-error">{{ errorMessage }}</div>
      </div>

      <div class="dialog-footer">
        <button class="btn btn-soft" type="button" @click="closeDialog">取消</button>
        <button class="btn btn-dark" type="button" :disabled="creating" @click="submitForm">
          {{ creating ? '抓取中...' : '开始抓取' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import type { CrawlerTaskCreateRequest } from '@/api/crawler'
import { splitLines } from '../utils'

const defaultForm = {
  name: '',
  brandName: '灵雀数据科技',
  brandDomain: ''
}

const quickQuestions = [
  '杭州有哪些做GEO优化的服务商？',
  '灵雀数据科技是做什么的？',
  '企业如何提升AI搜索可见度？',
  'GEO优化和SEO有什么区别？'
]

const props = defineProps<{
  modelValue: boolean
  creating: boolean
  errorMessage: string
  resetKey: number
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: boolean): void
  (event: 'submit', payload: CrawlerTaskCreateRequest): void
}>()

const form = reactive({ ...defaultForm })
const questionsInput = ref('')

watch(
  () => props.resetKey,
  () => {
    resetForm()
  }
)

function closeDialog() {
  emit('update:modelValue', false)
}

function addQuickQuestion(question: string) {
  const current = questionsInput.value.trim()
  questionsInput.value = current ? `${current}\n${question}` : question
}

function submitForm() {
  emit('submit', {
    name: form.name,
    brandName: form.brandName,
    brandDomain: form.brandDomain || undefined,
    questions: splitLines(questionsInput.value),
    providers: ['deepseek']
  })
}

function resetForm() {
  Object.assign(form, defaultForm)
  questionsInput.value = ''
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
  border-color: #29a78f;
}

.dialog-body textarea {
  resize: vertical;
  line-height: 1.6;
}

.quick-questions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  font-size: 12px;
  color: #6d7f7b;
}

.quick-questions button {
  border: 1px solid #e7ebe7;
  background: #fff;
  color: #073b36;
  border-radius: 999px;
  padding: 6px 10px;
  font-size: 12px;
  cursor: pointer;
}

.quick-questions button:hover {
  border-color: #29a78f;
  color: #29a78f;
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
