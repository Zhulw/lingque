<template>
  <section class="dashboard-panel health-panel">
    <header class="panel-head">
      <div>
        <span class="panel-eyebrow">GEO HEALTH</span>
        <h2>GEO 健康结构</h2>
        <p>四个维度的综合评估</p>
      </div>
      <button
        class="refresh-button"
        type="button"
        :disabled="loading"
        @click="handleEvaluate"
      >
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M20 11a8 8 0 1 0-2.3 5.7" />
          <path d="M20 5v6h-6" />
        </svg>
        {{ score ? '重新评估' : '立即评估' }}
      </button>
    </header>

    <div v-if="loading" class="health-loading">
      <span class="loading-ring"></span>
      <p>正在评估 GEO 健康度...</p>
    </div>

    <div v-else-if="score" class="health-content">
      <div class="score-overview">
        <div class="score-ring">
          <svg viewBox="0 0 100 100" aria-hidden="true">
            <circle cx="50" cy="50" r="42" class="score-track" />
            <circle
              cx="50"
              cy="50"
              r="42"
              class="score-progress"
              :stroke="scoreColor"
              :stroke-dasharray="circumference"
              :stroke-dashoffset="dashOffset"
            />
          </svg>
          <span>
            <strong>{{ score.totalScore }}</strong>
            <small>/100</small>
          </span>
        </div>

        <div class="score-copy">
          <span :class="['score-level', `is-${scoreLevel}`]">{{ scoreLevelText }}</span>
          <p>{{ score.evaluationNote || '综合品牌知识、内容、Schema 与可见度结果。' }}</p>
        </div>
      </div>

      <div class="dimension-list">
        <div v-for="dimension in dimensions" :key="dimension.label" class="dimension-item">
          <div class="dimension-head">
            <span>{{ dimension.label }}</span>
            <strong>{{ dimension.value }}</strong>
          </div>
          <div class="dimension-track">
            <i
              :class="`is-${dimension.tone}`"
              :style="{ width: `${Math.max(0, Math.min(100, dimension.value))}%` }"
            ></i>
          </div>
          <small>{{ dimension.detail }}</small>
        </div>
      </div>
    </div>

    <div v-else class="health-empty">
      <span class="health-empty__icon">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M12 3l7 3v5c0 4.4-2.8 7.7-7 10-4.2-2.3-7-5.6-7-10V6z" />
          <path d="M8.5 12l2.2 2.2 4.8-5" />
        </svg>
      </span>
      <strong>尚未生成健康评分</strong>
      <p>点击“立即评估”读取当前真实数据。</p>
      <span v-if="loadFailed" class="health-empty__hint">上次读取失败，请稍后重试。</span>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import {
  evaluateHealthScore,
  getLatestHealthScore,
  type GeoHealthScoreResponse
} from '@/api/healthScore'

const loading = ref(false)
const loadFailed = ref(false)
const score = ref<GeoHealthScoreResponse | null>(null)
const circumference = 2 * Math.PI * 42

const dashOffset = computed(() => (
  circumference - ((score.value?.totalScore || 0) / 100) * circumference
))

const scoreColor = computed(() => {
  const value = score.value?.totalScore || 0
  if (value >= 80) return '#10a77b'
  if (value >= 60) return '#4f5bff'
  if (value >= 40) return '#d58b17'
  return '#df4d5a'
})

const scoreLevel = computed(() => {
  const value = score.value?.totalScore || 0
  if (value >= 80) return 'excellent'
  if (value >= 60) return 'good'
  if (value >= 40) return 'average'
  return 'poor'
})

const scoreLevelText = computed(() => {
  const map = {
    excellent: '健康度优秀',
    good: '健康度良好',
    average: '仍有提升空间',
    poor: '需要重点优化'
  }
  return map[scoreLevel.value]
})

const dimensions = computed(() => {
  if (!score.value) return []
  return [
    {
      label: '品牌知识完整度',
      value: score.value.knowledgeScore,
      detail: `${score.value.knowledge.itemCount} 条知识条目`,
      tone: 'primary'
    },
    {
      label: '内容 AI 友好度',
      value: score.value.contentScore,
      detail: `${score.value.content.articleCount} 篇内容`,
      tone: 'violet'
    },
    {
      label: 'Schema 覆盖率',
      value: score.value.schemaScore,
      detail: `${score.value.schema.taggedCount}/${score.value.schema.totalCount} 篇`,
      tone: 'cyan'
    },
    {
      label: 'AI 引擎可见度',
      value: score.value.visibilityScore,
      detail: `${score.value.visibility.engineCount} 个引擎`,
      tone: 'success'
    }
  ]
})

async function loadData() {
  loading.value = true
  loadFailed.value = false

  try {
    score.value = await getLatestHealthScore()
  } catch {
    score.value = null
    loadFailed.value = true
  } finally {
    loading.value = false
  }
}

async function handleEvaluate() {
  loading.value = true
  loadFailed.value = false

  try {
    score.value = await evaluateHealthScore()
  } catch {
    loadFailed.value = true
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.dashboard-panel {
  min-width: 0;
  padding: 21px 22px;
  border: 1px solid var(--lq-color-border);
  border-radius: var(--lq-radius-lg);
  background: var(--lq-color-surface);
  box-shadow: var(--lq-shadow-xs);
}

.health-panel {
  min-height: 372px;
}

.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.panel-eyebrow {
  color: var(--lq-color-primary);
  font-size: 10px;
  font-weight: 760;
  letter-spacing: 0.14em;
}

.panel-head h2 {
  margin: 5px 0 0;
  color: var(--lq-color-text);
  font-size: 18px;
  line-height: 1.25;
  letter-spacing: -0.015em;
}

.panel-head p {
  margin: 5px 0 0;
  color: var(--lq-color-text-muted);
  font-size: 12px;
}

.refresh-button {
  min-height: 32px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 0 10px;
  border: 1px solid var(--lq-color-border);
  border-radius: 9px;
  background: #fff;
  color: var(--lq-color-text-secondary);
  font-size: 11px;
  font-weight: 650;
  cursor: pointer;
}

.refresh-button:hover {
  border-color: #c9ceff;
  color: var(--lq-color-primary);
}

.refresh-button:disabled {
  cursor: wait;
  opacity: 0.6;
}

.refresh-button svg {
  width: 14px;
  height: 14px;
}

.health-content {
  margin-top: 18px;
}

.score-overview {
  display: flex;
  align-items: center;
  gap: 17px;
  padding: 14px;
  border: 1px solid #e6e9ff;
  border-radius: 15px;
  background: linear-gradient(135deg, #fafbff, #f7f5ff);
}

.score-ring {
  position: relative;
  width: 94px;
  height: 94px;
  flex: 0 0 94px;
}

.score-ring svg {
  width: 100%;
  height: 100%;
  transform: rotate(-90deg);
}

.score-ring circle {
  fill: none;
  stroke-width: 8;
}

.score-track {
  stroke: #e6e9f2;
}

.score-progress {
  stroke-linecap: round;
  transition: stroke-dashoffset 0.6s ease;
}

.score-ring > span {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: baseline;
  justify-content: center;
  padding-top: 32px;
}

.score-ring strong {
  color: var(--lq-color-text);
  font-size: 26px;
  line-height: 1;
}

.score-ring small {
  margin-left: 2px;
  color: var(--lq-color-text-muted);
  font-size: 10px;
}

.score-copy {
  min-width: 0;
}

.score-level {
  display: inline-flex;
  min-height: 24px;
  align-items: center;
  padding: 0 9px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 700;
}

.score-level.is-excellent {
  background: var(--lq-color-success-soft);
  color: var(--lq-color-success);
}

.score-level.is-good {
  background: var(--lq-color-primary-soft);
  color: var(--lq-color-primary);
}

.score-level.is-average {
  background: var(--lq-color-warning-soft);
  color: var(--lq-color-warning);
}

.score-level.is-poor {
  background: var(--lq-color-danger-soft);
  color: var(--lq-color-danger);
}

.score-copy p {
  display: -webkit-box;
  margin: 9px 0 0;
  overflow: hidden;
  color: var(--lq-color-text-secondary);
  font-size: 12px;
  line-height: 1.6;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 3;
}

.dimension-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 17px;
}

.dimension-head {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  color: var(--lq-color-text-secondary);
  font-size: 11px;
}

.dimension-head strong {
  color: var(--lq-color-text);
}

.dimension-track {
  height: 6px;
  margin-top: 6px;
  overflow: hidden;
  border-radius: 999px;
  background: #edf0f5;
}

.dimension-track i {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: var(--lq-color-primary);
  transition: width 0.6s ease;
}

.dimension-track i.is-violet {
  background: var(--lq-color-violet);
}

.dimension-track i.is-cyan {
  background: var(--lq-color-cyan);
}

.dimension-track i.is-success {
  background: var(--lq-color-success);
}

.dimension-item small {
  display: block;
  margin-top: 4px;
  color: var(--lq-color-text-muted);
  font-size: 10px;
}

.health-loading,
.health-empty {
  min-height: 272px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  text-align: center;
}

.health-loading p,
.health-empty p {
  margin: 8px 0 0;
  color: var(--lq-color-text-muted);
  font-size: 12px;
}

.loading-ring {
  width: 30px;
  height: 30px;
  border: 3px solid #e4e7ff;
  border-top-color: var(--lq-color-primary);
  border-radius: 50%;
  animation: health-spin 0.8s linear infinite;
}

.health-empty__icon {
  width: 48px;
  height: 48px;
  display: grid;
  place-items: center;
  border-radius: 16px;
  background: var(--lq-color-primary-soft);
  color: var(--lq-color-primary);
}

.health-empty__icon svg {
  width: 24px;
  height: 24px;
}

.health-empty strong {
  margin-top: 13px;
  color: var(--lq-color-text-secondary);
  font-size: 13px;
}

.health-empty__hint {
  margin-top: 9px;
  color: var(--lq-color-danger);
  font-size: 10px;
}

@keyframes health-spin {
  to { transform: rotate(360deg); }
}

@media (prefers-reduced-motion: reduce) {
  .loading-ring {
    animation: none;
  }
}
</style>
