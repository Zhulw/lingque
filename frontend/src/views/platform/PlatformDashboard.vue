<template>
  <main class="admin-dashboard">
    <header class="dashboard-hero">
      <div>
        <span>PLATFORM COMMAND CENTER</span>
        <h1>平台运营指挥中心</h1>
        <p>统一掌握租户增长、商业收入、AI 用量、内容审核与监测任务健康状态。</p>
      </div>
      <button type="button" :disabled="loading" @click="loadDashboard">{{ loading ? '刷新中…' : '刷新数据' }}</button>
    </header>

    <div v-if="errorMessage" class="dashboard-alert"><span>{{ errorMessage }}</span><button @click="loadDashboard">重试</button></div>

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
import { computed, onMounted, ref } from 'vue'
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

const chartTooltip = {
  backgroundColor: 'rgba(255,255,255,0.98)',
  borderColor: '#dfe4ee',
  borderWidth: 1,
  padding: [9, 11],
  textStyle: { color: '#374151', fontSize: 12 },
  axisPointer: { lineStyle: { color: '#c8cfdd', type: 'dashed' } }
}
const chartAxisLabel = { color: '#919bad', fontSize: 11 }
const chartSplitLine = { lineStyle: { color: '#edf0f5', type: 'dashed' as const } }
const pieColors = ['#4f46e5', '#16b8d4', '#f59e0b', '#10b981', '#8b5cf6', '#ef4444', '#0ea5e9']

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
  xAxis: { type: 'category' as const, data: aiUsageTrend.value.map(item => item.day), axisLine: { lineStyle: { color: '#e7ebf2' } }, axisTick: { show: false }, axisLabel: chartAxisLabel },
  yAxis: [
    { type: 'value' as const, axisLine: { show: false }, axisTick: { show: false }, axisLabel: chartAxisLabel, splitLine: chartSplitLine },
    { type: 'value' as const, axisLine: { show: false }, axisTick: { show: false }, axisLabel: { ...chartAxisLabel, formatter: '¥{value}' }, splitLine: { show: false } }
  ],
  series: [
    {
      name: '调用次数', type: 'bar' as const, data: aiUsageTrend.value.map(item => item.requests),
      barMaxWidth: 22, itemStyle: { color: '#4f46e5', borderRadius: [4, 4, 0, 0] }
    },
    {
      name: '预估成本', type: 'line' as const, yAxisIndex: 1, data: aiUsageTrend.value.map(item => Number(item.cost)),
      smooth: 0.32, showSymbol: true, symbol: 'circle', symbolSize: 6,
      lineStyle: { width: 2.5, color: '#f59e0b' }, itemStyle: { color: '#f59e0b', borderColor: '#fff', borderWidth: 2 }
    }
  ]
}))

const reviewOption = computed(() => ({
  tooltip: { trigger: 'axis' as const, ...chartTooltip },
  legend: { data: ['新增', '通过', '驳回'], top: 0, right: 0, icon: 'circle', itemWidth: 8, itemHeight: 8, textStyle: { color: '#8a94a6', fontSize: 11 } },
  grid: { top: 34, right: 8, bottom: 24, left: 8, containLabel: true },
  xAxis: { type: 'category' as const, data: reviewTrend.value.map(item => item.day), axisLine: { lineStyle: { color: '#e7ebf2' } }, axisTick: { show: false }, axisLabel: chartAxisLabel },
  yAxis: { type: 'value' as const, axisLine: { show: false }, axisTick: { show: false }, axisLabel: chartAxisLabel, splitLine: chartSplitLine },
  series: [
    { name: '新增', type: 'bar' as const, stack: 'total', data: reviewTrend.value.map(item => item.newArticles), barMaxWidth: 24, itemStyle: { color: '#4f46e5' } },
    { name: '通过', type: 'bar' as const, stack: 'total', data: reviewTrend.value.map(item => item.approved), barMaxWidth: 24, itemStyle: { color: '#10b981' } },
    { name: '驳回', type: 'bar' as const, stack: 'total', data: reviewTrend.value.map(item => item.rejected), barMaxWidth: 24, itemStyle: { color: '#ef4444' } }
  ]
}))

const visibilityOption = computed(() => ({
  tooltip: { trigger: 'axis' as const, ...chartTooltip },
  legend: { data: ['成功', '失败'], top: 0, right: 0, icon: 'circle', itemWidth: 8, itemHeight: 8, textStyle: { color: '#8a94a6', fontSize: 11 } },
  grid: { top: 34, right: 8, bottom: 24, left: 8, containLabel: true },
  xAxis: { type: 'category' as const, data: visibilityTrend.value.map(item => item.day), axisLine: { lineStyle: { color: '#e7ebf2' } }, axisTick: { show: false }, axisLabel: chartAxisLabel },
  yAxis: { type: 'value' as const, axisLine: { show: false }, axisTick: { show: false }, axisLabel: chartAxisLabel, splitLine: chartSplitLine },
  series: [
    { name: '成功', type: 'bar' as const, stack: 'v', data: visibilityTrend.value.map(item => item.success), barMaxWidth: 24, itemStyle: { color: '#10b981' } },
    { name: '失败', type: 'bar' as const, stack: 'v', data: visibilityTrend.value.map(item => item.failed), barMaxWidth: 24, itemStyle: { color: '#ef4444' } }
  ]
}))

async function loadDashboard() {
  loading.value = true; errorMessage.value = ''
  try { dashboard.value = await getPlatformDashboard() }
  catch (error) {
    const detail = error instanceof Error ? error.message : ''
    errorMessage.value = detail
      ? `平台运营数据加载失败：${detail}`
      : '平台运营数据加载失败，请检查服务状态后重试'
  }
  finally { loading.value = false }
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
</script>

<style scoped>
.admin-dashboard { padding: 28px; color: #172033; }
.dashboard-hero { position: relative; display: flex; justify-content: space-between; gap: 24px; padding: 28px 30px; overflow: hidden; border-radius: 22px; color: #fff; background: linear-gradient(125deg,#172554,#1e40af 58%,#0f766e); box-shadow: 0 16px 38px rgba(30,64,175,.18); }
.dashboard-hero::after { content:""; position:absolute; right:-40px; top:-90px; width:280px; height:280px; border:50px solid rgba(255,255,255,.08); border-radius:50%; }
.dashboard-hero span,.admin-panel header span { font-size:11px; font-weight:800; letter-spacing:.14em; opacity:.76; }
.dashboard-hero h1 { margin:7px 0; font-size:30px; }.dashboard-hero p { margin:0; color:#dbeafe; }
.dashboard-hero button { z-index:1; align-self:flex-start; padding:10px 16px; border:1px solid rgba(255,255,255,.3); border-radius:10px; color:#fff; background:rgba(255,255,255,.12); cursor:pointer; }
.dashboard-alert { display:flex; justify-content:space-between; margin-top:16px; padding:12px 16px; border:1px solid #fecaca; border-radius:10px; color:#b91c1c; background:#fef2f2; }.dashboard-alert button { border:0; color:inherit; background:none; cursor:pointer; }
.admin-kpis { display:grid; grid-template-columns:repeat(4,1fr); gap:14px; margin:18px 0; }
.admin-kpis article { position:relative; padding:19px; overflow:hidden; border:1px solid #e5eaf2; border-radius:16px; background:#fff; box-shadow:0 5px 16px rgba(15,23,42,.04); }.admin-kpis small { color:#718096; }.admin-kpis strong { display:block; margin:8px 0 3px; font-size:29px; }.admin-kpis p { margin:0; color:#8490a4; font-size:12px; }.admin-kpis i { position:absolute; right:0; top:0; width:5px; height:100%; }.is-indigo{background:#6366f1}.is-blue{background:#3b82f6}.is-green{background:#10b981}.is-orange{background:#f59e0b}.is-violet{background:#8b5cf6}.is-cyan{background:#06b6d4}.is-teal{background:#14b8a6}.is-sky{background:#0ea5e9}
.admin-charts { display:grid; grid-template-columns:repeat(3,minmax(0,1fr)); gap:16px; }
.admin-panel { padding:21px; border:1px solid #e5eaf2; border-radius:17px; background:#fff; box-shadow:0 5px 16px rgba(15,23,42,.035); }.admin-panel header { display:flex; align-items:flex-start; justify-content:space-between; gap:16px; }.admin-panel header span { color:#4f46e5; }.admin-panel h2 { margin:5px 0 0; font-size:18px; }.admin-panel header p,.admin-panel header small { margin:5px 0 0; color:#8490a4; font-size:12px; }
.chart-panel { min-height: 300px; }.chart-panel--wide { grid-column: span 2; }
.chart-box { height: 240px; margin-top: 14px; }.chart-box > div { width: 100%; height: 100%; }
.chart-empty { display:grid; place-items:center; height:240px; margin-top:14px; color:#94a3b8; font-size:12px; border:1px dashed #e2e8f0; border-radius:12px; }
.growth-legend { display:flex; justify-content:flex-end; gap:14px; margin-top:8px; color:#64748b; font-size:11px; }.growth-legend span::before { content:""; display:inline-block; width:7px; height:7px; margin-right:5px; border-radius:2px; }.growth-legend .users::before,.growth-bars .users{background:#4f46e5}.growth-legend .tenants::before,.growth-bars .tenants{background:#06b6d4}.growth-legend .articles::before,.growth-bars .articles{background:#f59e0b}
.growth-chart { display:grid; grid-template-columns:repeat(7,1fr); gap:9px; height:210px; padding-top:18px; border-bottom:1px solid #e7ebf2; }.growth-column { display:flex; flex-direction:column; justify-content:flex-end; align-items:center; min-width:0; }.growth-bars { display:flex; align-items:flex-end; justify-content:center; gap:3px; width:100%; height:165px; }.growth-bars i { display:block; width:18%; min-height:2px; border-radius:4px 4px 0 0; transition:height .25s; }.growth-column small { margin-top:8px; color:#94a3b8; font-size:10px; }
.action-list { display:grid; gap:9px; margin-top:17px; }.action-list a { display:grid; grid-template-columns:36px 1fr auto; align-items:center; gap:10px; padding:12px; border:1px solid #edf0f5; border-radius:11px; color:inherit; text-decoration:none; }.action-list a:hover { border-color:#c7d2fe; background:#f8faff; }.action-list b { display:grid; place-items:center; width:34px; height:34px; border-radius:10px; color:#4f46e5; background:#eef2ff; }.action-list span { min-width:0; }.action-list strong,.action-list small { display:block; }.action-list small { margin-top:3px; color:#8490a4; font-size:11px; line-height:1.35; }.action-list em { color:#4f46e5; font-size:11px; font-style:normal; white-space:nowrap; }.action-list a.is-high b { color:#dc2626; background:#fef2f2; }
.tenant-panel { margin-top:16px; }.tenant-panel header a { color:#4f46e5; font-size:12px; font-weight:700; text-decoration:none; }.tenant-table-wrap { margin-top:16px; overflow-x:auto; }.tenant-panel table { width:100%; border-collapse:collapse; font-size:13px; }.tenant-panel th,.tenant-panel td { padding:12px 13px; border-bottom:1px solid #edf0f5; text-align:left; white-space:nowrap; }.tenant-panel th { color:#8490a4; font-weight:500; background:#fafbfc; }.tenant-panel td strong,.tenant-panel td small { display:block; }.tenant-panel td small { margin-top:3px; color:#94a3b8; }.health-tag { display:inline-flex; align-items:center; gap:6px; padding:4px 8px; border-radius:999px; color:#047857; background:#ecfdf5; font-size:11px; }.health-tag i { width:6px; height:6px; border-radius:50%; background:currentColor; }.health-tag.is-at_risk { color:#b45309; background:#fffbeb; }.health-tag.is-suspended { color:#64748b; background:#f1f5f9; }.plan-tag { display:inline-block; padding:4px 9px; border-radius:7px; color:#4338ca; background:#eef2ff; font-size:11px; }.empty-cell { text-align:center!important; color:#94a3b8; }
@media(max-width:1200px){.admin-kpis{grid-template-columns:repeat(2,1fr)}.admin-charts{grid-template-columns:repeat(2,minmax(0,1fr))}.chart-panel--wide{grid-column:span 2}}@media(max-width:760px){.admin-dashboard{padding:16px}.dashboard-hero{padding:22px;flex-direction:column}.admin-kpis{grid-template-columns:1fr}.admin-charts{grid-template-columns:1fr}.chart-panel--wide{grid-column:span 1}.growth-bars i{width:22%}}
</style>
