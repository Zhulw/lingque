<template>
  <div class="enhance-toolbar">
    <div class="toolbar-copy">
      <div class="toolbar-title">一键结构化增强</div>
      <div class="toolbar-desc">为文章注入大模型友好的结构化组件，显著提高被 AI 引用与推荐的效率</div>
    </div>

    <div class="module-options">
      <label
        v-for="opt in options"
        :key="opt.value"
        class="module-option"
        :class="{ active: selected.includes(opt.value) }"
      >
        <input type="checkbox" :value="opt.value" v-model="selected" :disabled="loading" />
        <span class="module-name">{{ opt.label }}</span>
        <span class="module-hint">{{ opt.hint }}</span>
      </label>
    </div>

    <button class="enhance-btn" :disabled="loading || selected.length === 0" @click="emitEnhance">
      <span v-if="loading" class="spinner"></span>
      {{ loading ? '正在注入...' : '一键注入增强' }}
    </button>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'

const props = defineProps<{ loading: boolean }>()
const emit = defineEmits<{ enhance: [types: string[]] }>()

const options = [
  { value: 'TLDR', label: 'TL;DR 摘要', hint: '置顶一句话核心结论' },
  { value: 'FACT_TABLE', label: '数据表格', hint: '关键数据可视化呈现' },
  { value: 'DIRECT_QA', label: '直接回答', hint: 'FAQ 快速命中搜索问题' },
  { value: 'SCHEMA', label: 'JSON-LD Schema', hint: '结构化数据标记' }
]

const selected = ref<string[]>(['TLDR', 'DIRECT_QA'])

const emitEnhance = () => {
  if (!props.loading && selected.value.length) {
    emit('enhance', [...selected.value])
  }
}
</script>

<style scoped>
.enhance-toolbar {
  display: flex;
  align-items: center;
  gap: 20px;
  flex-wrap: wrap;
  padding: 18px 20px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 14px;
}

.toolbar-copy {
  min-width: 240px;
}

.toolbar-title {
  font-size: 15px;
  font-weight: 700;
  color: #f1f5f9;
}

.toolbar-desc {
  margin-top: 4px;
  font-size: 12px;
  color: #94a3b8;
}

.module-options {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  flex: 1;
}

.module-option {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  border-radius: 10px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  background: rgba(255, 255, 255, 0.04);
  cursor: pointer;
  transition: all 0.2s;
  user-select: none;
}

.module-option:hover {
  border-color: rgba(56, 189, 248, 0.5);
}

.module-option.active {
  background: rgba(56, 189, 248, 0.14);
  border-color: rgba(56, 189, 248, 0.55);
}

.module-option input {
  accent-color: #38bdf8;
  margin: 0;
}

.module-name {
  font-size: 13px;
  font-weight: 600;
  color: #e2e8f0;
}

.module-hint {
  font-size: 11px;
  color: #64748b;
}

.enhance-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 11px 20px;
  border: none;
  border-radius: 10px;
  font-size: 13px;
  font-weight: 700;
  color: #0f172a;
  background: linear-gradient(135deg, #38bdf8, #818cf8);
  cursor: pointer;
  transition: opacity 0.2s, transform 0.1s;
  white-space: nowrap;
}

.enhance-btn:hover:not(:disabled) {
  opacity: 0.9;
  transform: translateY(-1px);
}

.enhance-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.spinner {
  width: 14px;
  height: 14px;
  border: 2px solid rgba(15, 23, 42, 0.3);
  border-top-color: #0f172a;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

@media (max-width: 900px) {
  .enhance-btn {
    width: 100%;
    justify-content: center;
  }
}
</style>
