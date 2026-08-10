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

    <section class="integration-panel">
      <div class="integration-head">
        <div>
          <span class="integration-kicker">AUTO ATTRIBUTION</span>
          <h2>三步自动接入企业官网</h2>
          <p>填写域名、安装一行代码，灵雀会自动识别 AI 来源、页面访问、表单与咨询转化。</p>
        </div>
        <span :class="['integration-health', { active: sites.some((item) => item.installed) }]">
          <i></i>{{ sites.some((item) => item.installed) ? '归因链路运行中' : '等待接入官网' }}
        </span>
      </div>

      <div class="integration-steps">
        <div><b>01</b><span><strong>添加官网</strong><small>企业之间完全隔离</small></span></div>
        <i>→</i>
        <div><b>02</b><span><strong>安装一行代码</strong><small>无需修改服务器 CORS</small></span></div>
        <i>→</i>
        <div><b>03</b><span><strong>自动检测</strong><small>首次访问即自动激活</small></span></div>
      </div>

      <form class="site-create" @submit.prevent="handleCreateSite">
        <el-input v-model="siteDomain" size="large" placeholder="输入企业官网，例如 https://www.example.com" />
        <el-button type="primary" size="large" native-type="submit" :loading="creatingSite">生成接入代码</el-button>
      </form>

      <div v-if="siteLoading" class="integration-loading">正在读取站点接入状态...</div>
      <div v-else-if="sites.length" class="site-list">
        <article v-for="site in sites" :key="site.id" class="site-card">
          <div class="site-card__top">
            <span class="site-logo">{{ site.domain.slice(0, 1).toUpperCase() }}</span>
            <span><strong>{{ site.domain }}</strong><small>站点 ID · {{ site.siteKey.slice(0, 10) }}</small></span>
            <span :class="['site-status', { active: site.installed }]">
              <i></i>{{ site.installed ? '已自动接入' : '等待首次访问' }}
            </span>
          </div>
          <div class="snippet-row">
            <code>{{ trackerSnippet(site) }}</code>
            <el-button type="primary" plain @click="copySnippet(site)">复制代码</el-button>
          </div>
          <div class="site-card__foot">
            <span v-if="site.lastEventAt">最近事件：{{ formatSiteTime(site.lastEventAt) }} · {{ site.lastEventType === 'conversion' ? '转化' : '页面访问' }}</span>
            <span v-else>将代码放在网站公共模板的 &lt;head&gt; 中，访问官网后会自动变为“已接入”。</span>
            <button type="button" @click="handleDeleteSite(site)">移除</button>
          </div>
        </article>
      </div>
    </section>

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
      <div class="stat-card">
        <div class="stat-icon-wrap" style="background:#fff7ed;color:#c2410c">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M6 2h9a4 4 0 0 1 0 8H6z"/><path d="M6 10h10a4 4 0 0 1 0 8H6z"/><path d="M10 2v20"/></svg>
        </div>
        <div class="stat-body">
          <span class="stat-label">转化金额</span>
          <span class="stat-value money">{{ formatMoney(totals.conversionValue) }}</span>
          <span class="stat-hint">CNY 已归因收入</span>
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
            <tr v-for="article in topArticles" :key="`${article.articleId || 'site'}-${article.title}`">
              <td>
                <div class="article-cell">
                  <b :title="article.title">{{ article.title }}</b>
                  <span class="article-id">{{ article.articleId ? `#${article.articleId}` : '企业官网' }}</span>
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

    <!-- ===== 转化归因漏斗 ===== -->
    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>转化归因漏斗</h3>
          <p>AI 会话 → 页面浏览 → 转化 的链路转化率，衡量内容承接与转化承接效果。</p>
        </div>
      </div>
      <div v-if="funnel" class="funnel-wrap">
        <div class="funnel-stage" :style="{ width: funnelWidth(funnel.aiSessions) + '%' }">
          <div class="funnel-row">
            <span class="funnel-label">AI 会话</span>
            <b>{{ funnel.aiSessions }}</b>
          </div>
          <div class="funnel-bar"></div>
          <span class="funnel-rate">起点</span>
        </div>
        <div class="funnel-stage" :style="{ width: funnelWidth(funnel.aiPageviews) + '%' }">
          <div class="funnel-row">
            <span class="funnel-label">页面浏览</span>
            <b>{{ funnel.aiPageviews }}</b>
          </div>
          <div class="funnel-bar"></div>
          <span class="funnel-rate">浏览率 {{ funnelStepRate(funnel.aiSessions, funnel.aiPageviews) }}%</span>
        </div>
        <div class="funnel-stage" :style="{ width: funnelWidth(funnel.aiConversions) + '%' }">
          <div class="funnel-row">
            <span class="funnel-label">转化</span>
            <b>{{ funnel.aiConversions }}</b>
          </div>
          <div class="funnel-bar funnel-bar--conversion"></div>
          <span class="funnel-rate">会话转化率 {{ formatRate(funnel.aiConversionRate) }}%</span>
        </div>
      </div>
      <div v-else class="panel-empty">暂无归因数据，产生 AI 引用流量后即可在此查看。</div>
      <div v-if="funnel" class="funnel-compare">
        <span>全来源对比：{{ funnel.allSessions }} 会话 / {{ funnel.allPageviews }} 浏览 / {{ funnel.allConversions }} 转化 · 转化率 {{ formatRate(funnel.allConversionRate) }}%</span>
      </div>
    </section>

    <div class="grid-2col">
      <!-- ===== 关键词归因 ===== -->
      <section class="panel">
        <div class="panel-head">
          <div>
            <h3>关键词转化归因</h3>
            <p>用户在 AI 引擎中的提问（≈文章关键词）带来落地页访问后的转化表现，帮您定位高价值问题。</p>
          </div>
        </div>
        <div v-if="keywords.length === 0" class="panel-empty">
          暂无关键词归因数据。为文章配置关键词后，AI 引用流量即可归因到具体问题。
        </div>
        <table v-else class="data-table">
          <thead>
            <tr><th>关键词</th><th>AI 会话</th><th>总会话</th><th>浏览</th><th>转化</th><th>转化率</th></tr>
          </thead>
          <tbody>
            <tr v-for="item in keywords" :key="item.keyword">
              <td>
                <div class="keyword-cell">
                  <b :title="item.keyword">{{ item.keyword }}</b>
                </div>
              </td>
              <td>{{ item.aiSessions }}</td>
              <td>{{ item.sessions }}</td>
              <td>{{ item.pageviews }}</td>
              <td><span :class="['tag', item.conversions > 0 ? 'tag-green' : 'tag-muted']">{{ item.conversions }}</span></td>
              <td><b class="rate-num">{{ formatRate(item.conversionRate) }}%</b></td>
            </tr>
          </tbody>
        </table>
      </section>

      <!-- ===== 转化明细 ===== -->
      <section class="panel">
        <div class="panel-head">
          <div>
            <h3>转化明细</h3>
            <p>最近发生的转化事件，可追溯来源平台与落地入口。</p>
          </div>
        </div>
        <div v-if="conversions.length === 0" class="panel-empty">暂无转化事件，落地页产生 CTA/咨询意向转化后即可在此查看。</div>
        <table v-else class="data-table">
          <thead>
            <tr><th>时间</th><th>平台</th><th>事件</th><th>价值</th><th>文章</th><th>入口</th></tr>
          </thead>
          <tbody>
            <tr v-for="evt in conversions" :key="evt.id">
              <td class="nowrap muted">{{ evt.occurredAt }}</td>
              <td>
                <div class="platform-name">
                  <span :class="['dot', { ai: evt.ai }]"></span>
                  <b>{{ evt.platformName }}</b>
                </div>
              </td>
              <td>{{ evt.eventName }}</td>
              <td class="nowrap">
                <b v-if="Number(evt.eventValue) > 0" class="money-value">{{ evt.currency }} {{ formatAmount(evt.eventValue) }}</b>
                <span v-else class="muted">—</span>
              </td>
              <td>
                <div class="article-cell">
                  <b :title="evt.articleTitle">{{ evt.articleTitle }}</b>
                  <span v-if="evt.articleId" class="article-id">#{{ evt.articleId }}</span>
                </div>
              </td>
              <td class="path-cell" :title="evt.entryPath">{{ evt.entryPath || '—' }}</td>
            </tr>
          </tbody>
        </table>
      </section>
    </div>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { LineChart, BarChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent } from 'echarts/components'
import {
  createAttributionSite,
  deleteAttributionSite,
  getReferralAttribution,
  getReferralOverview,
  listAttributionSites,
  type AttributionSite,
  type AttributionFunnel,
  type AttributionKeywordItem,
  type ConversionEventItem,
  type ReferralOverview
} from '@/api/referral'
import { notifyError } from '@/utils/feedback'
import { ElMessage, ElMessageBox } from 'element-plus'

use([CanvasRenderer, LineChart, BarChart, GridComponent, TooltipComponent, LegendComponent])

const timeRanges = [7, 30, 90] as const
const days = ref<number>(30)
const overview = ref<ReferralOverview | null>(null)
const attribution = ref<{
  funnel: AttributionFunnel | null
  keywords: AttributionKeywordItem[]
  conversions: ConversionEventItem[]
}>({ funnel: null, keywords: [], conversions: [] })
const sites = ref<AttributionSite[]>([])
const siteDomain = ref('')
const siteLoading = ref(false)
const creatingSite = ref(false)
let siteCheckTimer: ReturnType<typeof setInterval> | null = null

const totals = computed(() => overview.value?.totals ?? {
  sessions: 0,
  aiSessions: 0,
  pageviews: 0,
  conversions: 0,
  conversionRate: 0,
  conversionValue: 0
})
const platforms = computed(() => overview.value?.platforms ?? [])
const trend = computed(() => overview.value?.trend ?? [])
const topArticles = computed(() => overview.value?.topArticles ?? [])

function formatRate(value?: number) {
  return Number(value || 0).toFixed(2)
}

function formatAmount(value?: number) {
  return Number(value || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function formatMoney(value?: number) {
  return `¥${formatAmount(value)}`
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
  try {
    const data = await getReferralAttribution(days.value)
    attribution.value = {
      funnel: data.funnel,
      keywords: data.keywords,
      conversions: data.conversions
    }
  } catch (error) {
    notifyError(error, '加载归因报表数据失败')
  }
}

async function loadSites() {
  siteLoading.value = true
  try {
    sites.value = await listAttributionSites()
  } catch (error) {
    notifyError(error, '读取官网接入状态失败')
  } finally {
    siteLoading.value = false
  }
}

async function handleCreateSite() {
  if (!siteDomain.value.trim()) return ElMessage.warning('请先输入企业官网域名')
  creatingSite.value = true
  try {
    const site = await createAttributionSite(siteDomain.value.trim())
    if (!sites.value.some((item) => item.id === site.id)) sites.value.unshift(site)
    siteDomain.value = ''
    ElMessage.success('接入代码已生成，请安装到官网公共模板')
  } catch (error) {
    notifyError(error, '生成接入代码失败')
  } finally {
    creatingSite.value = false
  }
}

function trackerSnippet(site: AttributionSite) {
  return `<script async src="${window.location.origin}/api/v1/public/analytics/referral/tracker.js" data-site-key="${site.siteKey}"><\/script>`
}

async function copySnippet(site: AttributionSite) {
  try {
    await navigator.clipboard.writeText(trackerSnippet(site))
    ElMessage.success('接入代码已复制')
  } catch {
    ElMessage.error('复制失败，请手动选择代码复制')
  }
}

async function handleDeleteSite(site: AttributionSite) {
  try {
    await ElMessageBox.confirm(`确认移除 ${site.domain} 的归因接入吗？`, '移除官网', { type: 'warning' })
    await deleteAttributionSite(site.id)
    sites.value = sites.value.filter((item) => item.id !== site.id)
    ElMessage.success('官网接入已移除')
  } catch (error: any) {
    if (error !== 'cancel' && error !== 'close') notifyError(error, '移除官网失败')
  }
}

function formatSiteTime(value: string) {
  return value ? value.replace('T', ' ').slice(0, 16) : ''
}

onMounted(() => {
  loadOverview()
  loadSites()
  siteCheckTimer = setInterval(() => {
    if (sites.value.some((item) => !item.installed)) loadSites()
  }, 10000)
})

onUnmounted(() => {
  if (siteCheckTimer) clearInterval(siteCheckTimer)
})

const funnel = computed(() => attribution.value.funnel)
const keywords = computed(() => attribution.value.keywords)
const conversions = computed(() => attribution.value.conversions)

function funnelStepRate(prev: number, curr: number) {
  if (!prev) return 0
  return Number((curr / prev) * 100).toFixed(1)
}

function funnelWidth(value: number) {
  if (!funnel.value || !funnel.value.aiSessions) return 100
  return Math.max(18, Math.round((value / funnel.value.aiSessions) * 100))
}
</script>

<style scoped>
.integration-panel {
  position: relative; margin-bottom: 18px; padding: 24px; overflow: hidden;
  border: 1px solid rgba(62, 187, 158, .22); border-radius: 20px;
  background: radial-gradient(circle at 92% 5%, rgba(74, 226, 190, .16), transparent 30%), linear-gradient(135deg, #071f29, #0a4141 64%, #0a5f54);
  box-shadow: 0 26px 55px -35px rgba(3, 59, 61, .85); color: #fff;
}
.integration-head { display: flex; justify-content: space-between; gap: 24px; align-items: flex-start; }
.integration-kicker { color: #73e7cb; font-size: 9px; font-weight: 850; letter-spacing: .15em; }
.integration-head h2 { margin: 7px 0 5px; font-size: 23px; letter-spacing: -.035em; }
.integration-head p { margin: 0; color: rgba(232, 255, 249, .62); font-size: 12px; }
.integration-health { display: inline-flex; align-items: center; gap: 7px; padding: 7px 10px; border: 1px solid rgba(255,255,255,.12); border-radius: 999px; color: rgba(255,255,255,.62); background: rgba(255,255,255,.05); font-size: 10px; white-space: nowrap; }
.integration-health i,.site-status i { width: 6px; height: 6px; border-radius: 50%; background: #9ca9aa; }
.integration-health.active { color: #9af3dc; }.integration-health.active i,.site-status.active i { background: #58e0bd; box-shadow: 0 0 9px #58e0bd; }
.integration-steps { display: flex; align-items: center; gap: 14px; margin: 20px 0; padding: 15px; border: 1px solid rgba(255,255,255,.09); border-radius: 15px; background: rgba(255,255,255,.045); }
.integration-steps > div { min-width: 0; flex: 1; display: flex; align-items: center; gap: 9px; }
.integration-steps > div b { width: 30px; height: 30px; flex: 0 0 30px; display: grid; place-items: center; border-radius: 9px; color: #81e9d0; background: rgba(86,220,188,.11); font-size: 9px; }
.integration-steps span,.integration-steps strong,.integration-steps small { display: block; }.integration-steps strong { font-size: 11px; }.integration-steps small { margin-top: 2px; color: rgba(225,247,242,.44); font-size: 8px; }.integration-steps > i { color: rgba(255,255,255,.2); font-style: normal; }
.site-create { display: grid; grid-template-columns: minmax(0,1fr) auto; gap: 10px; }.site-create :deep(.el-input__wrapper) { background: rgba(255,255,255,.96); }.site-create :deep(.el-button) { min-width: 138px; }
.integration-loading { padding: 20px; color: rgba(255,255,255,.55); text-align: center; font-size: 11px; }
.site-list { display: grid; gap: 10px; margin-top: 14px; }.site-card { padding: 14px; border: 1px solid rgba(255,255,255,.1); border-radius: 15px; background: rgba(255,255,255,.07); backdrop-filter: blur(10px); }
.site-card__top { display: flex; align-items: center; gap: 10px; }.site-logo { width: 34px; height: 34px; display: grid; place-items: center; border-radius: 10px; color: #073f3a; background: #8cebd5; font-weight: 850; }.site-card__top > span:nth-child(2) { min-width: 0; flex: 1; }.site-card__top strong,.site-card__top small { display: block; }.site-card__top strong { overflow: hidden; font-size: 12px; text-overflow: ellipsis; }.site-card__top small { margin-top: 3px; color: rgba(255,255,255,.4); font-size: 8px; }
.site-status { display: inline-flex; align-items: center; gap: 6px; color: rgba(255,255,255,.5); font-size: 9px; }.site-status.active { color: #8eead3; }
.snippet-row { display: grid; grid-template-columns: minmax(0,1fr) auto; gap: 8px; margin-top: 11px; }.snippet-row code { padding: 10px 11px; overflow: auto; border: 1px solid rgba(255,255,255,.08); border-radius: 10px; color: #a9ded2; background: rgba(1,17,22,.38); font-size: 9px; white-space: nowrap; }
.site-card__foot { display: flex; justify-content: space-between; gap: 12px; margin-top: 9px; color: rgba(255,255,255,.44); font-size: 9px; }.site-card__foot button { border: 0; color: rgba(255,176,168,.72); background: none; cursor: pointer; }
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

.stats-row { display: grid; grid-template-columns: repeat(auto-fit, minmax(190px, 1fr)); gap: 14px; margin-bottom: 18px; }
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
.stat-value.money { color: #c2410c; font-size: 20px; }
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

/* ===== 转化归因 ===== */
.funnel-wrap { display: flex; flex-direction: column; gap: 14px; padding: 8px 0; }
.funnel-stage { display: flex; flex-direction: column; gap: 6px; transition: width 0.4s ease; }
.funnel-row { display: flex; justify-content: space-between; align-items: baseline; }
.funnel-label { color: #64748b; font-size: 13px; }
.funnel-row b { font-size: 18px; color: #1e293b; }
.funnel-bar { height: 10px; border-radius: 6px; background: linear-gradient(90deg, #4f7cff, #8b5cf6); }
.funnel-bar--conversion { background: linear-gradient(90deg, #059669, #10b981); }
.funnel-rate { color: #94a3b8; font-size: 12px; }
.funnel-compare { margin-top: 16px; padding: 10px 14px; background: #f8fafc; border-radius: 10px; color: #64748b; font-size: 12px; }
.keyword-cell b { display: block; max-width: 220px; color: #1e293b; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.rate-num { color: #059669; font-size: 13px; }
.nowrap { white-space: nowrap; }
.muted { color: #94a3b8; }
.path-cell { max-width: 180px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; color: #64748b; font-size: 12px; }
.money-value { color: #c2410c; font-size: 12px; }

@media (max-width: 1100px) {
  .stats-row { grid-template-columns: repeat(2, 1fr); }
  .grid-2col { grid-template-columns: 1fr; }
}
@media (max-width: 640px) {
  .page-header { flex-direction: column; }
  .stats-row { grid-template-columns: 1fr; }
  .integration-head { flex-direction: column; }.integration-steps { align-items: stretch; flex-direction: column; }.integration-steps > i { display: none; }.site-create,.snippet-row { grid-template-columns: 1fr; }.site-card__foot { flex-direction: column; }
}
</style>
