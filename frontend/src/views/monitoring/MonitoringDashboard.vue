<template>
  <div>
    <div class="page-head">
      <div>
        <span>AI VISIBILITY</span>
        <h1>AI 可见度监测</h1>
        <p>基于多模型批量检测，分析品牌在 AI 回答中的提及率、推荐率和竞品压制情况。</p>
      </div>

      <div class="page-actions">
        <button class="btn btn-soft" type="button" :disabled="loading" @click="loadDashboard">
          刷新
        </button>

        <button class="btn btn-dark" type="button" @click="goRuns">
          进入检测任务
        </button>
      </div>
    </div>

    <div v-if="errorMessage" class="dashboard-error" role="alert">
      <span>{{ errorMessage }}</span>
      <button type="button" @click="loadDashboard">重试</button>
    </div>

    <div v-if="loading" class="dashboard-skeleton" aria-busy="true">
      <div class="skeleton-metrics">
        <AppSkeleton
          v-for="i in 4"
          :key="i"
          variant="rect"
          height="86px"
          radius="12px"
        />
      </div>
      <AppSkeleton variant="rect" height="150px" radius="16px" />
      <AppSkeleton variant="rect" height="120px" radius="16px" />
      <div class="skeleton-two-col">
        <AppSkeleton variant="rect" height="260px" radius="16px" />
        <AppSkeleton variant="rect" height="260px" radius="16px" />
      </div>
    </div>

    <template v-else>
      <DashboardStatCards
        :latest-run="latestRun"
        :latest-score="latestScore"
        :total="total"
      />

      <VisibilityInsightsPanel :runs="runs" :providers="providers" />

      <CitationTrendPanel :trend="trend" />

      <KeywordRankingPanel />

      <section class="dashboard-grid">
        <div class="panel">
          <div class="panel-head">
            <div>
              <h3>最新检测任务</h3>
              <p>展示最近创建的 AI 可见度检测任务。</p>
            </div>

            <button class="text-btn" type="button" @click="goRuns">
              查看全部
            </button>
          </div>

          <RecentRunTable
            :runs="runs"
            @detail="goDetail"
          />

          <div v-if="!loading && runs.length === 0" class="empty">
            暂无检测任务
          </div>
        </div>

        <ProviderHealthPanel :providers="providers" />
      </section>
    </template>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useMonitoringDashboard } from './composables/useMonitoringDashboard'
import DashboardStatCards from './components/dashboard/DashboardStatCards.vue'
import RecentRunTable from './components/dashboard/RecentRunTable.vue'
import ProviderHealthPanel from './components/dashboard/ProviderHealthPanel.vue'
import VisibilityInsightsPanel from './components/dashboard/VisibilityInsightsPanel.vue'
import CitationTrendPanel from './components/dashboard/CitationTrendPanel.vue'
import KeywordRankingPanel from './components/dashboard/KeywordRankingPanel.vue'
import AppSkeleton from '@/components/common/AppSkeleton.vue'

const router = useRouter()

const {
  runs,
  total,
  loading,
  providers,
  latestRun,
  latestScore,
  errorMessage,
  trend,
  loadDashboard
} = useMonitoringDashboard()

onMounted(loadDashboard)

function goRuns() {
  router.push('/workspace/monitoring/runs')
}

function goDetail(id: string) {
  router.push(`/workspace/monitoring/runs/${id}`)
}
</script>

<style scoped>
.empty {
  padding: 24px;
  text-align: center;
  color: var(--muted);
}

.dashboard-error {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
  padding: 12px 16px;
  border: 1px solid #fecaca;
  border-radius: 12px;
  background: #fef2f2;
  color: #b91c1c;
}

.dashboard-error button {
  border: 0;
  background: transparent;
  color: inherit;
  font-weight: 700;
  cursor: pointer;
}

.dashboard-skeleton {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.skeleton-metrics {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}

.skeleton-two-col {
  display: grid;
  grid-template-columns: 1.6fr 1fr;
  gap: 16px;
}

@media (max-width: 1024px) {
  .skeleton-metrics,
  .skeleton-two-col {
    grid-template-columns: 1fr;
  }
}

</style>
