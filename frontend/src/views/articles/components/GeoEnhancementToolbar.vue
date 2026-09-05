<template>
  <div class="enhance-toolbar">
    <div class="toolbar-copy">
      <div class="toolbar-title-row">
        <span class="toolbar-dot"></span>
        <div class="toolbar-title">一键结构化增强工具箱</div>
      </div>
      <div class="toolbar-desc">为当前内容一键注入大模型高频采纳的结构化事实块，提升多引擎引用与推荐概率</div>
    </div>

    <div class="module-options">
      <label
        v-for="opt in options"
        :key="opt.value"
        class="module-option"
        :class="{ active: selected.includes(opt.value) }"
      >
        <input type="checkbox" :value="opt.value" v-model="selected" :disabled="loading" />
        <div class="module-text">
          <span class="module-name">{{ opt.label }}</span>
          <span class="module-hint">{{ opt.hint }}</span>
        </div>
      </label>
    </div>

    <button class="enhance-btn" :disabled="loading || selected.length === 0" @click="emitEnhance">
      <span v-if="loading" class="spinner"></span>
      {{ loading ? '正在注入...' : '⚡ 一键注入结构化增强' }}
    </button>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'

const props = defineProps<{ loading: boolean }>()
const emit = defineEmits<{ enhance: [types: string[]] }>()

const options = [
  { value: 'TLDR', label: 'TL;DR 首段结论', hint: '置顶一句话核心事实结论' },
  { value: 'FACT_TABLE', label: '参数对比表', hint: '大模型最爱引用 Markdown 表格' },
  { value: 'DIRECT_QA', label: '直接命中 Q&A', hint: '3~5 组高匹配度常见解答' },
  { value: 'SCHEMA', label: 'Schema.org 标记', hint: '标准 JSON-LD 实体数据' }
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
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
  padding: 20px 24px;
  background: #FFFFFF;
  border: 1px solid rgba(226, 232, 240, 0.9);
  border-radius: 16px;
  box-shadow: 0 4px 20px -2px rgba(15, 23, 42, 0.04);
  margin-bottom: 20px;
}

.toolbar-copy {
  min-width: 240px;
}

.toolbar-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.toolbar-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #0F766E;
  box-shadow: 0 0 6px #10B981;
}

.toolbar-title {
  font-size: 15px;
  font-weight: 850;
  color: #0F172A;
  letter-spacing: -0.015em;
}

.toolbar-desc {
  margin-top: 4px;
  font-size: 12.5px;
  color: #64748B;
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
  border: 1px solid #E2E8F0;
  background: #F8FAFC;
  cursor: pointer;
  transition: all var(--lq-transition-fast);
  user-select: none;
}

.module-option:hover {
  border-color: #0F766E;
  background: #FFFFFF;
}

.module-option.active {
  background: #F0FDFA;
  border-color: #0F766E;
  box-shadow: 0 2px 8px rgba(15, 118, 110, 0.08);
}

.module-option input {
  accent-color: #0F766E;
  margin: 0;
  cursor: pointer;
}

.module-text {
  display: flex;
  flex-direction: column;
}

.module-name {
  font-size: 12.5px;
  font-weight: 750;
  color: #0F172A;
}

.module-option.active .module-name {
  color: #0F766E;
}

.module-hint {
  font-size: 10.5px;
  color: #64748B;
}

.enhance-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 10px 20px;
  border: none;
  border-radius: 9999px;
  font-size: 13px;
  font-weight: 750;
  color: #FFFFFF;
  background: #0F766E;
  cursor: pointer;
  box-shadow: 0 4px 14px rgba(15, 118, 110, 0.25);
  transition: all var(--lq-transition-fast);
  white-space: nowrap;
}

.enhance-btn:hover:not(:disabled) {
  background: #0D9488;
  transform: translateY(-1px);
  box-shadow: 0 6px 18px rgba(15, 118, 110, 0.3);
}

.enhance-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.spinner {
  width: 14px;
  height: 14px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: #FFFFFF;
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
