<template>
  <main class="bot-traffic">
    <!-- ===== 页头 ===== -->
    <header class="page-header">
      <div class="header-text">
        <h1>Bot 流量识别与归因</h1>
        <p class="subtitle">
          识别 AI Bot 与搜索引擎爬虫对站点的访问，按 Bot / 地区页面归因转化，直接看 AI 生态带来的真实曝光。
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
        <button class="btn-primary" @click="openPageModal()">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round">
            <line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/>
          </svg>
          登记页面
        </button>
      </div>
    </header>

    <!-- ===== 统计面板 ===== -->
    <section class="stats-row">
      <div class="stat-card">
        <div class="stat-icon-wrap" style="background:#eef2ff;color:#4f46e5">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><rect x="4" y="4" width="16" height="16" rx="2"/><path d="M8 8h8"/><path d="M8 12h5"/><path d="M8 16h7"/></svg>
        </div>
        <div class="stat-body">
          <span class="stat-label">Bot 总访问</span>
          <span class="stat-value">{{ totals?.totalVisits ?? 0 }}</span>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon-wrap" style="background:#d1fae5;color:#059669">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M12 2a4 4 0 0 1 4 4v2a4 4 0 0 1-8 0V6a4 4 0 0 1 4-4Z"/><path d="M5 12a7 7 0 0 1 14 0v2a7 7 0 0 1-14 0v-2Z"/><path d="M12 19v3"/></svg>
        </div>
        <div class="stat-body">
          <span class="stat-label">AI Bot 访问</span>
          <span class="stat-value green">{{ totals?.aiBotVisits ?? 0 }}</span>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon-wrap" style="background:#fee2e2;color:#dc2626">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
        </div>
        <div class="stat-body">
          <span class="stat-label">转化事件</span>
          <span class="stat-value red">{{ totals?.conversions ?? 0 }}</span>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon-wrap" style="background:#e0e7ff;color:#4338ca">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="10"/><path d="M8 12l3 3 5-6"/></svg>
        </div>
        <div class="stat-body">
          <span class="stat-label">转化率</span>
          <span class="stat-value indigo">{{ formatRate(totals?.conversionRate) }}%</span>
        </div>
      </div>
    </section>

    <!-- ===== 趋势图 ===== -->
    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>Bot 访问趋势</h3>
          <p>AI Bot 与爬虫访问量的日变化，转化事件单独标记。</p>
        </div>
      </div>
      <div v-if="overview && overview.trend.length" class="chart-wrap">
        <VChart :option="chartOption" autoresize />
      </div>
      <div v-else class="panel-empty">
        暂无 Bot 访问数据。登记站点页面后，将公开埋点接入站点 JS 或 CDN 日志即可开始采集。
      </div>
    </section>

    <div class="grid-2col">
      <!-- ===== 分 Bot 明细 ===== -->
      <section class="panel">
        <div class="panel-head">
          <div>
            <h3>Bot 来源明细</h3>
            <p>按 User-Agent 指纹识别出的具体 Bot 与访问量。</p>
          </div>
        </div>
        <div v-if="!overview || overview.bots.length === 0" class="panel-empty">暂无数据</div>
        <table v-else class="data-table">
          <thead>
            <tr><th>Bot</th><th>类型</th><th>访问</th><th>转化</th><th>转化率</th><th>占比</th></tr>
          </thead>
          <tbody>
            <tr v-for="bot in overview.bots" :key="bot.name">
              <td>
                <div class="bot-name">
                  <span :class="['bot-dot', { ai: bot.ai }]"></span>
                  <b>{{ bot.label }}</b>
                </div>
              </td>
              <td><span :class="['tag', bot.ai ? 'tag-blue' : 'tag-muted']">{{ bot.ai ? 'AI 助手' : categoryLabel(bot.category) }}</span></td>
              <td>{{ bot.visits }}</td>
              <td>{{ bot.conversions }}</td>
              <td>{{ formatRate(bot.conversionRate) }}%</td>
              <td>
                <div class="share-cell"><span :style="{ width: `${Math.min(bot.share, 100)}%` }"></span></div>
                {{ formatRate(bot.share) }}%
              </td>
            </tr>
          </tbody>
        </table>
      </section>

      <!-- ===== 页面归因 ===== -->
      <section class="panel">
        <div class="panel-head">
          <div>
            <h3>页面转化归因</h3>
            <p>Bot 访问集中在哪些页面，转化页表现如何。</p>
          </div>
        </div>
        <div v-if="!overview || overview.pages.length === 0" class="panel-empty">暂无页面数据，登记页面后将展示归因。</div>
        <table v-else class="data-table">
          <thead>
            <tr><th>页面</th><th>访问</th><th>转化</th></tr>
          </thead>
          <tbody>
            <tr v-for="page in overview.pages" :key="page.pageId">
              <td>
                <div class="page-cell">
                  <b>{{ page.title }}</b>
                  <span class="page-url">{{ page.url }}</span>
                </div>
              </td>
              <td>{{ page.visits }}</td>
              <td><span :class="['tag', page.conversions > 0 ? 'tag-green' : 'tag-muted']">{{ page.conversions }}</span></td>
            </tr>
          </tbody>
        </table>
      </section>
    </div>

    <!-- ===== 登记的站点页面管理 ===== -->
    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>登记的站点页面</h3>
          <p>登记后，公开埋点即可按页面归属 Bot 访问与转化。标记为「转化页」的页面被 Bot 访问时记为转化事件。</p>
        </div>
      </div>
      <table class="data-table">
        <thead>
          <tr><th>标题</th><th>URL</th><th>转化页</th><th>状态</th><th>访问</th><th>转化</th><th class="col-actions">操作</th></tr>
        </thead>
        <tbody>
          <tr v-if="pagesLoading" class="state-row"><td colspan="7"><div class="loading-spinner"></div>加载中...</td></tr>
          <tr v-else-if="pages.length === 0" class="state-row"><td colspan="7">尚未登记站点页面</td></tr>
          <tr v-for="page in pages" :key="page.id">
            <td><b>{{ page.title || '—' }}</b></td>
            <td><a :href="page.url" target="_blank" rel="noopener noreferrer" class="page-url">{{ page.url }}</a></td>
            <td><span :class="['tag', page.isConversion ? 'tag-green' : 'tag-muted']">{{ page.isConversion ? '是' : '否' }}</span></td>
            <td><span :class="['tag', page.isActive ? 'tag-blue' : 'tag-muted']">{{ page.isActive ? '启用' : '停用' }}</span></td>
            <td>{{ page.visitCount }}</td>
            <td>{{ page.conversionCount }}</td>
            <td>
              <div class="actions">
                <button class="link-btn" @click="openPageModal(page)">编辑</button>
                <button class="link-btn link-danger" @click="confirmDeletePage(page)">删除</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </section>

    <!-- ===== 登记页面 Modal ===== -->
    <div v-if="showPageModal" class="modal-overlay" @click.self="showPageModal = false">
      <div class="modal-card">
        <div class="modal-head">
          <h3>{{ editingPage ? '编辑页面' : '登记站点页面' }}</h3>
          <button class="modal-close" @click="showPageModal = false">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
          </button>
        </div>
        <div class="field-group">
          <label>页面标题</label>
          <input v-model="pageForm.title" type="text" placeholder="如：核心服务页" />
        </div>
        <div class="field-group">
          <label>页面 URL <span class="required">*</span></label>
          <input v-model="pageForm.url" type="text" placeholder="https://example.com/services" />
          <span class="field-hint">完整 URL 或域名均可，埋点上报的页面 URL 与之匹配即归属到此页。</span>
        </div>
        <div class="field-group">
          <label class="checkbox-label">
            <input v-model="pageForm.isConversion" type="checkbox" />
            标记为转化页（Bot 访问即记为转化事件）
          </label>
        </div>
        <div class="field-group">
          <label class="checkbox-label">
            <input v-model="pageForm.isActive" type="checkbox" />
            启用（启用后参与 URL 归属匹配）
          </label>
        </div>
        <div v-if="pageError" class="error-text">{{ pageError }}</div>
        <div class="modal-foot">
          <button class="btn-cancel" @click="showPageModal = false">取消</button>
          <button class="btn-confirm" :disabled="pageSaving" @click="submitPage">{{ pageSaving ? '保存中...' : '保存' }}</button>
        </div>
      </div>
    </div>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { LineChart, BarChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent } from 'echarts/components'
import {
  getBotTrafficOverview,
  getBotTrafficPages,
  createBotTrafficPage,
  updateBotTrafficPage,
  deleteBotTrafficPage,
  type BotTrafficOverview,
  type SitePage
} from '@/api/botTraffic'
import { notifySuccess, notifyError } from '@/utils/feedback'

use([CanvasRenderer, LineChart, BarChart, GridComponent, TooltipComponent, LegendComponent])

const timeRanges = [7, 30, 90] as const
const days = ref<number>(30)
const overview = ref<BotTrafficOverview | null>(null)
const pages = ref<SitePage[]>([])
const pagesLoading = ref(false)

const showPageModal = ref(false)
const editingPage = ref<SitePage | null>(null)
const pageSaving = ref(false)
const pageError = ref('')
const pageForm = reactive({
  title: '',
  url: '',
  isConversion: false,
  isActive: true
})

const totals = computed(() => overview.value?.totals)

function formatRate(value?: number) {
  return Number(value || 0).toFixed(2)
}

function categoryLabel(category: string) {
  const labels: Record<string, string> = {
    chatgpt: 'ChatGPT', claude: 'Claude', perplexity: 'Perplexity',
    gemini: 'Google AI', doubao: '豆包', qwen: '通义千问', kimi: 'Kimi',
    baidu: '百度', hunyuan: '腾讯混元', meta: 'Meta AI', grok: 'Grok',
    cohere: 'Cohere', you: 'You.com', amazon: 'Amazon', apple: 'Apple',
    seo: 'SEO 爬虫', other: '其他'
  }
  return labels[category] || category
}

const chartOption = computed(() => {
  const trend = overview.value?.trend || []
  return {
    animationDuration: 520,
    grid: { top: 28, right: 18, bottom: 26, left: 9, containLabel: true },
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(255,255,255,0.98)',
      borderColor: '#dfe4ee',
      textStyle: { color: '#374151' }
    },
    legend: { top: 0, data: ['访问量', '转化'] },
    xAxis: {
      type: 'category',
      data: trend.map((item) => item.day.slice(5)),
      axisLine: { lineStyle: { color: '#e4e9f2' } },
      axisLabel: { color: '#8490a4' }
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#edf0f5' } },
      axisLabel: { color: '#8490a4' }
    },
    series: [
      {
        name: '访问量',
        type: 'bar',
        data: trend.map((item) => item.visits),
        itemStyle: { color: '#4f7cff', borderRadius: [4, 4, 0, 0] },
        barMaxWidth: 22
      },
      {
        name: '转化',
        type: 'line',
        data: trend.map((item) => item.conversions),
        smooth: true,
        symbolSize: 6,
        itemStyle: { color: '#059669' },
        lineStyle: { width: 2 }
      }
    ]
  }
})

async function loadOverview(range?: number) {
  if (range) days.value = range
  try {
    overview.value = await getBotTrafficOverview(days.value)
  } catch (error) {
    notifyError(error, '加载 Bot 流量失败')
  }
}

async function loadPages() {
  pagesLoading.value = true
  try {
    pages.value = await getBotTrafficPages()
  } catch (error) {
    notifyError(error, '加载站点页面失败')
  } finally {
    pagesLoading.value = false
  }
}

function openPageModal(page?: SitePage) {
  editingPage.value = page || null
  pageError.value = ''
  pageForm.title = page?.title || ''
  pageForm.url = page?.url || ''
  pageForm.isConversion = Boolean(page?.isConversion)
  pageForm.isActive = page ? Boolean(page.isActive) : true
  showPageModal.value = true
}

async function submitPage() {
  if (!pageForm.url.trim()) {
    pageError.value = '请填写页面 URL'
    return
  }
  pageSaving.value = true
  pageError.value = ''
  try {
    const payload = {
      title: pageForm.title.trim(),
      url: pageForm.url.trim(),
      isConversion: pageForm.isConversion,
      isActive: pageForm.isActive
    }
    if (editingPage.value) {
      await updateBotTrafficPage(editingPage.value.id, payload)
      notifySuccess('页面已更新')
    } else {
      await createBotTrafficPage(payload)
      notifySuccess('页面已登记')
    }
    showPageModal.value = false
    await Promise.all([loadPages(), loadOverview()])
  } catch (error) {
    notifyError(error, '保存失败')
  } finally {
    pageSaving.value = false
  }
}

async function confirmDeletePage(page: SitePage) {
  if (!window.confirm(`确认删除页面「${page.title || page.url}」？删除后该页的 Bot 归因将不再关联。`)) return
  try {
    await deleteBotTrafficPage(page.id)
    notifySuccess('页面已删除')
    await Promise.all([loadPages(), loadOverview()])
  } catch (error) {
    notifyError(error, '删除失败')
  }
}

onMounted(() => {
  loadOverview()
  loadPages()
})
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
.btn-primary {
  display: inline-flex; align-items: center; gap: 6px;
  background: #1e293b; color: #fff; border: none; border-radius: 10px;
  padding: 9px 16px; font: inherit; font-size: 14px; cursor: pointer;
}
.btn-primary:hover { background: #0f172a; }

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
.state-row td { text-align: center; color: #94a3b8; padding: 20px; }
.loading-spinner {
  display: inline-block; width: 14px; height: 14px; margin-right: 6px;
  border: 2px solid #e2e8f0; border-top-color: #4f7cff; border-radius: 50%;
  vertical-align: middle; animation: spin 0.8s linear infinite;
}
@keyframes spin { to { transform: rotate(360deg); } }

.bot-name { display: flex; align-items: center; gap: 8px; }
.bot-name b { color: #1e293b; }
.bot-dot { width: 8px; height: 8px; border-radius: 50%; background: #94a3b8; }
.bot-dot.ai { background: #4f7cff; box-shadow: 0 0 0 3px #eef2ff; }
.tag { display: inline-block; padding: 3px 8px; border-radius: 999px; font-size: 11px; }
.tag-blue { color: #2563eb; background: #eff6ff; }
.tag-green { color: #047857; background: #ecfdf5; }
.tag-muted { color: #64748b; background: #f1f5f9; }
.share-cell { display: inline-block; width: 60px; height: 5px; margin-right: 8px; border-radius: 5px; background: #e8edf5; vertical-align: middle; overflow: hidden; }
.share-cell span { display: block; height: 100%; background: #4f7cff; }

.page-cell b { display: block; color: #1e293b; }
.page-url { display: block; max-width: 380px; color: #2563eb; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: 12px; }
.actions { display: flex; gap: 10px; }
.link-btn { border: none; background: none; color: #2563eb; cursor: pointer; padding: 0; font: inherit; font-size: 13px; }
.link-danger { color: #dc2626; }

.modal-overlay { position: fixed; inset: 0; background: rgba(15, 23, 42, 0.4); display: grid; place-items: center; z-index: 60; }
.modal-card { width: min(460px, calc(100vw - 32px)); background: #fff; border-radius: 16px; padding: 22px; box-shadow: 0 24px 80px rgba(0,0,0,0.2); }
.modal-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.modal-head h3 { margin: 0; }
.modal-close { border: none; background: transparent; cursor: pointer; color: #64748b; }
.field-group { margin-bottom: 14px; }
.field-group label { display: block; font-size: 13px; font-weight: 600; margin-bottom: 6px; color: #334155; }
.field-group input[type="text"] {
  width: 100%; border: 1px solid #e2e8f0; border-radius: 10px; padding: 10px 12px; font: inherit; box-sizing: border-box;
}
.field-hint { display: block; margin-top: 5px; color: #94a3b8; font-size: 12px; }
.required { color: #dc2626; }
.checkbox-label { display: flex; align-items: center; gap: 8px; font-weight: 500 !important; cursor: pointer; }
.error-text { color: #dc2626; background: #fef2f2; border-radius: 8px; padding: 9px 11px; font-size: 13px; margin-bottom: 12px; }
.modal-foot { display: flex; justify-content: flex-end; gap: 10px; margin-top: 6px; }
.btn-cancel { border: 1px solid #e2e8f0; background: #fff; color: #475569; border-radius: 10px; padding: 9px 18px; cursor: pointer; font: inherit; }
.btn-confirm { border: none; background: #1e293b; color: #fff; border-radius: 10px; padding: 9px 18px; cursor: pointer; font: inherit; }
.btn-confirm:disabled { opacity: 0.5; cursor: not-allowed; }

@media (max-width: 1100px) {
  .stats-row { grid-template-columns: repeat(2, 1fr); }
  .grid-2col { grid-template-columns: 1fr; }
}
@media (max-width: 640px) {
  .page-header { flex-direction: column; }
  .stats-row { grid-template-columns: 1fr; }
}
</style>
