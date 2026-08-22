<template>
  <div class="geo-dashboard">
    <DashboardHero :current-date="currentDate" @navigate="openRoute" />

    <OnboardingCard v-if="showOnboarding" />

    <div v-if="loading" class="dashboard-skeleton" aria-label="首页数据加载中">
      <div class="skeleton-metrics">
        <AppSkeleton v-for="index in 4" :key="index" variant="rect" height="116px" radius="16px" />
      </div>
      <AppSkeleton variant="rect" height="320px" radius="16px" />
    </div>

    <template v-else>
      <div v-if="loadError" class="dashboard-notice">
        <span>部分首页数据暂时不可用，请稍后刷新。</span>
        <button type="button" @click="loadDashboard">重新加载</button>
      </div>

      <DashboardMetricCards :metrics="metricCards" @navigate="openRoute" />

      <VisibilityTrendPanel
        :mention-rates="mentionRates"
        :recommend-rates="recommendRates"
        :trend-dates="trendDates"
      />

      <NextActionsPanel :actions="nextActions" @navigate="openRoute" />

      <RecentActivityPanel :items="latestPublications" @navigate="openRoute" />
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'

import DashboardHero from './components/DashboardHero.vue'
import OnboardingCard from './components/OnboardingCard.vue'
import DashboardMetricCards from './components/DashboardMetricCards.vue'
import NextActionsPanel from './components/NextActionsPanel.vue'
import RecentActivityPanel from './components/RecentActivityPanel.vue'
import VisibilityTrendPanel from './components/VisibilityTrendPanel.vue'
import AppSkeleton from '@/components/common/AppSkeleton.vue'

import { useDashboardPage } from './composables/useDashboardPage'

const router = useRouter()
const {
  loading,
  loadError,
  currentDate,
  metricCards,
  nextActions,
  latestPublications,
  trendDates,
  mentionRates,
  recommendRates,
  loadDashboard
} = useDashboardPage()

const showOnboarding = computed(() => metricCards.length > 0)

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

@media (max-width: 760px) {
  .skeleton-metrics {
    grid-template-columns: 1fr 1fr;
  }
}
</style>
