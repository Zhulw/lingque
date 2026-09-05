<template>
  <div>
    <DetailHeader
      :overview="report?.overview"
      :loading="loading"
      :run-id="String(route.params.id)"
      @back="goBack"
      @refresh="() => loadReport(String(route.params.id))"
    />

    <GeoIndexPanel
      v-if="report"
      :report="report"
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

    <SourceWeightAdvisor v-if="report" :report="report" />

    <DoubaoEcosystemPanel v-if="report" :report="report" />

    <EntityGraphWorkflow v-if="report" />

    <NegativeLoopSop v-if="report" :report="report" />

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
    <div v-else-if="error" class="empty">
      <p>{{ error }}</p>
      <button class="empty__retry" type="button" @click="() => loadReport(String(route.params.id))">重试</button>
    </div>
    <div v-else-if="!report" class="empty">未找到报告</div>
  </div>
</template>

<script setup lang="ts">
import { watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useVisibilityRunDetail } from './composables/useVisibilityRunDetail'
import DetailHeader from './components/detail/DetailHeader.vue'
import GeoIndexPanel from './components/detail/GeoIndexPanel.vue'
import CitationAnalysisPanel from './components/detail/CitationAnalysisPanel.vue'
import BrandSentimentPanel from './components/detail/BrandSentimentPanel.vue'
import SourceWeightAdvisor from './components/detail/SourceWeightAdvisor.vue'
import DoubaoEcosystemPanel from './components/detail/DoubaoEcosystemPanel.vue'
import EntityGraphWorkflow from './components/detail/EntityGraphWorkflow.vue'
import NegativeLoopSop from './components/detail/NegativeLoopSop.vue'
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
  error,
  loadReport: fetchReport
} = useVisibilityRunDetail()

function loadReport(id: string) {
  fetchReport(id)
}

// 路由参数（run id）变化时重新加载，避免详情页展示上一份报告的陈旧数据
watch(
  () => route.params.id,
  (id) => {
    if (id) loadReport(String(id))
  },
  { immediate: true }
)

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

.empty__retry {
  margin-top: 12px;
  padding: 8px 20px;
  border: 1px solid var(--border, #e6dccb);
  border-radius: 8px;
  background: #fff;
  color: #14a68d;
  cursor: pointer;
}

@media (max-width: 1100px) {
  .dashboard-grid {
    grid-template-columns: 1fr;
  }
}
</style>
