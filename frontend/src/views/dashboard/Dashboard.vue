<template>
  <div class="geo-dashboard">
    <DashboardHero
      :user-name="userName"
      :current-date="currentDate"
      @navigate="openRoute"
    />

    <div v-if="loading" class="dashboard-loading">
      正在加载灵雀 GEO 工作台数据...
    </div>

    <template v-else>
      <DashboardMetricCards
        :metrics="metricCards"
        @navigate="openRoute"
      />

      <DashboardWorkflowCard
        :steps="workflowSteps"
        @navigate="openRoute"
      />

      <HealthScorePanel />

      <div class="dashboard-grid">
        <VisibilityTrendPanel
          :mention-points="mentionPoints"
          :recommend-points="recommendPoints"
          :trend-dates="trendDates"
        />

        <NextActionsPanel
          :actions="nextActions"
          @navigate="openRoute"
        />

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
import DashboardMetricCards from './components/DashboardMetricCards.vue'
import DashboardWorkflowCard from './components/DashboardWorkflowCard.vue'
import NextActionsPanel from './components/NextActionsPanel.vue'
import PlatformPanel from './components/PlatformPanel.vue'
import RecentActivityPanel from './components/RecentActivityPanel.vue'
import VisibilityTrendPanel from './components/VisibilityTrendPanel.vue'
import HealthScorePanel from './components/HealthScorePanel.vue'
import { useDashboardPage } from './composables/useDashboardPage'

const router = useRouter()
const {
  loading,
  userName,
  currentDate,
  metricCards,
  workflowSteps,
  nextActions,
  platforms,
  latestPublications,
  trendDates,
  mentionPoints,
  recommendPoints,
  loadDashboard
} = useDashboardPage()

onMounted(loadDashboard)

function openRoute(path: string) {
  router.push(path)
}
</script>

<style scoped>
.geo-dashboard {
  display: flex;
  flex-direction: column;
  gap: 22px;
}

.dashboard-loading {
  padding: 36px;
  border-radius: 22px;
  background: #ffffff;
  color: #64748b;
  text-align: center;
}

.dashboard-grid {
  display: grid;
  grid-template-columns: 1.5fr 1fr;
  gap: 18px;
}

@media (max-width: 1280px) {
  .dashboard-grid {
    grid-template-columns: 1fr;
  }
}
</style>
