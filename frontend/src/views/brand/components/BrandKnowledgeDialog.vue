<template>
  <div v-if="modelValue" class="dialog-mask" @click.self="closeDialog">
    <section class="dialog">
      <div class="dialog-head">
        <div>
          <div class="eyebrow">{{ editing ? 'EDIT KNOWLEDGE' : 'NEW KNOWLEDGE' }}</div>
          <h2>{{ editing ? '编辑知识项' : '新增知识项' }}</h2>
        </div>
        <button class="ghost-btn" type="button" @click="closeDialog">关闭</button>
      </div>

      <div class="form-grid">
        <label>
          <span>知识分类</span>
          <select v-model="form.category">
            <option v-for="item in categoryOptions" :key="item.value" :value="item.value">{{ item.label }}</option>
          </select>
        </label>

        <label>
          <span>状态</span>
          <select v-model="form.status">
            <option value="active">启用</option>
            <option value="inactive">停用</option>
          </select>
        </label>
      </div>

      <label class="full-field">
        <span>标题</span>
        <input v-model="form.title" placeholder="例如：灵雀 GEO 平台适合哪些企业？" />
      </label>

      <label class="full-field">
        <span>知识内容</span>
        <textarea v-model="form.content" rows="8" placeholder="请输入可被 AI 引用的事实内容，尽量准确、具体、可验证。" />
      </label>

      <div class="form-grid">
        <label>
          <span>来源类型</span>
          <select v-model="form.sourceType">
            <option value="manual">人工录入</option>
            <option value="brand_profile">品牌档案</option>
            <option value="upload">资料上传</option>
            <option value="website">官网抓取</option>
          </select>
        </label>

        <label>
          <span>来源名称</span>
          <input v-model="form.sourceName" placeholder="例如：人工录入 / 官网 / 产品手册" />
        </label>

        <label>
          <span>来源链接</span>
          <input v-model="form.sourceUrl" placeholder="https:// 官方网页或可核验资料" />
        </label>

        <label>
          <span>事实标签</span>
          <input v-model="form.tags" placeholder="产品, 价格, 华东区（逗号分隔）" />
        </label>

        <label>
          <span>可信度评分</span>
          <input v-model.number="form.confidenceScore" type="number" min="0" max="100" />
        </label>

        <label>
          <span>排序</span>
          <input v-model.number="form.sortOrder" type="number" />
        </label>
      </div>

      <div class="dialog-actions">
        <button class="secondary-btn" type="button" @click="closeDialog">取消</button>
        <button class="primary-btn" type="button" :disabled="saving" @click="$emit('submit', { ...form })">
          {{ saving ? '保存中...' : '保存知识项' }}
        </button>
        <span v-if="errorMessage" class="error-text">{{ errorMessage }}</span>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { reactive, watch } from 'vue'
import type { BrandKnowledgeItemRequest } from '@/api/knowledge'
import { categoryOptions, defaultKnowledgeForm } from '../utils'

const props = defineProps<{
  modelValue: boolean
  editing: boolean
  initialForm: BrandKnowledgeItemRequest
  resetKey: number
  saving: boolean
  errorMessage: string
}>()

const emit = defineEmits<{
  (event: 'update:modelValue', value: boolean): void
  (event: 'submit', payload: BrandKnowledgeItemRequest): void
}>()

const form = reactive<BrandKnowledgeItemRequest>({ ...defaultKnowledgeForm })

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
  width: min(720px, 88vw);
  height: 100vh;
  overflow: auto;
  background: #ffffff;
  padding: 26px;
  box-sizing: border-box;
  box-shadow: -24px 0 60px rgba(15, 23, 42, 0.22);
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

h2 {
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
select,
textarea {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #d1d5db;
  border-radius: 12px;
  padding: 12px 14px;
  font: inherit;
  background: #ffffff;
  color: #2a1a12;
}

textarea {
  resize: vertical;
  line-height: 1.75;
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
.ghost-btn {
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 800;
}

.primary-btn {
  padding: 12px 18px;
  background: #be123c;
  color: #ffffff;
  box-shadow: 0 8px 18px rgba(79, 91, 255, 0.17);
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

.error-text {
  color: #dc2626;
  font-weight: 800;
}

@media (max-width: 1100px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
