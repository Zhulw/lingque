<template>
  <main class="admin-dashboard">
    <header class="dashboard-hero">
      <div>
        <span>PLATFORM COMMAND CENTER</span>
        <h1>平台运营指挥中心</h1>
        <p>统一掌握租户增长、商业收入、AI 用量、内容审核与监测任务健康状态。</p>
      </div>
      <div class="dashboard-hero__actions">
        <div class="sync-status" :class="{ 'is-syncing': loading, 'is-error': errorMessage }">
          <i></i>
          <span>{{ loading ? '正在同步数据' : errorMessage ? '同步异常' : '数据已同步' }}</span>
          <small v-if="lastSyncedAt">{{ formatLastSynced(lastSyncedAt) }}</small>
        </div>
        <label class="refresh-control">
          <span>自动刷新</span>
          <select v-model.number="autoRefreshSeconds" @change="configureAutoRefresh">
            <option :value="0">关闭</option>
            <option :value="60">每 1 分钟</option>
            <option :value="300">每 5 分钟</option>
            <option :value="900">每 15 分钟</option>
          </select>
        </label>
        <button type="button" :disabled="loading" @click="loadDashboard">{{ loading ? '刷新中…' : '刷新数据' }}</button>
      </div>
    </header>

    <div v-if="errorMessage" class="dashboard-alert"><span>{{ errorMessage }}</span><button @click="loadDashboard">重试</button></div>

    <section class="admin-insight" :class="`is-${insightTone}`" aria-live="polite">
      <div class="admin-insight__icon">{{ insightTone === 'success' ? '✓' : insightTone === 'warning' ? '!' : 'i' }}</div>
      <div>
        <span>运营摘要</span>
        <strong>{{ insightHeadline }}</strong>
        <p>{{ insightDescription }}</p>
      </div>
      <router-link v-if="insightAction" :to="insightAction.url">{{ insightAction.label }} →</router-link>
    </section>

    <section class="admin-kpis" aria-label="平台核心指标">
      <article><small>企业租户</small><strong>{{ summary.totalTenants }}</strong><p>{{ summary.activeTenants }} 个正常运行</p><i class="is-indigo"></i></article>
      <article><small>注册用户</small><strong>{{ summary.totalUsers }}</strong><p>今日新增 {{ summary.todayNewUsers }}</p><i class="is-blue"></i></article>
      <article><small>内容资产</small><strong>{{ summary.totalArticles }}</strong><p>今日新增 {{ summary.todayArticles }}</p><i class="is-violet"></i></article>
      <article><small>本月收入</small><strong>{{ formatMoney(summary.monthlyIncome) }}</strong><p>{{ summary.activeSubscriptions }} 个有效订阅</p><i class="is-green"></i></article>
      <article><small>今日 AI 调用</small><strong>{{ summary.todayAiRequests }}</strong><p>预估成本 ¥{{ formatCost(summary.todayAiCost) }}</p><i class="is-cyan"></i></article>
      <article><small>今日监测任务</small><strong>{{ summary.todayVisibilityRuns }}</strong><p>24h 成功率 {{ successRate }}</p><i class="is-teal"></i></article>
      <article><small>订阅覆盖率</small><strong>{{ subscriptionCoverage }}%</strong><p>{{ summary.activeTenants }} 个活跃租户</p><i class="is-sky"></i></article>
      <article><small>运营待办</small><strong>{{ totalPending }}</strong><p>{{ summary.failedVisibilityRuns24h }} 个任务异常</p><i :class="totalPending ? 'is-orange' : 'is-green'"></i></article>
    </section>

    <section class="admin-charts" aria-label="平台趋势图表">
      <article class="admin-panel chart-panel chart-panel--wide">
        <header><div><span>7 DAY GROWTH</span><h2>平台增长趋势</h2></div><small>用户 / 租户 / 内容新增</small></header>
        <div class="growth-legend"><span class="users">用户</span><span class="tenants">租户</span><span class="articles">内容</span></div>
        <div class="growth-chart">
          <div v-for="item in dashboard.growthTrend" :key="item.day" class="growth-column">
            <div class="growth-bars">
              <i class="users" :style="barHeight(item.newUsers)" :title="`新增用户 ${item.newUsers}`"></i>
              <i class="tenants" :style="barHeight(item.newTenants)" :title="`新增租户 ${item.newTenants}`"></i>
              <i class="articles" :style="barHeight(item.newArticles)" :title="`新增内容 ${item.newArticles}`"></i>
            </div>
            <small>{{ item.day }}</small>
          </div>
        </div>
      </article>

      <article class="admin-panel chart-panel">
        <header><div><span>PLAN MIX</span><h2>套餐分布</h2></div></header>
        <div v-if="subscriptionDistribution.length" class="chart-box">
          <VChart :option="subscriptionOption" autoresize />
        </div>
        <div v-else class="chart-empty">暂无订阅数据</div>
      </article>

      <article class="admin-panel chart-panel">
        <header><div><span>AI USAGE</span><h2>AI 用量趋势</h2></div><small>近 7 天调用与成本</small></header>
        <div v-if="aiUsageTrend.length" class="chart-box">
          <VChart :option="aiUsageOption" autoresize />
        </div>
        <div v-else class="chart-empty">暂无 AI 用量</div>
      </article>

      <article class="admin-panel chart-panel">
        <header><div><span>REVIEW FLOW</span><h2>内容审核趋势</h2></div><small>近 7 天新增 / 通过 / 驳回</small></header>
        <div v-if="reviewTrend.length" class="chart-box">
          <VChart :option="reviewOption" autoresize />
        </div>
        <div v-else class="chart-empty">暂无审核数据</div>
      </article>

      <article class="admin-panel chart-panel">
        <header><div><span>VISIBILITY HEALTH</span><h2>监测任务健康</h2></div><small>近 7 天成功 / 失败</small></header>
        <div v-if="visibilityTrend.length" class="chart-box">
          <VChart :option="visibilityOption" autoresize />
        </div>
        <div v-else class="chart-empty">暂无监测数据</div>
      </article>

      <aside class="admin-panel action-panel">
        <header><div><span>OPERATION QUEUE</span><h2>运营处置队列</h2></div></header>
        <div class="action-list">
          <router-link v-for="item in dashboard.actionQueue" :key="item.type" :to="item.actionUrl" :class="`is-${item.severity}`">
            <b>{{ item.count }}</b><span><strong>{{ item.title }}</strong><small>{{ item.description }}</small></span><em>{{ item.actionLabel }} →</em>
          </router-link>
        </div>
      </aside>
    </section>

    <section class="admin-panel tenant-panel">
      <header><div><span>TENANT HEALTH</span><h2>租户健康度</h2><p>聚合账号活跃、套餐订阅、内容资产与可见度任务使用情况。</p></div><router-link to="/platform/users">管理全部用户 →</router-link></header>
      <div class="tenant-table-wrap">
        <table>
          <thead><tr><th>企业空间</th><th>健康状态</th><th>套餐</th><th>订阅到期</th><th>用户</th><th>内容资产</th><th>监测任务</th><th>最近活动</th></tr></thead>
          <tbody>
            <tr v-for="tenant in dashboard.tenantHealth" :key="tenant.tenantId">
              <td><strong>{{ tenant.tenantName }}</strong><small>Tenant #{{ tenant.tenantId }}</small></td>
              <td><span :class="['health-tag', `is-${tenant.health}`]"><i></i>{{ healthText(tenant.health) }}</span></td>
              <td><span class="plan-tag">{{ tenant.planName || '未订阅' }}</span></td>
              <td>{{ formatEndDate(tenant.subscriptionEndDate) }}</td>
              <td>{{ tenant.activeUserCount }}/{{ tenant.userCount }} 活跃</td><td>{{ tenant.articleCount }}</td><td>{{ tenant.visibilityRunCount }}</td>
              <td>{{ formatActivity(tenant.lastActivityAt) }}</td>
            </tr>
            <tr v-if="!loading && !dashboard.tenantHealth.length"><td colspan="8" class="empty-cell">暂无租户数据</td></tr>
          </tbody>
        </table>
      </div>
    </section>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { BarChart, LineChart, PieChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent } from 'echarts/components'
import { getPlatformDashboard, type PlatformDashboard } from '@/api/platform'

use([CanvasRenderer, BarChart, LineChart, PieChart, GridComponent, TooltipComponent, LegendComponent])

const emptyDashboard: PlatformDashboard = {
  summary: {
    totalTenants: 0, activeTenants: 0, totalUsers: 0, activeUsers: 0,
    activeSubscriptions: 0, pendingCertifications: 0, pendingArticles: 0,
    failedVisibilityRuns24h: 0, todayNewUsers: 0, todayArticles: 0,
    totalArticles: 0, monthlyIncome: 0, todayAiRequests: 0, todayAiCost: 0,
    todayVisibilityRuns: 0, visibilityOkRuns24h: 0, visibilityFailRuns24h: 0
  },
  growthTrend: [], tenantHealth: [], actionQueue: [],
  subscriptionDistribution: [], aiUsageTrend: [], reviewTrend: [], visibilityTrend: []
}
const dashboard = ref<PlatformDashboard>(emptyDashboard)
const loading = ref(false)
const errorMessage = ref('')
const lastSyncedAt = ref<Date | null>(null)
const autoRefreshSeconds = ref(0)
let refreshTimer: ReturnType<typeof setInterval> | undefined
const summary = computed(() => dashboard.value.summary)
const totalPending = computed(() => summary.value.pendingCertifications + summary.value.pendingArticles)
const subscriptionCoverage = computed(() => summary.value.activeTenants
  ? Math.round(summary.value.activeSubscriptions / summary.value.activeTenants * 100) : 0)
const maxGrowth = computed(() => Math.max(1, ...dashboard.value.growthTrend.flatMap(item => [item.newUsers, item.newTenants, item.newArticles])))
const successRate = computed(() => {
  const ok = summary.value.visibilityOkRuns24h
  const fail = summary.value.visibilityFailRuns24h
  const total = (ok || 0) + (fail || 0)
  if (!total) return '--'
  return `${Math.round(total > 0 ? (ok || 0) / total * 100 : 0)}%`
})

const subscriptionDistribution = computed(() => dashboard.value.subscriptionDistribution)
const aiUsageTrend = computed(() => dashboard.value.aiUsageTrend)
const reviewTrend = computed(() => dashboard.value.reviewTrend)
const visibilityTrend = computed(() => dashboard.value.visibilityTrend)
const insightTone = computed<'success' | 'warning' | 'info'>(() => {
  if (errorMessage.value) return 'warning'
  if (totalPending.value || summary.value.failedVisibilityRuns24h) return 'warning'
  return 'success'
})
const insightHeadline = computed(() => {
  if (errorMessage.value) return '平台数据同步需要关注'
  if (totalPending.value) return `当前有 ${totalPending.value} 项运营待办`
  if (summary.value.failedVisibilityRuns24h) return `近 24 小时有 ${summary.value.failedVisibilityRuns24h} 个监测任务异常`
  return '平台运行平稳，暂时没有需要处置的事项'
})
const insightDescription = computed(() => {
  if (errorMessage.value) return '请重试同步；若持续失败，请检查后端、Redis 与外部 AI 供应商状态。'
  if (summary.value.pendingArticles) return `内容审核队列中有 ${summary.value.pendingArticles} 篇文章，建议优先完成审核以保持交付节奏。`
  if (summary.value.pendingCertifications) return `有 ${summary.value.pendingCertifications} 个企业认证待处理，完成后可解锁对应租户能力。`
  if (summary.value.failedVisibilityRuns24h) return '建议打开监测任务详情，确认失败原因并重试，避免影响租户的 GEO 结果追踪。'
  return `当前 ${summary.value.activeTenants} 个活跃租户、${summary.value.activeSubscriptions} 个有效订阅正在服务中。`
})
const insightAction = computed(() => {
  if (summary.value.pendingArticles) return { label: '处理内容审核', url: '/platform/articles' }
  if (summary.value.pendingCertifications) return { label: '处理企业认证', url: '/platform/certifications' }
  if (summary.value.failedVisibilityRuns24h) return { label: '查看监测任务', url: '/monitoring/records' }
  return null
})

const chartTooltip = {
  backgroundColor: 'rgba(255,255,255,0.98)',
  borderColor: '#e4e9f2',
  borderWidth: 1,
  padding: [9, 11],
  textStyle: { color: '#27324b', fontSize: 12 },
  axisPointer: { lineStyle: { color: '#cbd5e5', type: 'dashed' } }
}
const chartAxisLabel = { color: '#7b879d', fontSize: 11 }
const chartSplitLine = { lineStyle: { color: '#edf1f7', type: 'dashed' as const } }
const pieColors = ['#5b55e8', '#129c8c', '#7c67e8', '#3b82f6', '#d49a3a', '#d45770', '#0e8f82']

const subscriptionOption = computed(() => ({
  tooltip: { trigger: 'item' as const, ...chartTooltip, valueFormatter: (value: unknown) => `${value} 个租户` },
  legend: { bottom: 0, icon: 'circle', itemWidth: 8, itemHeight: 8, textStyle: { color: '#8a94a6', fontSize: 11 } },
  series: [{
    type: 'pie',
    radius: ['50%', '72%'],
    center: ['50%', '44%'],
    avoidLabelOverlap: true,
    itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
    label: { show: false },
    emphasis: { label: { show: true, fontSize: 13, fontWeight: 650 as const } },
    color: pieColors,
    data: subscriptionDistribution.value.map(item => ({ name: item.name, value: item.value }))
  }]
}))

const aiUsageOption = computed(() => ({
  tooltip: { trigger: 'axis' as const, ...chartTooltip },
  legend: { data: ['调用次数', '预估成本'], top: 0, right: 0, icon: 'circle', itemWidth: 8, itemHeight: 8, textStyle: { color: '#8a94a6', fontSize: 11 } },
  grid: { top: 34, right: 8, bottom: 24, left: 8, containLabel: true },
  xAxis: { type: 'category' as const, data: aiUsageTrend.value.map(item => item.day), axisLine: { lineStyle: { color: '#e4e9f2' } }, axisTick: { show: false }, axisLabel: chartAxisLabel },
  yAxis: [
    { type: 'value' as const, axisLine: { show: false }, axisTick: { show: false }, axisLabel: chartAxisLabel, splitLine: chartSplitLine },
    { type: 'value' as const, axisLine: { show: false }, axisTick: { show: false }, axisLabel: { ...chartAxisLabel, formatter: '¥{value}' }, splitLine: { show: false } }
  ],
  series: [
    {
      name: '调用次数', type: 'bar' as const, data: aiUsageTrend.value.map(item => item.requests),
      barMaxWidth: 22, itemStyle: { color: '#5b55e8', borderRadius: [4, 4, 0, 0] }
    },
    {
      name: '预估成本', type: 'line' as const, yAxisIndex: 1, data: aiUsageTrend.value.map(item => Number(item.cost)),
      smooth: 0.32, showSymbol: true, symbol: 'circle', symbolSize: 6,
      lineStyle: { width: 2.5, color: '#129c8c' }, itemStyle: { color: '#129c8c', borderColor: '#fff', borderWidth: 2 }
    }
  ]
}))

const reviewOption = computed(() => ({
  tooltip: { trigger: 'axis' as const, ...chartTooltip },
  legend: { data: ['新增', '通过', '驳回'], top: 0, right: 0, icon: 'circle', itemWidth: 8, itemHeight: 8, textStyle: { color: '#8a94a6', fontSize: 11 } },
  grid: { top: 34, right: 8, bottom: 24, left: 8, containLabel: true },
  xAxis: { type: 'category' as const, data: reviewTrend.value.map(item => item.day), axisLine: { lineStyle: { color: '#e4e9f2' } }, axisTick: { show: false }, axisLabel: chartAxisLabel },
  yAxis: { type: 'value' as const, axisLine: { show: false }, axisTick: { show: false }, axisLabel: chartAxisLabel, splitLine: chartSplitLine },
  series: [
    { name: '新增', type: 'bar' as const, stack: 'total', data: reviewTrend.value.map(item => item.newArticles), barMaxWidth: 24, itemStyle: { color: '#5b55e8' } },
    { name: '通过', type: 'bar' as const, stack: 'total', data: reviewTrend.value.map(item => item.approved), barMaxWidth: 24, itemStyle: { color: '#129c8c' } },
    { name: '驳回', type: 'bar' as const, stack: 'total', data: reviewTrend.value.map(item => item.rejected), barMaxWidth: 24, itemStyle: { color: '#d45770' } }
  ]
}))

const visibilityOption = computed(() => ({
  tooltip: { trigger: 'axis' as const, ...chartTooltip },
  legend: { data: ['成功', '失败'], top: 0, right: 0, icon: 'circle', itemWidth: 8, itemHeight: 8, textStyle: { color: '#8a94a6', fontSize: 11 } },
  grid: { top: 34, right: 8, bottom: 24, left: 8, containLabel: true },
  xAxis: { type: 'category' as const, data: visibilityTrend.value.map(item => item.day), axisLine: { lineStyle: { color: '#e4e9f2' } }, axisTick: { show: false }, axisLabel: chartAxisLabel },
  yAxis: { type: 'value' as const, axisLine: { show: false }, axisTick: { show: false }, axisLabel: chartAxisLabel, splitLine: chartSplitLine },
  series: [
    { name: '成功', type: 'bar' as const, stack: 'v', data: visibilityTrend.value.map(item => item.success), barMaxWidth: 24, itemStyle: { color: '#129c8c' } },
    { name: '失败', type: 'bar' as const, stack: 'v', data: visibilityTrend.value.map(item => item.failed), barMaxWidth: 24, itemStyle: { color: '#d45770' } }
  ]
}))

async function loadDashboard() {
  loading.value = true; errorMessage.value = ''
  try {
    dashboard.value = await getPlatformDashboard()
    lastSyncedAt.value = new Date()
  }
  catch (error) {
    const detail = error instanceof Error ? error.message : ''
    errorMessage.value = detail
      ? `平台运营数据加载失败：${detail}`
      : '平台运营数据加载失败，请检查服务状态后重试'
  }
  finally { loading.value = false }
}
function configureAutoRefresh() {
  if (refreshTimer) clearInterval(refreshTimer)
  refreshTimer = undefined
  if (autoRefreshSeconds.value > 0) refreshTimer = setInterval(loadDashboard, autoRefreshSeconds.value * 1000)
}
function formatLastSynced(value: Date) {
  return `更新于 ${value.toLocaleTimeString('zh-CN', { hour12: false })}`
}
function barHeight(value: number) { return { height: `${Math.max(value ? 8 : 2, value / maxGrowth.value * 100)}%` } }
function healthText(value: string) { return ({ healthy: '健康', at_risk: '需关注', suspended: '已停用' } as Record<string, string>)[value] || value }
function formatActivity(value?: string) { return value ? new Date(value).toLocaleString('zh-CN', { hour12: false }) : '暂无活动' }
function formatEndDate(value?: string | null) {
  if (!value) return '--'
  const date = new Date(value)
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}
function formatMoney(value: number) {
  return `¥${Number(value || 0).toLocaleString('zh-CN', { maximumFractionDigits: 0 })}`
}
function formatCost(value: number) {
  return Number(value || 0).toFixed(2)
}
onMounted(loadDashboard)
onUnmounted(() => { if (refreshTimer) clearInterval(refreshTimer) })
</script>

<style scoped>
.admin-dashboard { padding: 28px; color: #172033; }
.dashboard-hero { position: relative; display: flex; justify-content: space-between; gap: 24px; padding: 28px 30px; overflow: hidden; border-radius: 22px; color: #fff; background: linear-gradient(125deg,#172554,#1e40af 58%,#be123c); box-shadow: 0 16px 38px rgba(30,64,175,.18); }
.dashboard-hero::after { content:""; position:absolute; right:-40px; top:-90px; width:280px; height:280px; border:50px solid rgba(255,255,255,.08); border-radius:50%; }
.dashboard-hero span,.admin-panel header span { font-size:11px; font-weight:800; letter-spacing:.14em; opacity:.76; }
.dashboard-hero h1 { margin:7px 0; font-size:30px; }.dashboard-hero p { margin:0; color:#fbe3e7; }
.dashboard-hero button { z-index:1; align-self:flex-start; padding:10px 16px; border:1px solid rgba(255,255,255,.3); border-radius:10px; color:#fff; background:rgba(255,255,255,.12); cursor:pointer; }
.dashboard-alert { display:flex; justify-content:space-between; margin-top:16px; padding:12px 16px; border:1px solid #fecaca; border-radius:10px; color:#b91c1c; background:#fef2f2; }.dashboard-alert button { border:0; color:inherit; background:none; cursor:pointer; }
.admin-kpis { display:grid; grid-template-columns:repeat(4,1fr); gap:14px; margin:18px 0; }
.admin-kpis article { position:relative; padding:19px; overflow:hidden; border:1px solid #e5eaf2; border-radius:16px; background:#fff; box-shadow:0 5px 16px rgba(15,23,42,.04); }.admin-kpis small { color:#718096; }.admin-kpis strong { display:block; margin:8px 0 3px; font-size:29px; }.admin-kpis p { margin:0; color:#8490a4; font-size:12px; }.admin-kpis i { position:absolute; right:0; top:0; width:5px; height:100%; }.is-indigo{background:#be123c}.is-blue{background:#1d4ed8}.is-green{background:#16a34a}.is-orange{background:#f59e0b}.is-violet{background:#8b5cf6}.is-cyan{background:#c28e20}.is-teal{background:#c28e20}.is-sky{background:#1d4ed8}
.admin-charts { display:grid; grid-template-columns:repeat(3,minmax(0,1fr)); gap:16px; }
.admin-panel { padding:21px; border:1px solid #e5eaf2; border-radius:17px; background:#fff; box-shadow:0 5px 16px rgba(15,23,42,.035); }.admin-panel header { display:flex; align-items:flex-start; justify-content:space-between; gap:16px; }.admin-panel header span { color:#be123c; }.admin-panel h2 { margin:5px 0 0; font-size:18px; }.admin-panel header p,.admin-panel header small { margin:5px 0 0; color:#8490a4; font-size:12px; }
.chart-panel { min-height: 300px; }.chart-panel--wide { grid-column: span 2; }
.chart-box { height: 240px; margin-top: 14px; }.chart-box > div { width: 100%; height: 100%; }
.chart-empty { display:grid; place-items:center; height:240px; margin-top:14px; color:#94a3b8; font-size:12px; border:1px dashed #e6dccb; border-radius:12px; }
.growth-legend { display:flex; justify-content:flex-end; gap:14px; margin-top:8px; color:#64748b; font-size:11px; }.growth-legend span::before { content:""; display:inline-block; width:7px; height:7px; margin-right:5px; border-radius:2px; }.growth-legend .users::before,.growth-bars .users{background:#1d4ed8}.growth-legend .tenants::before,.growth-bars .tenants{background:#c28e20}.growth-legend .articles::before,.growth-bars .articles{background:#f59e0b}
.growth-chart { display:grid; grid-template-columns:repeat(7,1fr); gap:9px; height:210px; padding-top:18px; border-bottom:1px solid #e8e0d2; }.growth-column { display:flex; flex-direction:column; justify-content:flex-end; align-items:center; min-width:0; }.growth-bars { display:flex; align-items:flex-end; justify-content:center; gap:3px; width:100%; height:165px; }.growth-bars i { display:block; width:18%; min-height:2px; border-radius:4px 4px 0 0; transition:height .25s; }.growth-column small { margin-top:8px; color:#94a3b8; font-size:10px; }
.action-list { display:grid; gap:9px; margin-top:17px; }.action-list a { display:grid; grid-template-columns:36px 1fr auto; align-items:center; gap:10px; padding:12px; border:1px solid #f0e9dd; border-radius:11px; color:inherit; text-decoration:none; }.action-list a:hover { border-color:#c7d2fe; background:#f8faff; }.action-list b { display:grid; place-items:center; width:34px; height:34px; border-radius:10px; color:#be123c; background:#fde9ec; }.action-list span { min-width:0; }.action-list strong,.action-list small { display:block; }.action-list small { margin-top:3px; color:#8490a4; font-size:11px; line-height:1.35; }.action-list em { color:#be123c; font-size:11px; font-style:normal; white-space:nowrap; }.action-list a.is-high b { color:#dc2626; background:#fef2f2; }
.tenant-panel { margin-top:16px; }.tenant-panel header a { color:#be123c; font-size:12px; font-weight:700; text-decoration:none; }.tenant-table-wrap { margin-top:16px; overflow-x:auto; }.tenant-panel table { width:100%; border-collapse:collapse; font-size:13px; }.tenant-panel th,.tenant-panel td { padding:12px 13px; border-bottom:1px solid #f0e9dd; text-align:left; white-space:nowrap; }.tenant-panel th { color:#8490a4; font-weight:500; background:#fafbfc; }.tenant-panel td strong,.tenant-panel td small { display:block; }.tenant-panel td small { margin-top:3px; color:#94a3b8; }.health-tag { display:inline-flex; align-items:center; gap:6px; padding:4px 8px; border-radius:999px; color:#047857; background:#f0fdf4; font-size:11px; }.health-tag i { width:6px; height:6px; border-radius:50%; background:currentColor; }.health-tag.is-at_risk { color:#b45309; background:#fffbeb; }.health-tag.is-suspended { color:#64748b; background:#f1f5f9; }.plan-tag { display:inline-block; padding:4px 9px; border-radius:7px; color:#4338ca; background:#fde9ec; font-size:11px; }.empty-cell { text-align:center!important; color:#94a3b8; }
@media(max-width:1200px){.admin-kpis{grid-template-columns:repeat(2,1fr)}.admin-charts{grid-template-columns:repeat(2,minmax(0,1fr))}.chart-panel--wide{grid-column:span 2}}@media(max-width:760px){.admin-dashboard{padding:16px}.dashboard-hero{padding:22px;flex-direction:column}.admin-kpis{grid-template-columns:1fr}.admin-charts{grid-template-columns:1fr}.chart-panel--wide{grid-column:span 1}.growth-bars i{width:22%}}

/* 运营后台视觉升级：将仪表盘从“营销海报”收敛为高密度指挥台 */
.admin-dashboard {
  padding: 30px 32px 44px;
  color: #17223b;
}

.dashboard-hero {
  padding: 30px 34px;
  border: 1px solid rgba(124, 103, 232, 0.2);
  border-radius: 24px;
  background: linear-gradient(135deg, #202b61 0%, #4d46cd 58%, #129c8c 100%);
  box-shadow: 0 22px 50px rgba(50, 56, 142, 0.2);
}

.dashboard-hero p {
  color: #e3e8ff;
}

.dashboard-hero button {
  border-radius: 11px;
  background: rgba(255, 255, 255, 0.14);
  transition: background 150ms ease, transform 150ms ease;
}

.dashboard-hero button:hover:not(:disabled) {
  background: rgba(255, 255, 255, 0.23);
  transform: translateY(-1px);
}

.dashboard-hero__actions { z-index: 1; display: flex; align-items: flex-end; flex-wrap: wrap; justify-content: flex-end; gap: 10px; }
.sync-status { display: inline-flex; align-items: center; gap: 7px; min-height: 38px; padding: 0 11px; border: 1px solid rgba(255,255,255,.18); border-radius: 11px; color: #d8fff5; background: rgba(15, 118, 110, .25); font-size: 11px; }
.sync-status i { width: 7px; height: 7px; border-radius: 50%; background: #61e4c1; box-shadow: 0 0 0 4px rgba(97,228,193,.14); }
.sync-status small { color: rgba(255,255,255,.68); }
.sync-status.is-syncing i { background: #f9d477; animation: admin-pulse 1.2s infinite; }
.sync-status.is-error { color: #ffe0e6; background: rgba(190, 18, 60, .28); }
.sync-status.is-error i { background: #ff9cad; }
.refresh-control { display: inline-flex; align-items: center; gap: 7px; min-height: 38px; padding: 0 8px 0 11px; border: 1px solid rgba(255,255,255,.22); border-radius: 11px; color: rgba(255,255,255,.8); background: rgba(255,255,255,.08); font-size: 11px; }
.refresh-control select { padding: 6px 20px 6px 5px; border: 0; border-radius: 7px; outline: 0; color: #24315a; background: rgba(255,255,255,.9); font: inherit; cursor: pointer; }
.admin-insight { display: flex; align-items: center; gap: 13px; margin: 16px 0 0; padding: 14px 17px; border: 1px solid #dceeea; border-radius: 15px; background: linear-gradient(100deg, #f2fbf8, #fbfffe); }
.admin-insight__icon { display: grid; flex: 0 0 30px; place-items: center; width: 30px; height: 30px; border-radius: 9px; color: #0e8f82; background: #d9f5ee; font-weight: 800; }
.admin-insight > div:nth-child(2) { min-width: 0; }
.admin-insight span { display: block; color: #0e8f82; font-size: 10px; font-weight: 800; letter-spacing: .12em; }
.admin-insight strong { display: block; margin-top: 3px; color: #203052; font-size: 14px; }
.admin-insight p { margin: 3px 0 0; color: #6f7f98; font-size: 12px; }
.admin-insight > a { margin-left: auto; color: #4f46c8; font-size: 12px; font-weight: 750; text-decoration: none; white-space: nowrap; }
.admin-insight.is-warning { border-color: #f4e4bf; background: linear-gradient(100deg, #fffbf1, #fffdf8); }
.admin-insight.is-warning .admin-insight__icon { color: #a66b0a; background: #fff0c8; }
.admin-insight.is-warning span { color: #a66b0a; }
@keyframes admin-pulse { 50% { opacity: .4; transform: scale(.75); } }

.admin-kpis {
  gap: 16px;
  margin: 20px 0;
}

.admin-kpis article {
  padding: 20px;
  border-color: #e4e9f2;
  border-radius: 18px;
  box-shadow: 0 5px 16px rgba(23, 34, 59, 0.045);
  transition: border-color 150ms ease, box-shadow 150ms ease, transform 150ms ease;
}

.admin-kpis article:hover {
  border-color: rgba(91, 85, 232, 0.24);
  box-shadow: 0 12px 26px rgba(23, 34, 59, 0.09);
  transform: translateY(-2px);
}

.admin-kpis strong {
  color: #1b2743;
}

.admin-kpis i.is-indigo { background: #5b55e8; }
.admin-kpis i.is-blue { background: #3b82f6; }
.admin-kpis i.is-green { background: #129c8c; }
.admin-kpis i.is-orange { background: #d49a3a; }
.admin-kpis i.is-violet { background: #7c67e8; }
.admin-kpis i.is-cyan { background: #0e8f82; }
.admin-kpis i.is-teal { background: #27b7a3; }
.admin-kpis i.is-sky { background: #4f9de8; }

.admin-panel,
.tenant-panel {
  border-color: #e4e9f2;
  border-radius: 18px;
  box-shadow: 0 5px 16px rgba(23, 34, 59, 0.045);
}

.admin-panel header span {
  color: #5b55e8;
}

.admin-panel header small,
.admin-panel header p {
  color: #7b879d;
}

.chart-empty {
  border-color: #e4e9f2;
  border-radius: 13px;
  background: #fbfcff;
}

.growth-chart {
  border-bottom-color: #e4e9f2;
}

.growth-legend .users::before,
.growth-bars .users { background: #5b55e8; }
.growth-legend .tenants::before,
.growth-bars .tenants { background: #129c8c; }
.growth-legend .articles::before,
.growth-bars .articles { background: #7c67e8; }

.action-list a {
  border-color: #edf1f7;
  border-radius: 12px;
}

.action-list a:hover {
  border-color: rgba(91, 85, 232, 0.24);
  background: #f7f8ff;
}

.action-list b {
  color: #5b55e8;
  background: #f0efff;
}

.action-list em,
.tenant-panel header a {
  color: #5b55e8;
}

.tenant-table-wrap {
  border: 1px solid #edf1f7;
  border-radius: 13px;
}

.tenant-panel th {
  color: #7b879d;
  background: #f7f8fc;
}

.tenant-panel th,
.tenant-panel td {
  border-bottom-color: #edf1f7;
}

.plan-tag {
  color: #4c46cd;
  background: #f0efff;
}

@media (max-width: 760px) {
  .admin-dashboard { padding: 18px 16px 32px; }
  .dashboard-hero { padding: 24px; }
  .dashboard-hero__actions { align-items: stretch; justify-content: stretch; }
  .sync-status, .refresh-control, .dashboard-hero button { flex: 1 1 100%; justify-content: center; }
  .admin-insight { align-items: flex-start; flex-wrap: wrap; }
  .admin-insight > a { width: 100%; margin-left: 43px; }
}
</style>
