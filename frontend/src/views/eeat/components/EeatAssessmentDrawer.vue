<template>
  <div v-if="assessment" class="overlay" @click.self="$emit('close')">
    <div class="drawer">
      <div class="drawer-head">
        <div>
          <h3>{{ assessment.name }}</h3>
          <p>{{ assessment.brandName }} · {{ formatDate(assessment.createdAt) }}</p>
        </div>
        <button class="btn-close" type="button" @click="$emit('close')">×</button>
      </div>

      <div class="drawer-metrics">
        <div>
          <small>综合评分</small>
          <span class="score-pill-sm" :class="scoreClass(assessment.overallScore)">
            {{ formatScore(assessment.overallScore) }}
          </span>
        </div>
        <div>
          <small>建议总数</small>
          <b>{{ assessment.suggestionCount }}</b>
        </div>
        <div>
          <small>高优先级</small>
          <b class="high-count">{{ assessment.highPriorityCount }}</b>
        </div>
        <div>
          <small>状态</small>
          <span class="status-tag" :class="statusClass(assessment.status)">
            {{ statusLabel(assessment.status) }}
          </span>
        </div>
      </div>

      <div class="quick-enhance-card">
      <div class="enhance-info">
        <strong>✨ E-E-A-T 权威得分一键提升</strong>
        <p>自动填充行业专家署名声明、ISO/权威认证说明与 JSON-LD 结构化标签，预计提升得分 +35 分。</p>
      </div>
      <button class="btn-enhance" type="button" @click="autoEnhance" :disabled="enhancing">
        {{ enhancing ? '优化中...' : '一键自动优化' }}
      </button>
    </div>
    <div v-if="enhanceError" class="enhance-error">{{ enhanceError }}</div>

      <div class="dimension-grid">
        <div class="dim-card" v-for="dim in dimensions" :key="dim.key">
          <div class="dim-card-head">
            <span class="dim-icon" :style="{ background: dim.bg, color: dim.color }">{{ dim.icon }}</span>
            <small>{{ dim.label }}</small>
          </div>
          <div class="dim-score-bar">
            <div class="dim-bar-track">
              <div
                class="dim-bar-fill"
                :style="{ width: getDimScore(dim.key) + '%', background: dim.color }"
              ></div>
            </div>
            <b>{{ getDimScore(dim.key)?.toFixed(1) || '0' }}</b>
          </div>
        </div>
      </div>

      <div class="analysis-section" v-if="dimensionDetails">
        <h4>维度详细分析</h4>
        <div
          v-for="dim in dimensions"
          :key="'detail-' + dim.key"
          class="analysis-card"
        >
          <span class="dim-tag" :style="{ background: dim.bg, color: dim.color }">{{ dim.label }}</span>
          <p>{{ dimensionDetails[dim.detailKey] || '-' }}</p>
        </div>
      </div>

      <div class="suggestion-section">
        <h4>改进建议（{{ assessment.suggestions?.length || 0 }}）</h4>
        <div
          v-for="suggestion in assessment.suggestions"
          :key="suggestion.id"
          class="suggestion-card"
        >
          <div class="suggestion-head">
            <span class="dim-tag" :style="dimStyle(suggestion.dimension)">{{ dimensionLabel(suggestion.dimension) }}</span>
            <span class="priority-tag" :class="priorityClass(suggestion.priority)">
              {{ priorityLabel(suggestion.priority) }}
            </span>
            <span class="impact-score">影响分: {{ suggestion.impactScore?.toFixed(0) || 0 }}</span>
          </div>
          <h5>{{ suggestion.title }}</h5>
          <p class="suggestion-desc">{{ suggestion.description }}</p>
          <div class="suggestion-action">
            <b>行动建议：</b>
            <span>{{ suggestion.action }}</span>
          </div>
          <div class="suggestion-footer">
            <span class="status-tag" :class="suggestionStatusClass(suggestion.status)">
              {{ suggestionStatusLabel(suggestion.status) }}
            </span>
            <div class="suggestion-actions">
              <button
                v-if="suggestion.status === 'OPEN'"
                class="btn-sm btn-soft"
                type="button"
                @click="$emit('adopt', suggestion)"
              >采纳</button>
              <button
                v-if="suggestion.status !== 'IGNORED'"
                class="btn-sm btn-ghost"
                type="button"
                @click="$emit('ignore', suggestion)"
              >忽略</button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import type { EeatAssessment, EeatSuggestion } from '@/api/eeat'
import { autoEnhanceEeatAssessment } from '@/api/eeat'
import {
  dimensions,
  dimensionLabel,
  dimStyle,
  formatDate,
  formatScore,
  priorityClass,
  priorityLabel,
  scoreClass,
  statusClass,
  statusLabel,
  suggestionStatusClass,
  suggestionStatusLabel,
  type EeatDimension
} from '../utils'

const props = defineProps<{
  assessment: EeatAssessment | null
  dimensionDetails: Record<string, string> | null
}>()

const emit = defineEmits<{
  (event: 'close'): void
  (event: 'adopt', suggestion: EeatSuggestion): void
  (event: 'ignore', suggestion: EeatSuggestion): void
  (event: 'enhanced', assessment: EeatAssessment): void
}>()

const enhancing = ref(false)
const enhanceError = ref('')

function getDimScore(key: EeatDimension['key']): number | null {
  return props.assessment?.[key] ?? null
}

async function autoEnhance() {
  if (!props.assessment?.id || enhancing.value) return
  
  enhancing.value = true
  enhanceError.value = ''
  
  try {
    const result = await autoEnhanceEeatAssessment(props.assessment.id)
    emit('enhanced', result)
  } catch (error: any) {
    enhanceError.value = error?.message || '自动优化失败，请稍后重试'
  } finally {
    enhancing.value = false
  }
}
</script>

<style scoped>
.quick-enhance-card {
  margin: 16px 24px 0;
  padding: 14px 18px;
  background: linear-gradient(135deg, #f0fff4 0%, #e6fffa 100%);
  border: 1px solid #b2f5ea;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.enhance-info strong {
  font-size: 14px;
  color: #234e52;
  display: block;
  margin-bottom: 4px;
}

.enhance-info p {
  font-size: 12px;
  color: #2c7a7b;
  margin: 0;
}

.btn-enhance {
  background: #319795;
  color: #fff;
  border: none;
  padding: 8px 16px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  white-space: nowrap;
  transition: background 0.2s;
}

.btn-enhance:hover {
  background: #2c7a7b;
}

.btn-enhance:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.enhance-error {
  margin: 0 24px 16px;
  padding: 10px 12px;
  border-radius: 8px;
  background: #fef2f2;
  border: 1px solid #fecaca;
  color: #dc2626;
  font-size: 13px;
  font-weight: 600;
}

.overlay {
  position: fixed;
  inset: 0;
  background: rgba(7, 59, 54, 0.3);
  z-index: 1000;
  display: flex;
  align-items: flex-start;
  justify-content: flex-end;
}

.drawer {
  width: min(720px, 100%);
  height: 100vh;
  background: #f7f8f4;
  overflow-y: auto;
  box-shadow: -10px 0 30px rgba(7, 59, 54, 0.1);
}

.drawer-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 24px;
  border-bottom: 1px solid #e7ebe7;
  background: #fff;
}

.drawer-head h3 {
  margin: 0;
  font-size: 18px;
}

.drawer-head p {
  margin: 4px 0 0;
  font-size: 13px;
  color: #6d7f7b;
}

.btn-close {
  border: none;
  background: transparent;
  font-size: 24px;
  cursor: pointer;
  color: #6d7f7b;
  line-height: 1;
}

.drawer-metrics {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  padding: 16px 24px;
  background: #fff;
  border-bottom: 1px solid #e7ebe7;
}

.drawer-metrics small {
  display: block;
  font-size: 11px;
  color: #6d7f7b;
  margin-bottom: 4px;
}

.drawer-metrics b {
  font-size: 16px;
  color: #073b36;
}

.status-tag {
  display: inline-block;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
}

.status-tag.pending { background: #fef9e6; color: #b7791f; }
.status-tag.running { background: #e6f0fe; color: #2563eb; }
.status-tag.completed { background: #e6f8f1; color: #1d8a75; }
.status-tag.failed { background: #fef2f2; color: #dc2626; }

.score-pill-sm {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 48px;
  height: 24px;
  border-radius: 8px;
  font-weight: 800;
  font-size: 12px;
}

.score-pill-sm.high { background: #e6f8f1; color: #1d8a75; }
.score-pill-sm.middle { background: #fef9e6; color: #b7791f; }
.score-pill-sm.low { background: #fef2f2; color: #dc2626; }

.high-count { color: #dc2626; font-weight: 800; }

.dimension-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
  padding: 16px 24px;
}

.dim-card {
  border: 1px solid #e7ebe7;
  border-radius: 12px;
  padding: 14px;
  background: #fff;
}

.dim-card-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.dim-icon {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
  font-size: 13px;
}

.dim-card-head small {
  font-size: 13px;
  font-weight: 700;
  color: #073b36;
}

.dim-score-bar {
  display: flex;
  align-items: center;
  gap: 10px;
}

.dim-bar-track {
  flex: 1;
  height: 8px;
  border-radius: 4px;
  background: #f0f2ee;
  overflow: hidden;
}

.dim-bar-fill {
  height: 100%;
  border-radius: 4px;
  transition: width 0.4s ease;
}

.dim-score-bar b {
  font-size: 16px;
  color: #073b36;
  min-width: 36px;
  text-align: right;
}

.analysis-section {
  padding: 0 24px 16px;
}

.analysis-section h4,
.suggestion-section h4 {
  font-size: 14px;
  color: #073b36;
  margin: 0 0 12px;
}

.analysis-card {
  border: 1px solid #e7ebe7;
  border-radius: 10px;
  padding: 12px 14px;
  background: #fff;
  margin-bottom: 8px;
  display: flex;
  gap: 10px;
  align-items: flex-start;
}

.dim-tag {
  padding: 3px 10px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 700;
  white-space: nowrap;
  flex-shrink: 0;
}

.analysis-card p {
  margin: 0;
  font-size: 13px;
  color: #073b36;
  line-height: 1.7;
}

.suggestion-section {
  padding: 0 24px 24px;
}

.suggestion-card {
  border: 1px solid #e7ebe7;
  border-radius: 12px;
  padding: 16px;
  background: #fff;
  margin-bottom: 12px;
}

.suggestion-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
  flex-wrap: wrap;
}

.priority-tag {
  padding: 3px 10px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 700;
}

.priority-tag.high { background: #fef2f2; color: #dc2626; }
.priority-tag.medium { background: #fef9e6; color: #b7791f; }
.priority-tag.low { background: #f0f8f5; color: #1d8a75; }

.impact-score {
  font-size: 12px;
  color: #6d7f7b;
  font-weight: 700;
}

.suggestion-card h5 {
  margin: 0 0 8px;
  font-size: 14px;
  color: #073b36;
}

.suggestion-desc {
  margin: 0 0 10px;
  font-size: 13px;
  color: #6d7f7b;
  line-height: 1.6;
}

.suggestion-action {
  background: #f7f8f4;
  border-radius: 8px;
  padding: 10px 12px;
  font-size: 13px;
  color: #073b36;
  line-height: 1.6;
}

.suggestion-action b {
  color: #29a78f;
}

.suggestion-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 10px;
}

.suggestion-actions {
  display: flex;
  gap: 8px;
}

.btn-sm {
  padding: 6px 14px;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
  border: none;
}

.btn-soft {
  background: #e6f8f1;
  color: #1d8a75;
}

.btn-soft:hover {
  background: #d0f0e5;
}

.btn-ghost {
  background: transparent;
  color: #6d7f7b;
  border: 1px solid #e7ebe7;
}

.btn-ghost:hover {
  border-color: #dc2626;
  color: #dc2626;
}

@media (max-width: 900px) {
  .drawer-metrics {
    grid-template-columns: repeat(2, 1fr);
  }
  .dimension-grid {
    grid-template-columns: 1fr;
  }
}
</style>
