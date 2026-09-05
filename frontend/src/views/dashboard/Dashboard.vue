<template>
  <div class="geo-dashboard">

    <div v-if="loading" class="dashboard-skeleton" aria-label="首页数据加载中">
      <div class="skeleton-metrics">
        <AppSkeleton v-for="index in 4" :key="index" variant="rect" height="120px" radius="16px" />
      </div>
      <AppSkeleton variant="rect" height="340px" radius="16px" />
    </div>

    <template v-else>
      <div v-if="loadError" class="dashboard-notice">
        <span>部分首页数据暂时不可用，请稍后刷新。</span>
        <button type="button" @click="loadDashboard">重新加载</button>
      </div>

      <!-- 四维核心指标卡 -->
      <DashboardMetricCards :metrics="metricCards" @navigate="openRoute" />

      <!-- AI 可见度趋势大盘 -->
      <VisibilityTrendPanel
        :mention-rates="mentionRates"
        :recommend-rates="recommendRates"
        :trend-dates="trendDates"
      />

      <!-- 双列高阶面板：左侧智能顾问待办，右侧最近内容动态 -->
      <div class="dashboard-bottom-grid">
        <NextActionsPanel :actions="nextActions" @navigate="openRoute" />
        <RecentActivityPanel :items="latestPublications" @navigate="openRoute" />
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'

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
  metricCards,
  nextActions,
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
  gap: 20px;
}

.dashboard-skeleton {
  display: flex;
  flex-direction: column;
  gap: 18px;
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
  padding: 0 16px;
  border-radius: 12px;
  background: #FFFBEB;
  border: 1px solid #FDE68A;
  color: #D97706;
  font-size: 13px;
  font-weight: 600;
}

.dashboard-notice button {
  border: 0;
  background: transparent;
  color: #0F766E;
  font-weight: 750;
  cursor: pointer;
}

.dashboard-bottom-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}

@media (max-width: 1024px) {
  .dashboard-bottom-grid {
    grid-template-columns: 1fr;
  }
}
</style>
