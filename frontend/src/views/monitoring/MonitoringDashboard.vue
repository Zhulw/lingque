<template>
  <div class="monitoring-page">
    <header class="monitoring-head">
      <div>
        <span class="eyebrow">
          <i class="pulse-dot"></i>
          AI VISIBILITY MULTI-MODEL MONITORING
        </span>
        <h1>AI 可见度多引擎全景诊断</h1>
        <p>
          基于 7 大主流大模型（DeepSeek、Kimi、豆包、通义千问、元宝、ChatGPT、Perplexity）全网并发检测，分析品牌在 AI 问答中的提及率、推荐排位与竞品压制情况。
        </p>
      </div>

      <div class="monitoring-actions">
        <button class="btn-top btn-top--soft" type="button" :disabled="loading" @click="loadDashboard">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M23 4v6h-6M1 20v-6h6M3.51 9a9 9 0 0 1 14.85-3.36L23 10M20.49 15A9 9 0 0 1 5.64 18.36L1 14"/></svg>
          刷新
        </button>

        <button class="btn-top btn-top--primary" type="button" @click="goRuns">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6S2 12 2 12Z"/><circle cx="12" cy="12" r="3"/></svg>
          进入检测任务
        </button>
      </div>
    </header>

    <div v-if="errorMessage" class="dashboard-error" role="alert">
      <span>{{ errorMessage }}</span>
      <button type="button" @click="loadDashboard">重试</button>
    </div>

    <div v-if="loading" class="dashboard-skeleton" aria-busy="true">
      <div class="skeleton-metrics">
        <AppSkeleton v-for="i in 4" :key="i" variant="rect" height="100px" radius="16px" />
      </div>
      <AppSkeleton variant="rect" height="200px" radius="18px" />
    </div>

    <template v-else>
      <!-- 4 大指标卡 -->
      <DashboardStatCards
        :latest-run="latestRun"
        :latest-score="latestScore"
        :total="total"
      />

      <!-- 可见度洞察 -->
      <VisibilityInsightsPanel :runs="runs" :providers="providers" />

      <!-- 引用趋势图 -->
      <CitationTrendPanel :trend="trend" />

      <!-- 关键词排名全景表 -->
      <KeywordRankingPanel />

      <!-- 底部两栏网格：最新检测任务 + 模型接入状态 -->
      <section class="dashboard-bottom-grid">
        <div class="runs-panel">
          <div class="panel-head">
            <div>
              <h3>最新检测任务</h3>
              <p>展示最近创建的 AI 可见度检测任务批次。</p>
            </div>

            <button class="btn-view-all" type="button" @click="goRuns">
              查看全部 →
            </button>
          </div>

          <RecentRunTable
            :runs="runs"
            @detail="goDetail"
          />

          <div v-if="!loading && runs.length === 0" class="empty-state">
            暂无检测任务，点击右上角「进入检测任务」发起全网巡检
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
.monitoring-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
  max-width: 1480px;
  margin: 0 auto;
}

.monitoring-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 24px;
}

.eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #be123c;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.1em;
}

.pulse-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #16a34a;
  box-shadow: 0 0 8px #16a34a;
}

.monitoring-head h1 {
  margin: 6px 0 6px;
  font-size: 24px;
  font-weight: 800;
  color: #2a1a12;
  letter-spacing: -0.01em;
}

.monitoring-head p {
  margin: 0;
  color: #5d736f;
  font-size: 13px;
  line-height: 1.6;
  max-width: 680px;
}

.monitoring-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.btn-top {
  padding: 9px 16px;
  border-radius: 10px;
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  transition: all 0.2s ease;
}

.btn-top--soft {
  border: 1px solid var(--lq-color-border);
  background: #fff;
  color: #be123c;
}
.btn-top--soft:hover { background: #f0fdfa; }

.btn-top--primary {
  border: 1px solid #be123c;
  background: linear-gradient(135deg, #be123c 0%, #064e43 100%);
  color: #fff;
  box-shadow: 0 4px 12px rgba(14, 124, 107, 0.3);
}
.btn-top--primary:hover {
  background: linear-gradient(135deg, #064e43 0%, #043d34 100%);
  transform: translateY(-1px);
}

.dashboard-error {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 12px 18px;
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

.dashboard-bottom-grid {
  display: grid;
  grid-template-columns: 1.3fr 0.9fr;
  gap: 18px;
}

@media (max-width: 1100px) {
  .dashboard-bottom-grid {
    grid-template-columns: 1fr;
  }
}

.runs-panel {
  background: var(--lq-color-surface);
  border: 1px solid var(--lq-color-border);
  border-radius: 18px;
  padding: 22px;
  box-shadow: 0 4px 18px rgba(6, 78, 67, 0.04);
}

.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 16px;
}

.panel-head h3 {
  margin: 0 0 4px;
  font-size: 16px;
  font-weight: 800;
  color: var(--lq-color-text);
}

.panel-head p {
  margin: 0;
  color: var(--lq-color-text-secondary);
  font-size: 12.5px;
}

.btn-view-all {
  border: none;
  background: transparent;
  color: #be123c;
  font-size: 12.5px;
  font-weight: 700;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 6px;
  transition: all 0.15s ease;
}

.btn-view-all:hover {
  background: #f0fdfa;
}

.empty-state {
  padding: 36px;
  text-align: center;
  color: var(--lq-color-text-muted);
  font-size: 13px;
}
</style>
