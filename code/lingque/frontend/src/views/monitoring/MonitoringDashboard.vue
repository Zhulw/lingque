<template>
  <div>
    <div class="page-head">
      <div>
        <span>AI VISIBILITY</span>
        <h1>AI 可见度监测</h1>
        <p>基于多模型批量检测，分析品牌在 AI 回答中的提及率、推荐率和竞品压制情况。</p>
      </div>

      <div class="page-actions">
        <button class="btn btn-soft" type="button" @click="loadRuns">
          刷新
        </button>

        <button class="btn btn-dark" type="button" @click="goRuns">
          进入检测任务
        </button>
      </div>
    </div>

    <VisibilityFilterBar
      v-model:time-range="timeRange"
      v-model:brand-name="brandName"
      v-model:provider="provider"
      @search="loadRuns"
      @reset="resetFilters"
    />

    <DashboardStatCards
      :latest-run="latestRun"
      :latest-score="latestScore"
      :total="total"
    />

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

        <div v-if="loading" class="empty">
          加载中...
        </div>
      </div>

      <ProviderHealthPanel :providers="providers" />
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useMonitoringDashboard } from './composables/useMonitoringDashboard'
import DashboardStatCards from './components/dashboard/DashboardStatCards.vue'
import RecentRunTable from './components/dashboard/RecentRunTable.vue'
import ProviderHealthPanel from './components/dashboard/ProviderHealthPanel.vue'
import VisibilityFilterBar from './components/shared/VisibilityFilterBar.vue'

const router = useRouter()

const {
  runs,
  total,
  loading,
  providers,
  latestRun,
  latestScore,
  timeRange,
  brandName,
  provider,
  loadRuns,
  resetFilters
} = useMonitoringDashboard()

onMounted(loadRuns)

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
</style>
