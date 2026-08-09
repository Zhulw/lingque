<template>
  <div class="geo-dashboard">
    <DashboardHero
      :current-date="currentDate"
      @navigate="openRoute"
    />

    <!-- GEO V2 Multi-LLM Benchmark & Citation Radar -->
    <GeoBenchmarkRadar />

    <!-- GEO V2 RAG Optimizer & Citation Battle Grid -->
    <div class="dashboard-grid dashboard-grid--v2">
      <RagOptimizerPanel />
      <CitationBattleMatrix />
    </div>

    <OnboardingCard />

    <div v-if="loading" class="dashboard-skeleton" aria-label="首页数据加载中">
      <div class="skeleton-metrics">
        <AppSkeleton
          v-for="index in 4"
          :key="index"
          variant="rect"
          height="116px"
          radius="16px"
        />
      </div>
      <div class="skeleton-grid">
        <AppSkeleton variant="rect" height="320px" radius="16px" />
        <AppSkeleton variant="rect" height="320px" radius="16px" />
      </div>
    </div>

    <template v-else>
      <div v-if="loadError" class="dashboard-notice">
        <span>部分首页数据暂时不可用，请稍后刷新。</span>
        <button type="button" @click="loadDashboard">重新加载</button>
      </div>

      <DashboardMetricCards
        :metrics="metricCards"
        @navigate="openRoute"
      />

      <UspFeatureCard @navigate="openRoute" />

      <div class="dashboard-grid dashboard-grid--primary">
        <VisibilityTrendPanel
          :mention-rates="mentionRates"
          :recommend-rates="recommendRates"
          :trend-dates="trendDates"
        />

        <HealthScorePanel />
      </div>

      <AiReferralPanel />

      <div class="dashboard-grid dashboard-grid--secondary">
        <DashboardWorkflowCard
          :steps="workflowSteps"
          @navigate="openRoute"
        />

        <NextActionsPanel
          :actions="nextActions"
          @navigate="openRoute"
        />
      </div>

      <div class="dashboard-grid dashboard-grid--bottom">
        <PlatformPanel :platforms="platforms" />

        <RecentActivityPanel
          :items="latestPublications"
          @navigate="openRoute"
        />
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'

import DashboardHero from './components/DashboardHero.vue'
import OnboardingCard from './components/OnboardingCard.vue'
import DashboardMetricCards from './components/DashboardMetricCards.vue'
import UspFeatureCard from './components/UspFeatureCard.vue'
import DashboardWorkflowCard from './components/DashboardWorkflowCard.vue'
import NextActionsPanel from './components/NextActionsPanel.vue'
import PlatformPanel from './components/PlatformPanel.vue'
import RecentActivityPanel from './components/RecentActivityPanel.vue'
import VisibilityTrendPanel from './components/VisibilityTrendPanel.vue'
import HealthScorePanel from './components/HealthScorePanel.vue'
import AiReferralPanel from './components/AiReferralPanel.vue'
import AppSkeleton from '@/components/common/AppSkeleton.vue'

import GeoBenchmarkRadar from '@/components/dashboard/GeoBenchmarkRadar.vue'
import RagOptimizerPanel from '@/components/optimizer/RagOptimizerPanel.vue'
import CitationBattleMatrix from '@/components/competitor/CitationBattleMatrix.vue'

import { useDashboardPage } from './composables/useDashboardPage'

const router = useRouter()
const {
  loading,
  loadError,
  currentDate,
  metricCards,
  workflowSteps,
  nextActions,
  platforms,
  latestPublications,
  trendDates,
  mentionRates,
  recommendRates,
  loadDashboard
} = useDashboardPage()

onMounted(loadDashboard)

function openRoute(path: string) {
  router.push(path)
}
</script>

<style scoped>
.geo-dashboard {
  width: min(100%, 1540px);
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.dashboard-grid {
  display: grid;
  gap: 16px;
  align-items: stretch;
}

.dashboard-grid--v2 {
  grid-template-columns: minmax(0, 1fr) minmax(0, 1.2fr);
}

.dashboard-grid--primary,
.dashboard-grid--secondary {
  grid-template-columns: minmax(0, 1.72fr) minmax(310px, 0.86fr);
}

.dashboard-grid--bottom {
  grid-template-columns: minmax(330px, 0.86fr) minmax(0, 1.72fr);
}

.dashboard-skeleton {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.skeleton-metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.skeleton-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.72fr) minmax(310px, 0.86fr);
  gap: 16px;
}

.dashboard-notice {
  min-height: 42px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 9px 14px;
  border: 1px solid #f6dba8;
  border-radius: var(--lq-radius-md);
  background: var(--lq-color-warning-soft);
  color: #8a5b11;
  font-size: 13px;
}

.dashboard-notice button {
  padding: 0;
  border: 0;
  background: transparent;
  color: #8a5b11;
  font-weight: 700;
  cursor: pointer;
}

@media (max-width: 1220px) {
  .dashboard-grid--v2,
  .dashboard-grid--primary,
  .dashboard-grid--secondary,
  .dashboard-grid--bottom,
  .skeleton-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .skeleton-metrics {
    grid-template-columns: 1fr 1fr;
  }
}
</style>
