<template>
  <div>
    <DetailHeader
      :overview="report?.overview"
      :loading="loading"
      @back="goBack"
      @refresh="loadReport"
    />

    <ReportSummaryCards
      v-if="report"
      :overview="report.overview"
    />

    <section v-if="report" class="dashboard-grid">
      <div class="panel">
        <div class="panel-head">
          <div>
            <h3>AI 回答明细</h3>
            <p>每个模型对每个问题的原始回答与可见度分析。</p>
          </div>

          <div class="provider-tabs">
            <button
              v-for="code in allProviders"
              :key="code"
              type="button"
              :class="{ active: filterProvider === code }"
              @click="filterProvider = code"
            >
              {{ code ? providerName(code) : '全部' }}
            </button>
          </div>
        </div>

        <ProviderResponseList :responses="filteredResponses" />
      </div>

      <aside class="side-stack">
        <section v-if="modelSummaries.length" class="panel model-summary">
          <div class="panel-head">
            <div>
              <h3>按模型汇总</h3>
              <p>各引擎对品牌的提及与推荐表现对比。</p>
            </div>
          </div>

          <div class="summary-grid">
            <article v-for="item in modelSummaries" :key="item.provider" class="summary-card">
              <header>
                <b>{{ providerName(item.provider) }}</b>
                <span>{{ item.total }} 条回答</span>
              </header>
              <div class="summary-metrics">
                <div>
                  <span>提及率</span>
                  <strong>{{ Math.round(item.mentionRate * 100) }}%</strong>
                </div>
                <div>
                  <span>推荐率</span>
                  <strong>{{ Math.round(item.recommendRate * 100) }}%</strong>
                </div>
              </div>
              <div class="summary-bar">
                <div
                  class="summary-bar-fill"
                  :style="{ width: `${Math.round(item.mentionRate * 100)}%` }"
                />
              </div>
            </article>
          </div>
        </section>

        <RiskQuestionPanel :risk-questions="report.riskQuestions" />

        <RecommendationPanel :recommendations="report.recommendations" />

        <CompetitorMentionPanel :competitor-mentions="report.competitorMentions" />
      </aside>
    </section>

    <div v-if="loading" class="empty">加载中...</div>
    <div v-if="!loading && !report" class="empty">未找到报告</div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { providerName } from '@/api/visibility'
import { useVisibilityRunDetail } from './composables/useVisibilityRunDetail'
import DetailHeader from './components/detail/DetailHeader.vue'
import ReportSummaryCards from './components/detail/ReportSummaryCards.vue'
import ProviderResponseList from './components/detail/ProviderResponseList.vue'
import RiskQuestionPanel from './components/detail/RiskQuestionPanel.vue'
import RecommendationPanel from './components/detail/RecommendationPanel.vue'
import CompetitorMentionPanel from './components/detail/CompetitorMentionPanel.vue'

const route = useRoute()
const router = useRouter()

const {
  report,
  loading,
  loadReport: fetchReport
} = useVisibilityRunDetail()

const filterProvider = ref('')

const allProviders = computed(() => {
  if (!report.value) return []
  const codes = new Set(report.value.responses.map((item) => item.provider))
  return ['', ...codes]
})

const filteredResponses = computed(() => {
  if (!report.value) return []
  if (!filterProvider.value) return report.value.responses
  return report.value.responses.filter((item) => item.provider === filterProvider.value)
})

interface ModelSummary {
  provider: string
  total: number
  mentioned: number
  recommended: number
  mentionRate: number
  recommendRate: number
}

const modelSummaries = computed<ModelSummary[]>(() => {
  if (!report.value) return []

  const map = new Map<string, ModelSummary>()
  for (const item of report.value.responses) {
    const entry = map.get(item.provider) || {
      provider: item.provider,
      total: 0,
      mentioned: 0,
      recommended: 0,
      mentionRate: 0,
      recommendRate: 0
    }
    entry.total += 1
    if (item.brandMentioned) entry.mentioned += 1
    if (item.recommended) entry.recommended += 1
    map.set(item.provider, entry)
  }

  return [...map.values()]
    .map((entry) => ({
      ...entry,
      mentionRate: entry.total ? entry.mentioned / entry.total : 0,
      recommendRate: entry.total ? entry.recommended / entry.total : 0
    }))
    .sort((a, b) => b.mentionRate - a.mentionRate)
})

onMounted(loadReport)

function loadReport() {
  const id = String(route.params.id)
  fetchReport(id)
}

function goBack() {
  router.push('/workspace/monitoring/runs')
}
</script>

<style scoped>
.side-stack {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.provider-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.provider-tabs button {
  border: 1px solid var(--line);
  border-radius: 999px;
  background: #fff;
  color: var(--muted);
  padding: 6px 12px;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}

.provider-tabs button.active {
  background: var(--ink);
  color: #fff;
  border-color: var(--ink);
}

.model-summary .summary-grid {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.summary-card {
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 12px 14px;
  background: #fff;
}

.summary-card header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.summary-card header span {
  font-size: 12px;
  color: var(--muted);
}

.summary-metrics {
  display: flex;
  gap: 16px;
}

.summary-metrics div {
  display: flex;
  flex-direction: column;
}

.summary-metrics span {
  font-size: 12px;
  color: var(--muted);
}

.summary-metrics strong {
  font-size: 16px;
}

.summary-bar {
  height: 6px;
  border-radius: 999px;
  background: #eef0f4;
  margin-top: 8px;
  overflow: hidden;
}

.summary-bar-fill {
  height: 100%;
  border-radius: 999px;
  background: var(--teal);
}

.empty {
  padding: 24px;
  text-align: center;
  color: var(--muted);
}

@media (max-width: 1100px) {
  .dashboard-grid {
    grid-template-columns: 1fr;
  }
}
</style>
