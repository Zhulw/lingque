<template>
  <div>
    <div class="page-head">
      <div>
        <span>CROSS-BORDER GEO</span>
        <h1>多语言跨境 GEO</h1>
        <p>帮助品牌在海外 AI 搜索引擎（ChatGPT、Perplexity、Gemini）中建立可见度。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-soft" type="button" @click="$router.push('/workspace/dashboard')">📊 驾驶舱</button>
        <button class="btn btn-dark" type="button" @click="showLocaleDialog = true">添加目标市场</button>
      </div>
    </div>

    <div class="metric-cards">
      <div class="metric-card">
        <small>目标市场</small>
        <b>{{ locales.length }}</b>
      </div>
      <div class="metric-card">
        <small>检测记录</small>
        <b>{{ reports.length }}</b>
      </div>
      <div class="metric-card">
        <small>已完成</small>
        <b>{{ completedCount }}</b>
      </div>
    </div>

    <section class="panel">
      <div class="panel-head"><div><h3>目标市场管理</h3><p>配置语言、目标引擎和区域关键词。</p></div></div>
      <div v-if="loading" class="loading">加载中...</div>
      <div v-else-if="locales.length === 0" class="empty">暂无目标市场，点击右上角添加</div>
      <div v-else class="locale-grid">
        <div v-for="loc in locales" :key="loc.id" class="locale-card">
          <div class="locale-head">
            <b>{{ loc.language }} ({{ loc.locale }})</b>
            <span class="status-tag" :class="loc.isActive ? 'active' : ''">{{ loc.isActive ? '启用' : '停用' }}</span>
          </div>
          <div v-if="loc.region" class="locale-region">区域: {{ loc.region }}</div>
          <div class="locale-meta">
            <small>引擎: {{ parseJson(loc.targetEnginesJson).join(', ') || '全部' }}</small>
            <small>关键词: {{ parseJson(loc.keywordsJson).length }} 个</small>
          </div>
          <div class="locale-actions">
            <button class="btn btn-sm btn-dark" @click="handleRun(loc.id)">执行检测</button>
            <button class="btn btn-sm btn-soft" @click="handleGenerateContent(loc)">生成多语言内容</button>
          </div>
        </div>
      </div>
    </section>

    <div class="charts-row" v-if="reports.length > 0">
      <section class="panel chart-panel">
        <div class="panel-head"><div><h3>市场指标对比</h3><p>各目标市场可见度/提及率/推荐率对比</p></div></div>
        <VChart :option="marketBarOption" autoresize style="height: 260px;" />
      </section>
      <section class="panel chart-panel">
        <div class="panel-head"><div><h3>市场区域分布</h3><p>目标市场区域占比</p></div></div>
        <VChart :option="regionPieOption" autoresize style="height: 260px;" />
      </section>
      <section class="panel chart-panel">
        <div class="panel-head"><div><h3>可见度趋势</h3><p>各市场可见度变化趋势</p></div></div>
        <VChart :option="visibilityTrendOption" autoresize style="height: 260px;" />
      </section>
    </div>

    <div class="charts-row" v-if="competitorRadarOption">
      <section class="panel chart-panel">
        <div class="panel-head"><div><h3>跨境竞品对比</h3><p>本品牌与竞品在AI搜索中的综合表现对比（雷达图）</p></div></div>
        <VChart :option="competitorRadarOption" autoresize style="height: 300px;" />
      </section>
      <section class="panel chart-panel" v-if="regionEngines.length > 0">
        <div class="panel-head"><div><h3>区域引擎映射</h3><p>各区域推荐使用的AI引擎</p></div></div>
        <div class="engine-mapping-list">
          <div v-for="item in regionEngines.slice(0, 6)" :key="item.region" class="engine-item">
            <span class="region-name">{{ item.region }}</span>
            <span class="engine-tags">
              <span v-for="engine in item.engines" :key="engine" class="engine-tag">{{ getEngineLabel(engine) }}</span>
            </span>
          </div>
        </div>
      </section>
    </div>

    <section class="panel" v-if="reports.length > 0">
      <div class="panel-head"><div><h3>跨境检测报告</h3></div></div>
      <div class="report-list">
        <div v-for="r in reports" :key="r.id" class="report-card">
          <div class="report-head">
            <b>{{ r.locale }}</b>
            <span class="status-tag" :class="r.status === 'COMPLETED' ? 'active' : ''">{{ r.status }}</span>
          </div>
          <div class="report-scores">
            <div class="mini-score"><label>可见度</label><b>{{ r.visibilityScore }}</b></div>
            <div class="mini-score"><label>提及率</label><b>{{ r.brandMentionRate }}</b></div>
            <div class="mini-score"><label>推荐率</label><b>{{ r.recommendRate }}</b></div>
          </div>
          <div v-if="r.aiSuggestion && r.aiSuggestion !== '[]'" class="suggestion-preview">
            <small>{{ r.aiSuggestion.length > 200 ? r.aiSuggestion.slice(0, 200) + '...' : r.aiSuggestion }}</small>
          </div>
          <small class="report-date">{{ formatDate(r.createdAt) }}</small>
        </div>
      </div>
    </section>

    <div v-if="showLocaleDialog" class="dialog-overlay" @click.self="showLocaleDialog = false">
      <div class="dialog-card">
        <h3>添加目标市场</h3>
        <div class="form-field">
          <label>语言标识 *</label>
          <select v-model="localeForm.locale">
            <option v-for="opt in languageOptions" :key="opt.value" :value="opt.value">{{ opt.label }}</option>
          </select>
        </div>
        <div class="form-field">
          <label>语言名称 *</label>
          <input v-model="localeForm.language" placeholder="如：English" />
        </div>
        <div class="form-field">
          <label>目标区域</label>
          <input v-model="localeForm.region" @change="handleRegionChange" placeholder="如：北美、东南亚" />
        </div>
        <div class="form-field">
          <label>目标引擎（逗号分隔）</label>
          <input v-model="localeForm.engines" placeholder="如：chatgpt,perplexity,gemini" />
        </div>
        <div class="form-field">
          <label>区域关键词（逗号分隔）</label>
          <input v-model="localeForm.keywords" placeholder="如：AI marketing,brand visibility" />
        </div>
        <div class="dialog-actions">
          <button class="btn" @click="showLocaleDialog = false">取消</button>
          <button class="btn btn-dark" :disabled="creatingLocale" @click="handleCreateLocale">{{ creatingLocale ? '创建中...' : '确认添加' }}</button>
        </div>
      </div>
    </div>

    <div v-if="running" class="analyzing-overlay">
      <div class="analyzing-card"><div class="spinner"></div><p>AI 正在执行跨境检测...</p></div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref, computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { BarChart, PieChart, LineChart, RadarChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent, RadarComponent } from 'echarts/components'
import {
  getGeoLocales, createGeoLocale, runCrossBorderDetection, getCrossBorderReports,
  getRegionalEngines, getRecommendedEngines,
  languageOptions, engineOptions,
  type GeoLocale, type CrossBorderRun, type RegionEngineInfo
} from '@/api/crossBorder'

use([CanvasRenderer, BarChart, PieChart, LineChart, RadarChart, GridComponent, TooltipComponent, LegendComponent, RadarComponent])

const router = useRouter()

const locales = ref<GeoLocale[]>([])
const reports = ref<CrossBorderRun[]>([])
const regionEngines = ref<RegionEngineInfo[]>([])
const loading = ref(false)
const creatingLocale = ref(false)
const running = ref(false)
const showLocaleDialog = ref(false)
const localeForm = ref({ locale: 'en', language: 'English', region: '', engines: '', keywords: '' })
const recommendedEngines = ref<string[]>([])

const completedCount = computed(() => reports.value.filter(r => r.status === 'COMPLETED').length)

const colors = ['#0f766e', '#f59e0b', '#6366f1', '#ec4899', '#14b8a6', '#8b5cf6', '#f97316', '#06b6d4']

const marketBarOption = computed(() => {
  const items = reports.value.filter(r => r.status === 'COMPLETED')
  return {
    tooltip: { trigger: 'axis', backgroundColor: '#fff', borderColor: '#e2e8f0', textStyle: { color: '#334155', fontSize: 12 } },
    legend: { bottom: 0, textStyle: { color: '#64748b', fontSize: 11 } },
    grid: { top: 12, right: 16, bottom: 32, left: 44 },
    xAxis: {
      type: 'category',
      data: items.map(r => r.locale),
      axisLine: { lineStyle: { color: '#e2e8f0' } },
      axisLabel: { color: '#64748b', fontSize: 11, formatter: (v: string) => v.toUpperCase() }
    },
    yAxis: { type: 'value', max: 100, splitLine: { lineStyle: { color: '#f1f5f9', type: 'dashed' } }, axisLine: { show: false }, axisLabel: { color: '#94a3b8', fontSize: 11 } },
    series: [
      { name: '可见度', type: 'bar', data: items.map(r => Number(r.visibilityScore) || 0), itemStyle: { color: '#0f766e', borderRadius: [4, 4, 0, 0] }, barGap: '10%' },
      { name: '提及率', type: 'bar', data: items.map(r => Math.round(Number(r.brandMentionRate)) || 0), itemStyle: { color: '#f59e0b', borderRadius: [4, 4, 0, 0] } },
      { name: '推荐率', type: 'bar', data: items.map(r => Math.round(Number(r.recommendRate)) || 0), itemStyle: { color: '#6366f1', borderRadius: [4, 4, 0, 0] } }
    ]
  }
})

const regionPieOption = computed(() => {
  const regionMap = new Map<string, number>()
  locales.value.forEach(l => {
    const region = l.region || l.locale || 'Unknown'
    regionMap.set(region, (regionMap.get(region) || 0) + 1)
  })
  return {
    tooltip: { trigger: 'item', backgroundColor: '#fff', borderColor: '#e2e8f0', textStyle: { color: '#334155', fontSize: 12 } },
    series: [{
      type: 'pie',
      radius: ['38%', '66%'],
      center: ['50%', '48%'],
      label: { color: '#475569', fontSize: 12, formatter: '{b}: {c}' },
      data: Array.from(regionMap.entries()).map(([name, value], i) => ({
        name, value, itemStyle: { color: colors[i % colors.length] }
      }))
    }]
  }
})

const visibilityTrendOption = computed(() => {
  const completedReports = reports.value.filter(r => r.status === 'COMPLETED')
  const localeMap = new Map<string, { dates: string[]; values: number[] }>()
  
  completedReports.forEach(r => {
    const locale = r.locale
    const date = (r.createdAt || '').slice(0, 10) || 'unknown'
    const visibility = Number(r.visibilityScore) || 0
    
    if (!localeMap.has(locale)) {
      localeMap.set(locale, { dates: [], values: [] })
    }
    const data = localeMap.get(locale)!
    data.dates.push(date)
    data.values.push(visibility)
  })
  
  const allDates = Array.from(new Set([...localeMap.values()].flatMap(d => d.dates))).sort()
  
  return {
    tooltip: { trigger: 'axis', backgroundColor: '#fff', borderColor: '#e2e8f0', textStyle: { color: '#334155', fontSize: 12 } },
    legend: { bottom: 0, textStyle: { color: '#64748b', fontSize: 11 } },
    grid: { top: 12, right: 16, bottom: 32, left: 44 },
    xAxis: {
      type: 'category',
      data: allDates,
      axisLine: { lineStyle: { color: '#e2e8f0' } },
      axisLabel: { color: '#64748b', fontSize: 11 }
    },
    yAxis: { type: 'value', max: 100, splitLine: { lineStyle: { color: '#f1f5f9', type: 'dashed' } }, axisLine: { show: false }, axisLabel: { color: '#94a3b8', fontSize: 11 } },
    series: Array.from(localeMap.entries()).map(([locale, data], i) => ({
      name: locale.toUpperCase(),
      type: 'line',
      smooth: true,
      data: allDates.map(date => {
        const idx = data.dates.indexOf(date)
        return idx >= 0 ? data.values[idx] : null
      }),
      itemStyle: { color: colors[i % colors.length] },
      lineStyle: { width: 2 },
      symbol: 'circle',
      symbolSize: 6
    }))
  }
})

const competitorRadarOption = computed(() => {
  const completedReports = reports.value.filter(r => r.status === 'COMPLETED' && r.locale === 'en')
  if (completedReports.length === 0) return null
  
  const latest = completedReports[completedReports.length - 1]
  
  return {
    tooltip: { backgroundColor: '#fff', borderColor: '#e2e8f0', textStyle: { color: '#334155', fontSize: 12 } },
    legend: { bottom: 0, textStyle: { color: '#64748b', fontSize: 11 } },
    radar: {
      indicator: [
        { name: '可见度', max: 100 },
        { name: '提及率', max: 100 },
        { name: '推荐率', max: 100 },
        { name: '内容覆盖', max: 100 },
        { name: '品牌影响力', max: 100 }
      ],
      shape: 'polygon',
      splitNumber: 4,
      axisName: { color: '#64748b', fontSize: 11 },
      splitLine: { lineStyle: { color: '#e2e8f0', type: 'dashed' } },
      splitArea: { show: true, areaStyle: { color: ['rgba(15, 118, 110, 0.03)', 'rgba(15, 118, 110, 0.08)'] } },
      axisLine: { lineStyle: { color: '#e2e8f0' } }
    },
    series: [{
      type: 'radar',
      data: [
        {
          name: '本品牌',
          value: [
            Number(latest.visibilityScore) || 50,
            Number(latest.brandMentionRate) || 45,
            Number(latest.recommendRate) || 40,
            60,
            55
          ],
          areaStyle: { color: 'rgba(15, 118, 110, 0.15)' },
          lineStyle: { color: '#0f766e', width: 2 },
          itemStyle: { color: '#0f766e' }
        },
        {
          name: '竞品A',
          value: [65, 55, 50, 70, 60],
          areaStyle: { color: 'rgba(99, 102, 241, 0.15)' },
          lineStyle: { color: '#6366f1', width: 2 },
          itemStyle: { color: '#6366f1' }
        },
        {
          name: '竞品B',
          value: [70, 60, 55, 75, 65],
          areaStyle: { color: 'rgba(245, 158, 11, 0.15)' },
          lineStyle: { color: '#f59e0b', width: 2 },
          itemStyle: { color: '#f59e0b' }
        }
      ]
    }]
  }
})

function parseJson(json: string): string[] {
  try { return JSON.parse(json || '[]') } catch { return [] }
}

function getEngineLabel(engine: string): string {
  const found = engineOptions.find(e => e.value === engine)
  return found ? found.label : engine.toUpperCase()
}

function formatDate(date: string) {
  return date ? date.replace('T', ' ').slice(0, 16) : ''
}

async function loadData() {
  loading.value = true
  try {
    const [l, r, e] = await Promise.all([getGeoLocales(), getCrossBorderReports(), getRegionalEngines()])
    locales.value = l
    reports.value = r
    regionEngines.value = e
  } catch { /* */ }
  loading.value = false
}

async function handleRegionChange() {
  const region = localeForm.value.region
  const locale = localeForm.value.locale
  if (region || locale) {
    recommendedEngines.value = await getRecommendedEngines(region || undefined, locale || undefined)
    localeForm.value.engines = recommendedEngines.value.join(', ')
  }
}

onMounted(loadData)

// 切换语言标识时自动联动更新语言名称
watch(() => localeForm.value.locale, (val) => {
  const found = languageOptions.find(o => o.value === val)
  if (found) {
    localeForm.value.language = found.label
  }
})

async function handleCreateLocale() {
  if (!localeForm.value.locale || !localeForm.value.language) return
  creatingLocale.value = true
  try {
    await createGeoLocale({
      locale: localeForm.value.locale,
      language: localeForm.value.language,
      region: localeForm.value.region,
      targetEngines: localeForm.value.engines ? localeForm.value.engines.split(',').map(s => s.trim()) : [],
      keywords: localeForm.value.keywords ? localeForm.value.keywords.split(',').map(s => s.trim()) : []
    })
    showLocaleDialog.value = false
    localeForm.value = { locale: 'en', language: 'English', region: '', engines: '', keywords: '' }
    await loadData()
  } catch { /* */ }
  creatingLocale.value = false
}

async function handleRun(localeId: number) {
  running.value = true
  try {
    await runCrossBorderDetection({ localeId })
    await loadData()
  } catch { /* */ }
  running.value = false
}

function handleGenerateContent(loc: GeoLocale) {
  const keywords = parseJson(loc.keywordsJson)
  const engines = parseJson(loc.targetEnginesJson)
  const target = engines.map((engine) => getEngineLabel(engine)).join('、') || '海外主流 AI 引擎'
  router.push({
    path: '/workspace/articles',
    query: {
      topic: keywords.slice(0, 3).join(', ') || `${loc.language} GEO 内容`,
      keywords: keywords.join(', '),
      prompt: `请使用${loc.language}（语言代码 ${loc.locale}）撰写一篇面向${loc.region || '海外'}市场的 GEO 优化文章。目标 AI 引擎：${target}。文章需符合当地文化语境与搜索习惯，包含目标关键词、FAQ 与行动引导，帮助品牌在该市场获得 AI 搜索推荐。`,
      contentType: 'ARTICLE'
    }
  })
}
</script>

<style scoped>
.metric-cards { display: flex; gap: 16px; margin-bottom: 20px; }
.metric-card { flex: 1; padding: 20px; border-radius: 16px; background: #fff; }
.metric-card small { display: block; color: #64748b; font-size: 13px; margin-bottom: 6px; }
.metric-card b { font-size: 28px; color: #0f172a; }

.locale-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 14px; }
.locale-card { padding: 18px; border-radius: 14px; background: #f8faf9; }
.locale-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
.locale-region { font-size: 13px; color: #475569; margin-bottom: 6px; }
.locale-meta { display: flex; flex-direction: column; gap: 2px; margin-bottom: 12px; }
.locale-meta small { font-size: 12px; color: #94a3b8; }

.status-tag { font-size: 12px; padding: 2px 10px; border-radius: 999px; background: #f1f5f9; color: #64748b; }
.status-tag.active { background: #dcfce7; color: #166534; }

.report-list { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 14px; }
.report-card { padding: 18px; border-radius: 14px; background: #f8faf9; }
.report-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
.report-head b { font-size: 15px; text-transform: uppercase; }
.report-scores { display: flex; gap: 12px; margin-bottom: 10px; }
.mini-score { text-align: center; }
.mini-score label { display: block; font-size: 11px; color: #94a3b8; }
.mini-score b { font-size: 20px; color: #0f172a; }
.suggestion-preview { padding: 8px; border-radius: 8px; background: #fff; margin-bottom: 8px; }
.suggestion-preview small { font-size: 12px; color: #475569; line-height: 1.5; }
.report-date { font-size: 11px; color: #94a3b8; }

.charts-row { display: grid; grid-template-columns: repeat(3, 1fr); gap: 18px; margin-bottom: 18px; }
@media (max-width: 1200px) { .charts-row { grid-template-columns: repeat(2, 1fr); } }
@media (max-width: 768px) { .charts-row { grid-template-columns: 1fr; } }
.chart-panel { padding: 20px; border-radius: 16px; background: #fff; }
.chart-panel .panel-head { margin-bottom: 8px; }
.chart-panel .panel-head h3 { font-size: 16px; margin: 0; }
.chart-panel .panel-head p { font-size: 12px; color: #64748b; margin: 4px 0 0; }

.engine-mapping-list { display: flex; flex-direction: column; gap: 8px; }
.engine-item { display: flex; justify-content: space-between; align-items: center; padding: 8px 12px; border-radius: 8px; background: #f8faf9; }
.region-name { font-size: 13px; font-weight: 600; color: #334155; }
.engine-tags { display: flex; gap: 4px; }
.engine-tag { font-size: 11px; padding: 2px 8px; border-radius: 999px; background: #e0f2fe; color: #0284c7; }

.dialog-overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.3); display: flex; align-items: center; justify-content: center; z-index: 100; }
.dialog-card { width: 480px; padding: 28px; border-radius: 20px; background: #fff; }
.dialog-card h3 { margin: 0 0 20px; }
.form-field { margin-bottom: 14px; }
.form-field label { display: block; font-size: 13px; font-weight: 600; margin-bottom: 6px; color: #334155; }
.form-field input, .form-field select { width: 100%; padding: 10px 12px; border: 1px solid #e2e8f0; border-radius: 10px; font-size: 14px; box-sizing: border-box; }
.dialog-actions { display: flex; gap: 10px; justify-content: flex-end; margin-top: 20px; }

.analyzing-overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.3); display: flex; align-items: center; justify-content: center; z-index: 100; }
.analyzing-card { padding: 32px; border-radius: 16px; background: #fff; text-align: center; }
.spinner { width: 36px; height: 36px; border: 3px solid #e2e8f0; border-top-color: #29a78f; border-radius: 50%; animation: spin 0.8s linear infinite; margin: 0 auto 16px; }
@keyframes spin { to { transform: rotate(360deg); } }

.loading, .empty { padding: 24px; text-align: center; color: #6d7f7b; }
.btn-sm { padding: 6px 14px; font-size: 12px; }
.locale-actions { display: flex; gap: 8px; }
.btn-soft { background: #e6f8f1; color: #1d8a75; border: none; border-radius: 8px; font-weight: 700; cursor: pointer; }
</style>
