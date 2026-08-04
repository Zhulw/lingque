<template>
  <main class="referral-analytics">
    <!-- ===== 页头 ===== -->
    <header class="page-header">
      <div class="header-text">
        <h1>AI 引用引流分析</h1>
        <p class="subtitle">
          统计 AI 回答引用带来的落地页访问、会话与转化，区分来源平台，直接衡量 GEO 内容在 AI 生态中的引流效果。
        </p>
      </div>
      <div class="header-actions">
        <div class="range-switch" aria-label="统计时间范围">
          <button
            v-for="range in timeRanges"
            :key="range"
            :class="{ 'is-active': days === range }"
            type="button"
            @click="loadOverview(range)"
          >
            {{ range }}天
          </button>
        </div>
      </div>
    </header>

    <!-- ===== 统计面板 ===== -->
    <section class="stats-row">
      <div class="stat-card">
        <div class="stat-icon-wrap" style="background:#eef2ff;color:#4f46e5">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="18" height="18" rx="2"/><path d="M12 8v8"/><path d="m8 12 4 4 4-4"/></svg>
        </div>
        <div class="stat-body">
          <span class="stat-label">AI 引用会话</span>
          <span class="stat-value">{{ totals.aiSessions }}</span>
          <span class="stat-hint">总会话 {{ totals.sessions }}</span>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon-wrap" style="background:#d1fae5;color:#059669">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><path d="M2 12h20"/><path d="M12 2a15 15 0 0 1 0 20 15 15 0 0 1 0-20Z"/></svg>
        </div>
        <div class="stat-body">
          <span class="stat-label">页面浏览</span>
          <span class="stat-value green">{{ totals.pageviews }}</span>
          <span class="stat-hint">来自 AI 引用落地</span>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon-wrap" style="background:#fee2e2;color:#dc2626">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
        </div>
        <div class="stat-body">
          <span class="stat-label">转化</span>
          <span class="stat-value red">{{ totals.conversions }}</span>
          <span class="stat-hint">CTA 与咨询意向</span>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon-wrap" style="background:#e0e7ff;color:#4338ca">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><path d="M8 12l3 3 5-6"/></svg>
        </div>
        <div class="stat-body">
          <span class="stat-label">会话转化率</span>
          <span class="stat-value indigo">{{ formatRate(totals.conversionRate) }}%</span>
          <span class="stat-hint">按会话口径</span>
        </div>
      </div>
    </section>

    <!-- ===== 趋势图 ===== -->
    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>引流趋势</h3>
          <p>AI 引用带来的页面浏览、会话与转化的日变化。</p>
        </div>
      </div>
      <div v-if="trend.some((t) => t.pageviews > 0 || t.conversions > 0)" class="chart-wrap">
        <VChart :option="chartOption" autoresize />
      </div>
      <div v-else class="panel-empty">
        暂无 AI 引用引流数据。在「内容创作」中发布文章后，将公开文章页埋点（已在落地页自动接入）即可开始采集，或在问答平台引用文章链接。
      </div>
    </section>

    <div class="grid-2col">
      <!-- ===== 平台来源 ===== -->
      <section class="panel">
        <div class="panel-head">
          <div>
            <h3>来源平台明细</h3>
            <p>按 AI 平台识别的会话来源分布与转化表现。</p>
          </div>
        </div>
        <div v-if="platforms.length === 0" class="panel-empty">暂无来源数据，AI 引用落地页访问后即可在此查看。</div>
        <table v-else class="data-table">
          <thead>
            <tr><th>平台</th><th>会话</th><th>浏览</th><th>转化</th><th>转化率</th><th>占比</th></tr>
          </thead>
          <tbody>
            <tr v-for="item in platforms" :key="item.code">
              <td>
                <div class="platform-name">
                  <span :class="['dot', { ai: item.ai }]"></span>
                  <b>{{ item.name }}</b>
                  <span v-if="item.ai" class="tag tag-blue">AI</span>
                </div>
              </td>
              <td>{{ item.sessions }}</td>
              <td>{{ item.pageviews }}</td>
              <td>{{ item.conversions }}</td>
              <td>{{ formatRate(item.conversionRate) }}%</td>
              <td>
                <div class="share-cell"><span :style="{ width: `${Math.min(item.share, 100)}%` }"></span></div>
                {{ formatRate(item.share) }}%
              </td>
            </tr>
          </tbody>
        </table>
      </section>

      <!-- ===== 引流落地页 TOP ===== -->
      <section class="panel">
        <div class="panel-head">
          <div>
            <h3>引流落地页 TOP</h3>
            <p>被 AI 引用后带来会话最多的文章页面。</p>
          </div>
        </div>
        <div v-if="topArticles.length === 0" class="panel-empty">暂无落地页数据，文章被 AI 引用访问后即可在此查看。</div>
        <table v-else class="data-table">
          <thead>
            <tr><th>文章</th><th>会话</th><th>浏览</th><th>转化</th></tr>
          </thead>
          <tbody>
            <tr v-for="article in topArticles" :key="article.articleId">
              <td>
                <div class="article-cell">
                  <b :title="article.title">{{ article.title }}</b>
                  <span class="article-id">#{{ article.articleId }}</span>
                </div>
              </td>
              <td>{{ article.sessions }}</td>
              <td>{{ article.pageviews }}</td>
              <td><span :class="['tag', article.conversions > 0 ? 'tag-green' : 'tag-muted']">{{ article.conversions }}</span></td>
            </tr>
          </tbody>
        </table>
      </section>
    </div>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { LineChart, BarChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent } from 'echarts/components'
import { getReferralOverview, type ReferralOverview } from '@/api/referral'
import { notifyError } from '@/utils/feedback'

use([CanvasRenderer, LineChart, BarChart, GridComponent, TooltipComponent, LegendComponent])

const timeRanges = [7, 30, 90] as const
const days = ref<number>(30)
const overview = ref<ReferralOverview | null>(null)

const totals = computed(() => overview.value?.totals ?? {
  sessions: 0,
  aiSessions: 0,
  pageviews: 0,
  conversions: 0,
  conversionRate: 0
})
const platforms = computed(() => overview.value?.platforms ?? [])
const trend = computed(() => overview.value?.trend ?? [])
const topArticles = computed(() => overview.value?.topArticles ?? [])

function formatRate(value?: number) {
  return Number(value || 0).toFixed(2)
}

const chartOption = computed(() => ({
  animationDuration: 520,
  grid: { top: 28, right: 18, bottom: 26, left: 9, containLabel: true },
  tooltip: {
    trigger: 'axis',
    backgroundColor: 'rgba(255,255,255,0.98)',
    borderColor: '#dfe4ee',
    textStyle: { color: '#374151' }
  },
  legend: { top: 0, data: ['页面浏览', '转化', '会话'] },
  xAxis: {
    type: 'category',
    data: trend.value.map((item) => item.date.slice(5)),
    axisLine: { lineStyle: { color: '#e4e9f2' } },
    axisTick: { show: false },
    axisLabel: { color: '#8490a4' }
  },
  yAxis: {
    type: 'value',
    minInterval: 1,
    splitLine: { lineStyle: { color: '#edf0f5' } },
    axisLabel: { color: '#8490a4' }
  },
  series: [
    {
      name: '页面浏览',
      type: 'bar',
      data: trend.value.map((item) => item.pageviews),
      itemStyle: { color: '#4f7cff', borderRadius: [4, 4, 0, 0] },
      barMaxWidth: 22
    },
    {
      name: '转化',
      type: 'line',
      data: trend.value.map((item) => item.conversions),
      smooth: true,
      symbolSize: 6,
      itemStyle: { color: '#059669' },
      lineStyle: { width: 2 }
    },
    {
      name: '会话',
      type: 'line',
      data: trend.value.map((item) => item.sessions),
      smooth: true,
      symbolSize: 6,
      itemStyle: { color: '#f59e0b' },
      lineStyle: { width: 2, type: 'dashed' }
    }
  ]
}))

async function loadOverview(range?: number) {
  if (range) days.value = range
  try {
    overview.value = await getReferralOverview(days.value)
  } catch (error) {
    notifyError(error, '加载 AI 引用引流数据失败')
  }
}

onMounted(() => loadOverview())
</script>

<style scoped>
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  margin-bottom: 20px;
}
.header-text h1 { margin: 0 0 4px; font-size: 22px; }
.subtitle { margin: 0; color: var(--muted, #64748b); font-size: 13px; }
.header-actions { display: flex; align-items: center; gap: 12px; }
.range-switch { display: flex; gap: 4px; padding: 4px; background: #f1f5f9; border-radius: 10px; }
.range-switch button {
  border: none; background: transparent; color: #64748b;
  padding: 6px 12px; border-radius: 8px; cursor: pointer; font: inherit; font-size: 13px;
}
.range-switch button.is-active { background: #fff; color: #1e293b; font-weight: 600; box-shadow: 0 1px 3px rgba(0,0,0,0.08); }

.stats-row { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 14px; margin-bottom: 18px; }
.stat-card {
  display: flex; align-items: center; gap: 12px;
  background: #fff; border: 1px solid #e8edf5; border-radius: 14px; padding: 16px;
}
.stat-icon-wrap { width: 44px; height: 44px; border-radius: 12px; display: grid; place-items: center; flex-shrink: 0; }
.stat-body { display: flex; flex-direction: column; gap: 2px; }
.stat-label { color: #94a3b8; font-size: 12px; }
.stat-value { font-size: 22px; font-weight: 700; color: #1e293b; }
.stat-value.green { color: #059669; }
.stat-value.red { color: #dc2626; }
.stat-value.indigo { color: #4338ca; }
.stat-hint { color: #94a3b8; font-size: 11px; }

.panel { background: #fff; border: 1px solid #e8edf5; border-radius: 14px; padding: 18px; margin-bottom: 18px; }
.panel-head { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 14px; }
.panel-head h3 { margin: 0 0 3px; font-size: 16px; }
.panel-head p { margin: 0; color: #94a3b8; font-size: 12px; }
.chart-wrap { height: 260px; }
.panel-empty { padding: 28px; text-align: center; color: #94a3b8; background: #fafbfc; border-radius: 10px; font-size: 13px; }

.grid-2col { display: grid; grid-template-columns: 1fr 1fr; gap: 18px; }

.data-table { width: 100%; border-collapse: collapse; font-size: 13px; }
.data-table th, .data-table td { padding: 11px 12px; border-bottom: 1px solid #edf0f5; text-align: left; }
.data-table th { color: #8490a4; font-weight: 500; background: #fafbfc; }

.platform-name { display: flex; align-items: center; gap: 8px; }
.platform-name b { color: #1e293b; }
.dot { width: 8px; height: 8px; border-radius: 50%; background: #94a3b8; }
.dot.ai { background: #4f7cff; box-shadow: 0 0 0 3px #eef2ff; }
.tag { display: inline-block; padding: 3px 8px; border-radius: 999px; font-size: 11px; }
.tag-blue { color: #2563eb; background: #eff6ff; }
.tag-green { color: #047857; background: #ecfdf5; }
.tag-muted { color: #64748b; background: #f1f5f9; }
.share-cell { display: inline-block; width: 60px; height: 5px; margin-right: 8px; border-radius: 5px; background: #e8edf5; vertical-align: middle; overflow: hidden; }
.share-cell span { display: block; height: 100%; background: #4f7cff; }

.article-cell b { display: block; max-width: 260px; color: #1e293b; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.article-id { color: #94a3b8; font-size: 11px; }

@media (max-width: 1100px) {
  .stats-row { grid-template-columns: repeat(2, 1fr); }
  .grid-2col { grid-template-columns: 1fr; }
}
@media (max-width: 640px) {
  .page-header { flex-direction: column; }
  .stats-row { grid-template-columns: 1fr; }
}
</style>
