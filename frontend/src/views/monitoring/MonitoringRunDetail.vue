<template>
  <div>
    <DetailHeader
      :overview="report?.overview"
      :loading="loading"
      :run-id="String(route.params.id)"
      @back="goBack"
      @refresh="loadReport"
    />

    <ReportSummaryCards
      v-if="report"
      :overview="report.overview"
    />

    <CitationAnalysisPanel
      v-if="report"
      :citations="report.citations"
    />

    <BreakdownPanel
      v-if="report"
      :region-breakdown="report.regionBreakdown || []"
      :model-breakdown="report.modelBreakdown || []"
    />

    <BrandSentimentPanel v-if="report" :run-id="String(route.params.id)" />

    <section v-if="report" class="dashboard-grid">
      <div class="panel">
        <div class="panel-head">
          <div>
            <h3>AI 回答明细</h3>
            <p>每个模型对每个问题的原始回答与可见度分析。</p>
          </div>
        </div>

        <ProviderResponseList :responses="report.responses" />
      </div>

      <aside class="side-stack">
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
import { onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useVisibilityRunDetail } from './composables/useVisibilityRunDetail'
import DetailHeader from './components/detail/DetailHeader.vue'
import ReportSummaryCards from './components/detail/ReportSummaryCards.vue'
import CitationAnalysisPanel from './components/detail/CitationAnalysisPanel.vue'
import BrandSentimentPanel from './components/detail/BrandSentimentPanel.vue'
import BreakdownPanel from './components/detail/BreakdownPanel.vue'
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
