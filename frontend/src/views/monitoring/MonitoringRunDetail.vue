<template>
  <div>
    <DetailHeader
      :overview="report?.overview"
      :loading="loading"
      @back="goBack"
      @refresh="loadReport"
    />

    <ReportSummaryCards v-if="report" :overview="report.overview" />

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
import ReportSummaryCards from './components/detail/ReportSummaryCards.vue'
import ProviderResponseList from './components/detail/ProviderResponseList.vue'
import RiskQuestionPanel from './components/detail/RiskQuestionPanel.vue'
import RecommendationPanel from './components/detail/RecommendationPanel.vue'
import CompetitorMentionPanel from './components/detail/CompetitorMentionPanel.vue'
import DetailHeader from './components/detail/DetailHeader.vue'

const route = useRoute()
const router = useRouter()

const {
  report,
  loading,
  loadReport: fetchReport
} = useVisibilityRunDetail()

onMounted(loadReport)

function goBack() {
  router.push('/workspace/monitoring/runs')
}

function loadReport() {
  const id = String(route.params.id)
  fetchReport(id)
}

</script>

<style scoped>
.side-stack {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

pre {
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.8;
  font-family: inherit;
  background: #f7f8f4;
  border-radius: 12px;
  padding: 14px;
  max-height: 360px;
  overflow: auto;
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
