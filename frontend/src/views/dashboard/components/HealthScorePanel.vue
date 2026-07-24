<template>
  <div class="health-score-panel">
    <div class="panel-head">
      <div>
        <h3>GEO 健康度评分</h3>
        <p>综合评估品牌在AI搜索生态中的健康状况</p>
      </div>
      <button class="btn btn-sm btn-dark" @click="handleEvaluate">🔄 重新评估</button>
    </div>

    <div v-if="loading" class="loading">评估中...</div>

    <template v-else>
      <div class="score-overview">
        <div class="score-circle">
          <svg viewBox="0 0 100 100" class="score-svg">
            <circle cx="50" cy="50" r="42" fill="none" stroke="#e2e8f0" stroke-width="8" />
            <circle
              cx="50" cy="50" r="42" fill="none"
              :stroke="scoreColor" stroke-width="8"
              stroke-linecap="round"
              :stroke-dasharray="circumference"
              :stroke-dashoffset="dashOffset"
              transform="rotate(-90 50 50)"
            />
          </svg>
          <div class="score-value">
            <span class="score-num">{{ score?.totalScore || 0 }}</span>
            <span class="score-label">/ 100</span>
          </div>
          <div class="score-level" :class="scoreLevel">{{ scoreLevelText }}</div>
        </div>
        <div class="score-note">
          <p>{{ score?.evaluationNote || '点击重新评估获取健康度评分' }}</p>
        </div>
      </div>

      <div class="dimension-cards">
        <div class="dimension-card">
          <div class="dimension-header">
            <span class="dimension-icon">📚</span>
            <span class="dimension-name">品牌知识库完整度</span>
          </div>
          <div class="dimension-bar">
            <div class="dimension-fill" :style="{ width: (score?.knowledgeScore || 0) + '%' }"></div>
          </div>
          <div class="dimension-info">
            <span class="dimension-score">{{ score?.knowledgeScore || 0 }}</span>
            <span class="dimension-detail">{{ score?.knowledge.itemCount || 0 }} 条知识</span>
          </div>
        </div>

        <div class="dimension-card">
          <div class="dimension-header">
            <span class="dimension-icon">✍️</span>
            <span class="dimension-name">内容AI友好度</span>
          </div>
          <div class="dimension-bar">
            <div class="dimension-fill content" :style="{ width: (score?.contentScore || 0) + '%' }"></div>
          </div>
          <div class="dimension-info">
            <span class="dimension-score">{{ score?.contentScore || 0 }}</span>
            <span class="dimension-detail">{{ score?.content.articleCount || 0 }} 篇文章，均分 {{ score?.content.avgScore || 0 }}</span>
          </div>
        </div>

        <div class="dimension-card">
          <div class="dimension-header">
            <span class="dimension-icon">🏷️</span>
            <span class="dimension-name">Schema标记覆盖率</span>
          </div>
          <div class="dimension-bar">
            <div class="dimension-fill schema" :style="{ width: (score?.schemaScore || 0) + '%' }"></div>
          </div>
          <div class="dimension-info">
            <span class="dimension-score">{{ score?.schemaScore || 0 }}</span>
            <span class="dimension-detail">{{ score?.schema.taggedCount || 0 }}/{{ score?.schema.totalCount || 0 }} 篇</span>
          </div>
        </div>

        <div class="dimension-card">
          <div class="dimension-header">
            <span class="dimension-icon">🔍</span>
            <span class="dimension-name">AI引擎可见度</span>
          </div>
          <div class="dimension-bar">
            <div class="dimension-fill visibility" :style="{ width: (score?.visibilityScore || 0) + '%' }"></div>
          </div>
          <div class="dimension-info">
            <span class="dimension-score">{{ score?.visibilityScore || 0 }}</span>
            <span class="dimension-detail">{{ score?.visibility.engineCount || 0 }} 个引擎</span>
          </div>
        </div>
      </div>

      <div v-if="history.length > 1" class="history-section">
        <h4>健康度趋势</h4>
        <VChart :option="historyChartOption" autoresize style="height: 200px;" />
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { LineChart } from 'echarts/charts'
import { GridComponent, TooltipComponent } from 'echarts/components'
import {
  getLatestHealthScore, evaluateHealthScore, getHealthScoreHistory,
  type GeoHealthScoreResponse, type ScoreHistoryResponse
} from '@/api/healthScore'

use([CanvasRenderer, LineChart, GridComponent, TooltipComponent])

const loading = ref(false)
const score = ref<GeoHealthScoreResponse | null>(null)
const history = ref<ScoreHistoryResponse[]>([])

const circumference = 2 * Math.PI * 42

const dashOffset = computed(() => {
  const totalScore = score.value?.totalScore || 0
  return circumference - (totalScore / 100) * circumference
})

const scoreColor = computed(() => {
  const totalScore = score.value?.totalScore || 0
  if (totalScore >= 80) return '#0f766e'
  if (totalScore >= 60) return '#f59e0b'
  if (totalScore >= 40) return '#f97316'
  return '#ef4444'
})

const scoreLevel = computed(() => {
  const totalScore = score.value?.totalScore || 0
  if (totalScore >= 80) return 'excellent'
  if (totalScore >= 60) return 'good'
  if (totalScore >= 40) return 'average'
  return 'poor'
})

const scoreLevelText = computed(() => {
  const totalScore = score.value?.totalScore || 0
  if (totalScore >= 80) return '优秀'
  if (totalScore >= 60) return '良好'
  if (totalScore >= 40) return '一般'
  return '较差'
})

const historyChartOption = computed(() => {
  const dates = history.value.map(h => {
    const date = new Date(h.createdAt)
    return `${date.getMonth() + 1}/${date.getDate()}`
  }).reverse()
  const totalScores = history.value.map(h => h.totalScore).reverse()
  const knowledgeScores = history.value.map(h => h.knowledgeScore).reverse()
  const contentScores = history.value.map(h => h.contentScore).reverse()

  return {
    tooltip: { trigger: 'axis', backgroundColor: '#fff', borderColor: '#e2e8f0', textStyle: { color: '#334155', fontSize: 12 } },
    grid: { top: 8, right: 12, bottom: 24, left: 40 },
    xAxis: {
      type: 'category',
      data: dates,
      axisLine: { lineStyle: { color: '#e2e8f0' } },
      axisLabel: { color: '#64748b', fontSize: 11 }
    },
    yAxis: { type: 'value', max: 100, splitLine: { lineStyle: { color: '#f1f5f9', type: 'dashed' } }, axisLine: { show: false }, axisLabel: { color: '#94a3b8', fontSize: 11 } },
    series: [
      { name: '总分', type: 'line', data: totalScores, smooth: true, itemStyle: { color: '#0f766e' }, lineStyle: { width: 2 }, symbol: 'circle', symbolSize: 4 },
      { name: '知识库', type: 'line', data: knowledgeScores, smooth: true, itemStyle: { color: '#6366f1' }, lineStyle: { width: 1.5, type: 'dashed' }, symbol: 'circle', symbolSize: 3 },
      { name: '内容', type: 'line', data: contentScores, smooth: true, itemStyle: { color: '#f59e0b' }, lineStyle: { width: 1.5, type: 'dashed' }, symbol: 'circle', symbolSize: 3 }
    ]
  }
})

async function loadData() {
  loading.value = true
  try {
    score.value = await getLatestHealthScore()
    history.value = await getHealthScoreHistory(30)
  } catch (e) {
    console.warn('加载健康度评分失败:', e)
  }
  loading.value = false
}

async function handleEvaluate() {
  loading.value = true
  try {
    score.value = await evaluateHealthScore()
    history.value = await getHealthScoreHistory(30)
  } catch (e) {
    console.warn('评估健康度失败:', e)
  }
  loading.value = false
}

onMounted(loadData)
</script>

<style scoped>
.health-score-panel {
  padding: 24px;
  border-radius: 20px;
  background: #fff;
}

.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.panel-head h3 {
  margin: 0;
  font-size: 18px;
  color: #0f172a;
}

.panel-head p {
  margin: 4px 0 0;
  font-size: 13px;
  color: #64748b;
}

.loading {
  padding: 40px;
  text-align: center;
  color: #64748b;
}

.score-overview {
  display: flex;
  align-items: center;
  gap: 24px;
  margin-bottom: 24px;
}

.score-circle {
  position: relative;
  width: 140px;
  height: 140px;
  flex-shrink: 0;
}

.score-svg {
  width: 100%;
  height: 100%;
}

.score-value {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  text-align: center;
}

.score-num {
  font-size: 36px;
  font-weight: 800;
  color: #0f172a;
}

.score-label {
  font-size: 14px;
  color: #64748b;
}

.score-level {
  position: absolute;
  bottom: 8px;
  left: 50%;
  transform: translateX(-50%);
  padding: 4px 14px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
}

.score-level.excellent { background: #d1fae5; color: #047857; }
.score-level.good { background: #fef3c7; color: #b45309; }
.score-level.average { background: #fed7aa; color: #c2410c; }
.score-level.poor { background: #fee2e2; color: #dc2626; }

.score-note {
  flex: 1;
}

.score-note p {
  margin: 0;
  font-size: 13px;
  color: #64748b;
  line-height: 1.6;
}

.dimension-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
  margin-bottom: 24px;
}

.dimension-card {
  padding: 16px;
  border-radius: 14px;
  background: #f8faf9;
}

.dimension-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.dimension-icon {
  font-size: 16px;
}

.dimension-name {
  font-size: 12px;
  font-weight: 600;
  color: #334155;
}

.dimension-bar {
  height: 6px;
  border-radius: 999px;
  background: #e2e8f0;
  margin-bottom: 8px;
  overflow: hidden;
}

.dimension-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #0f766e, #14b8a6);
  transition: width 0.6s ease;
}

.dimension-fill.content {
  background: linear-gradient(90deg, #f59e0b, #fbbf24);
}

.dimension-fill.schema {
  background: linear-gradient(90deg, #6366f1, #8b5cf6);
}

.dimension-fill.visibility {
  background: linear-gradient(90deg, #ec4899, #f472b6);
}

.dimension-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.dimension-score {
  font-size: 20px;
  font-weight: 700;
  color: #0f172a;
}

.dimension-detail {
  font-size: 11px;
  color: #94a3b8;
}

.history-section h4 {
  margin: 0 0 12px;
  font-size: 14px;
  color: #334155;
}

@media (max-width: 1024px) {
  .score-overview {
    flex-direction: column;
    text-align: center;
  }

  .dimension-cards {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 640px) {
  .dimension-cards {
    grid-template-columns: 1fr;
  }
}
</style>