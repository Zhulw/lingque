<template>
  <div>
    <div class="page-head">
      <div>
        <span>COMPETITOR INTELLIGENCE</span>
        <h1>竞品情报分析</h1>
        <p>监控竞品在 AI 搜索引擎中的表现，发现内容差距并制定赶超策略。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-soft" type="button" @click="$router.push('/workspace/alert')">⚠ 查看预警</button>
        <button class="btn btn-dark" type="button" @click="showCreateDialog = true">添加竞品</button>
      </div>
    </div>

    <div class="metric-cards" v-if="profiles.length > 0">
      <div class="metric-card">
        <small>监控竞品数</small>
        <b>{{ profiles.length }}</b>
      </div>
      <div class="metric-card">
        <small>内容差距总数</small>
        <b>{{ contentGaps.length }}</b>
      </div>
      <div class="metric-card accent-danger">
        <small>高优先级差距</small>
        <b>{{ highSeverityGaps }}</b>
      </div>
      <div class="metric-card accent-warning">
        <small>中优先级差距</small>
        <b>{{ mediumSeverityGaps }}</b>
      </div>
      <div class="metric-card">
        <small>低优先级差距</small>
        <b>{{ lowSeverityGaps }}</b>
      </div>
    </div>

    <div class="charts-row" v-if="shareOfVoice && shareOfVoice.competitors.length > 0">
      <section class="panel chart-panel">
        <div class="panel-head"><div><h3>Share of Voice · 声量占比</h3><p>品牌与各竞品在AI搜索结果中的提及占比</p></div></div>
        <VChart :option="sovOption" autoresize style="height: 300px;" />
      </section>
      <section class="panel chart-panel" v-if="trend && trend.series.length > 0">
        <div class="panel-head">
          <div><h3>趋势追踪</h3><p>竞品指标随时间变化趋势</p></div>
          <select v-model="trendMetric" @change="loadTrend" class="metric-select">
            <option value="visibility_score">可见度分数</option>
            <option value="brand_mention_rate">提及率</option>
            <option value="recommend_rate">推荐率</option>
            <option value="first_place_rate">首选率</option>
            <option value="citation_count">引用数</option>
          </select>
        </div>
        <VChart :option="trendOption" autoresize style="height: 300px;" />
      </section>
    </div>

    <div class="charts-row" v-if="benchmarks.length > 0">
      <section class="panel chart-panel">
        <div class="panel-head"><div><h3>竞品可见度对标</h3><p>各竞品最近可见度分数对比</p></div></div>
        <VChart :option="barOption" autoresize style="height: 280px;" />
      </section>
      <section class="panel chart-panel">
        <div class="panel-head"><div><h3>多维对标雷达</h3><p>从多个维度对比竞品表现</p></div></div>
        <VChart :option="radarOption" autoresize style="height: 280px;" />
      </section>
    </div>

    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>竞品列表</h3>
          <p>管理您的竞品档案，查看对标数据和内容差距。</p>
        </div>
      </div>
      <div v-if="loading" class="loading" aria-busy="true">
        <AppSkeleton v-for="i in 8" :key="i" type="table-row" :columns="7" :col-widths="['18%','14%','14%','14%','14%','14%','12%']" style="height:52px" />
      </div>
      <EmptyState
        v-else-if="profiles.length === 0"
        variant="empty"
        title="暂无竞品情报"
        description="添加第一个竞品，开启 AI 搜索声量对标与内容差距分析"
        action-text="添加竞品"
        @action="showCreateDialog = true"
      />
      <table v-else class="data-table">
        <thead>
          <tr>
            <th>竞品名称</th>
            <th>域名</th>
            <th>行业</th>
            <th>状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="p in profiles" :key="p.id">
            <td><b>{{ p.name }}</b></td>
            <td>{{ p.domain || '-' }}</td>
            <td>{{ p.industry || '-' }}</td>
            <td><span class="status-tag" :class="p.isActive ? 'active' : ''">{{ p.isActive ? '监控中' : '已停用' }}</span></td>
            <td>
              <button class="btn-link" @click="handleAnalyze(p.id, p.name)">AI 分析差距</button>
              <button class="btn-link danger" @click="handleDelete(p.id)">删除</button>
            </td>
          </tr>
        </tbody>
      </table>
    </section>

    <section class="panel" v-if="comparison.length > 0">
      <div class="panel-head">
        <div>
          <h3>多维度对比矩阵</h3>
          <p>从7个维度全面评估各竞品的竞争力</p>
        </div>
        <button class="btn-link" @click="showComparisonMatrix = !showComparisonMatrix">
          {{ showComparisonMatrix ? '收起' : '展开' }}
        </button>
      </div>
      <div v-if="showComparisonMatrix" class="table-wrap">
        <table class="data-table comparison-table">
          <thead>
            <tr>
              <th>竞品</th>
              <th>可见度</th>
              <th>提及率%</th>
              <th>推荐率%</th>
              <th>首选率%</th>
              <th>引用数</th>
              <th>信源数</th>
              <th>差距数</th>
              <th>综合评分</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="c in comparison" :key="c.competitorId">
              <td><b>{{ c.name }}</b></td>
              <td>{{ c.visibilityScore?.toFixed(1) ?? '-' }}</td>
              <td>{{ c.mentionRate != null ? (c.mentionRate * 100).toFixed(1) : '-' }}</td>
              <td>{{ c.recommendRate != null ? (c.recommendRate * 100).toFixed(1) : '-' }}</td>
              <td>{{ c.firstPlaceRate != null ? (c.firstPlaceRate * 100).toFixed(1) : '-' }}</td>
              <td>{{ c.citationCount }}</td>
              <td>{{ c.sourceCount }}</td>
              <td><span class="severity-tag" :class="c.gapCount > 3 ? 'high' : c.gapCount > 0 ? 'medium' : 'low'">{{ c.gapCount }}</span></td>
              <td>
                <div class="score-bar">
                  <div class="score-fill" :style="{ width: (c.overallScore ?? 0) + '%', background: scoreColor(c.overallScore ?? 0) }"></div>
                  <span>{{ c.overallScore?.toFixed(0) ?? '-' }}</span>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <section class="panel" v-if="recommendedActions.length > 0">
      <div class="panel-head">
        <div>
          <h3>🚀 赶超推荐行动</h3>
          <p>基于内容差距自动生成的优先级行动清单，按严重度排序，逐一修补以缩小与竞品的差距。</p>
        </div>
      </div>
      <div class="action-list">
        <div v-for="(action, i) in recommendedActions" :key="action.id" class="action-item">
          <span class="action-index">{{ i + 1 }}</span>
          <div class="action-body">
            <div class="action-head">
              <span class="severity-tag" :class="action.severity.toLowerCase()">{{ action.severity }}</span>
              <span class="severity-tag gap-status" :class="'st-' + action.status.toLowerCase()">{{ gapStatusLabel(action.status) }}</span>
              <b>{{ action.topic }}</b>
              <span class="action-competitor">vs {{ action.competitorName }}</span>
            </div>
            <p>{{ action.aiSuggestion }}</p>
            <button class="btn-link fix-gap-btn" type="button" @click="handleFixGap(action)">
              ✍ 生成修补文章
            </button>
          </div>
        </div>
      </div>
    </section>

    <section class="panel" v-if="contentGaps.length > 0">
      <div class="panel-head">
        <div>
          <h3>内容差距分析</h3>
          <p>竞品被引用但您的品牌未被引用的话题。建议按"高优先级 → 中 → 低"顺序修补。</p>
        </div>
        <select v-model="gapStatusFilter" class="metric-select" @change="filterGaps">
          <option value="">全部状态</option>
          <option value="OPEN">待处理</option>
          <option value="IN_PROGRESS">处理中</option>
          <option value="CONTENT_GENERATED">已生成内容</option>
          <option value="DONE">已完成</option>
          <option value="IGNORED">已忽略</option>
        </select>
      </div>
      <div class="gap-list">
        <div v-for="gap in filteredGaps" :key="gap.id" class="gap-item">
          <div class="gap-head">
            <span class="severity-tag" :class="gap.severity.toLowerCase()">{{ gap.severity }}</span>
            <span class="severity-tag gap-status" :class="'st-' + gap.status.toLowerCase()">{{ gapStatusLabel(gap.status) }}</span>
            <b>{{ gap.topic }}</b>
            <small>竞品: {{ gap.competitorName }}</small>
          </div>
          <p>{{ gap.aiSuggestion }}</p>
          <div class="gap-meta">
            <span>{{ formatDate(gap.createdAt) }}</span>
            <span>{{ gap.gapType ? gap.gapType : '内容差距' }}</span>
            <div class="gap-actions">
              <button
                v-if="gap.status === 'OPEN'"
                class="btn-link"
                type="button"
                @click="handleGapStatus(gap, 'IN_PROGRESS')"
              >
                ▶ 开始处理
              </button>
              <button class="btn-link fix-gap-btn" type="button" @click="handleFixGap(gap)">
                ✍ 一键生成对标修补文章
              </button>
              <button
                v-if="gap.status !== 'DONE' && gap.status !== 'IGNORED'"
                class="btn-link"
                type="button"
                @click="handleGapStatus(gap, 'DONE')"
              >
                ✔ 标记完成
              </button>
              <button
                v-if="gap.status !== 'IGNORED' && gap.status !== 'DONE'"
                class="btn-link muted-link"
                type="button"
                @click="handleGapStatus(gap, 'IGNORED')"
              >
                忽略
              </button>
            </div>
          </div>
          <div v-if="gap.relatedKeywords" class="gap-keywords">
            <span v-for="kw in gap.relatedKeywords.split(',')" :key="kw" class="keyword-tag">{{ kw.trim() }}</span>
          </div>
        </div>
      </div>
    </section>

    <div v-if="showCreateDialog" class="dialog-overlay" @click.self="showCreateDialog = false">
      <div class="dialog-card">
        <h3>添加竞品</h3>
        <div class="form-field">
          <label>竞品名称 *</label>
          <input v-model="form.name" placeholder="如：竞品A" />
        </div>
        <div class="form-field">
          <label>域名</label>
          <input v-model="form.domain" placeholder="如：competitor.com" />
        </div>
        <div class="form-field">
          <label>行业</label>
          <input v-model="form.industry" placeholder="如：SaaS" />
        </div>
        <div class="form-field">
          <label>别名（逗号分隔）</label>
          <input v-model="form.aliases" placeholder="如：竞品A,品牌A" />
        </div>
        <div class="form-field">
          <label>监控关键词（逗号分隔）</label>
          <input v-model="form.keywords" placeholder="如：AI优化,搜索优化" />
        </div>
        <div class="dialog-actions">
          <button class="btn" @click="showCreateDialog = false">取消</button>
          <button class="btn btn-dark" :disabled="creating" @click="handleCreate">
            {{ creating ? '创建中...' : '确认添加' }}
          </button>
        </div>
      </div>
    </div>

    <div v-if="analyzing" class="analyzing-overlay">
      <div class="analyzing-card">
        <div class="spinner"></div>
        <p>AI 正在分析内容差距...</p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { BarChart, RadarChart, LineChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, RadarComponent, LegendComponent } from 'echarts/components'
import AppSkeleton from '@/components/common/AppSkeleton.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import {
  getCompetitorProfiles, createCompetitorProfile, deleteCompetitorProfile,
  getCompetitorContentGaps, getCompetitorBenchmarks, analyzeCompetitorGap,
  getCompetitorOverview, getShareOfVoice, getCompetitorComparison, getCompetitorTrends,
  updateCompetitorGapStatus,
  type CompetitorProfile, type CompetitorContentGap, type CompetitorBenchmark,
  type CompetitorOverview, type ShareOfVoice, type CompetitorComparison, type CompetitorTrend
} from '@/api/competitor'
import { confirmAction, notifyError, notifySuccess } from '@/utils/feedback'

use([CanvasRenderer, BarChart, RadarChart, LineChart, GridComponent, TooltipComponent, RadarComponent, LegendComponent])

const router = useRouter()

function handleFixGap(gap: CompetitorContentGap) {
  // 点击生成修补文章时，先异步标记差距为"处理中"
  if (gap.status === 'OPEN') {
    updateCompetitorGapStatus(gap.id, 'IN_PROGRESS').catch(() => {})
    gap.status = 'IN_PROGRESS'
  }
  router.push({
    path: '/workspace/articles',
    query: {
      topic: gap.topic,
      keywords: gap.relatedKeywords || '',
      prompt: `针对竞品差距话题【${gap.topic}】（竞品：${gap.competitorName}），撰写一篇差异化对比与 GEO 优化文章。AI 改进建议：${gap.aiSuggestion || '请突出我方品牌核心亮点与权威案例。'}`,
      templateId: 'comparison',
      contentType: 'ARTICLE'
    }
  })
}

const profiles = ref<CompetitorProfile[]>([])
const contentGaps = ref<CompetitorContentGap[]>([])
const benchmarks = ref<CompetitorBenchmark[]>([])
const overview = ref<CompetitorOverview | null>(null)
const shareOfVoice = ref<ShareOfVoice | null>(null)
const comparison = ref<CompetitorComparison[]>([])
const trend = ref<CompetitorTrend | null>(null)
const trendMetric = ref('visibility_score')
const showComparisonMatrix = ref(false)
const loading = ref(false)
const creating = ref(false)
const analyzing = ref(false)
const showCreateDialog = ref(false)
const gapStatusFilter = ref('')

const filteredGaps = computed(() => {
  if (!gapStatusFilter.value) return contentGaps.value
  return contentGaps.value.filter(g => g.status === gapStatusFilter.value)
})

const form = ref({ name: '', domain: '', industry: '', aliases: '', keywords: '' })

const highSeverityGaps = computed(() => contentGaps.value.filter(g => g.severity === 'HIGH').length)
const mediumSeverityGaps = computed(() => contentGaps.value.filter(g => g.severity === 'MEDIUM').length)
const lowSeverityGaps = computed(() => contentGaps.value.filter(g => g.severity === 'LOW').length)

const severityRank: Record<string, number> = { HIGH: 0, MEDIUM: 1, LOW: 2 }

// 赶超推荐行动：未完成的差距按严重度排序，形成优先级行动清单
const recommendedActions = computed(() => {
  return [...contentGaps.value]
    .filter(g => g.status !== 'DONE' && g.status !== 'IGNORED')
    .sort((a, b) => (severityRank[a.severity] ?? 9) - (severityRank[b.severity] ?? 9))
    .slice(0, 8)
})

function formatDate(date?: string) {
  if (!date) return '-'
  try {
    const d = new Date(date)
    if (isNaN(d.getTime())) {
      return date.replace('T', ' ').slice(0, 16)
    }
    const year = d.getFullYear()
    const month = String(d.getMonth() + 1).padStart(2, '0')
    const day = String(d.getDate()).padStart(2, '0')
    const hours = String(d.getHours()).padStart(2, '0')
    const minutes = String(d.getMinutes()).padStart(2, '0')
    return `${year}-${month}-${day} ${hours}:${minutes}`
  } catch {
    return date.replace('T', ' ').slice(0, 16)
  }
}

const gapStatusLabels: Record<string, string> = {
  OPEN: '待处理',
  IN_PROGRESS: '处理中',
  CONTENT_GENERATED: '已生成内容',
  DONE: '已完成',
  IGNORED: '已忽略'
}

function gapStatusLabel(status: string) {
  return gapStatusLabels[status?.toUpperCase()] || status || '-'
}

function filterGaps() {
  // 状态筛选为纯前端过滤，无需重新请求
}

async function handleGapStatus(gap: CompetitorContentGap, status: string) {
  try {
    await updateCompetitorGapStatus(gap.id, status)
    gap.status = status
    notifySuccess(`差距已标记为「${gapStatusLabel(status)}」`)
  } catch (error) {
    notifyError(error, '更新差距状态失败')
  }
}

const colors = ['#0f766e', '#f59e0b', '#6366f1', '#ec4899', '#14b8a6', '#8b5cf6', '#f97316', '#06b6d4']

const sovOption = computed(() => {
  if (!shareOfVoice.value || !shareOfVoice.value.competitors.length) return {}
  const items = [
    { name: shareOfVoice.value.brandName || '我的品牌', value: Number(shareOfVoice.value.brandShare ?? 0), itemStyle: { color: '#0f766e' } },
    ...shareOfVoice.value.competitors.map((c, i) => ({
      name: c.name,
      value: Number(c.sharePercentage ?? 0),
      itemStyle: { color: colors[(i + 1) % colors.length] }
    }))
  ].sort((a, b) => b.value - a.value)

  return {
    tooltip: { trigger: 'axis', backgroundColor: '#fff', borderColor: '#e2e8f0', textStyle: { color: '#334155', fontSize: 12 } },
    grid: { top: 8, right: 36, bottom: 0, left: 8, containLabel: true },
    xAxis: {
      type: 'value', max: 100,
      axisLabel: { formatter: '{value}%', color: '#94a3b8', fontSize: 11 },
      splitLine: { lineStyle: { color: '#f1f5f9', type: 'dashed' } }
    },
    yAxis: {
      type: 'category',
      data: items.map(i => i.name).reverse(),
      axisLine: { show: false }, axisTick: { show: false },
      axisLabel: { color: '#475569', fontSize: 12, fontWeight: 'bold', margin: 12 }
    },
    series: [{
      type: 'bar',
      data: items.map(i => ({ ...i, value: i.value })).reverse(),
      barWidth: '55%',
      itemStyle: { borderRadius: [0, 6, 6, 0] },
      label: { show: true, position: 'right', formatter: '{c}%', color: '#475569', fontSize: 12 }
    }]
  }
})

const trendOption = computed(() => {
  if (!trend.value || !trend.value.series.length) return {}
  const metricLabels: Record<string, string> = {
    visibility_score: '可见度分数', brand_mention_rate: '提及率(%)', recommend_rate: '推荐率(%)',
    first_place_rate: '首选率(%)', citation_count: '引用数', source_count: '信源数'
  }
  return {
    tooltip: { trigger: 'axis', backgroundColor: '#fff', borderColor: '#e2e8f0', textStyle: { color: '#334155', fontSize: 12 } },
    legend: { bottom: 0, textStyle: { color: '#64748b', fontSize: 11 } },
    grid: { top: 16, right: 16, bottom: 36, left: 52 },
    xAxis: {
      type: 'category',
      data: trend.value.series[0]?.values.map((_, idx) => {
        const d = new Date(); d.setDate(d.getDate() - (trend.value!.series[0].values.length - idx - 1))
        return `${d.getMonth() + 1}/${d.getDate()}`
      }) ?? [],
      axisLabel: { color: '#94a3b8', fontSize: 10 },
      axisLine: { lineStyle: { color: '#e2e8f0' } }
    },
    yAxis: {
      type: 'value',
      name: metricLabels[trendMetric.value] ?? '值',
      splitLine: { lineStyle: { color: '#f1f5f9', type: 'dashed' } },
      axisLabel: { color: '#94a3b8', fontSize: 11 }
    },
    series: trend.value.series.map(s => ({
      name: s.competitorName,
      type: 'line',
      data: s.values.map(v => v.value),
      lineStyle: { width: 2, color: s.color },
      itemStyle: { color: s.color },
      symbolSize: 4,
      smooth: true
    }))
  }
})

function scoreColor(score: number) {
  if (score >= 70) return '#10b981'
  if (score >= 40) return '#f59e0b'
  return '#ef4444'
}

const barOption = computed(() => {
  const grouped = new Map<string, CompetitorBenchmark>()
  benchmarks.value.forEach(b => { if (!grouped.has(b.competitorName) || b.visibilityScore > grouped.get(b.competitorName)!.visibilityScore) grouped.set(b.competitorName, b) })
  const items = Array.from(grouped.values())
  return {
    tooltip: { trigger: 'axis', backgroundColor: '#fff', borderColor: '#e2e8f0', textStyle: { color: '#334155', fontSize: 12 } },
    grid: { top: 16, right: 16, bottom: 24, left: 44 },
    xAxis: {
      type: 'category',
      data: items.map(b => b.competitorName),
      axisLine: { lineStyle: { color: '#e2e8f0' } },
      axisLabel: { color: '#64748b', fontSize: 11 }
    },
    yAxis: {
      type: 'value',
      max: 100,
      splitLine: { lineStyle: { color: '#f1f5f9', type: 'dashed' } },
      axisLine: { show: false },
      axisLabel: { color: '#94a3b8', fontSize: 11 }
    },
    series: [{
      type: 'bar',
      data: items.map((b, i) => ({ value: b.visibilityScore, itemStyle: { color: colors[i % colors.length], borderRadius: [6, 6, 0, 0] } })),
      barWidth: '40%',
      label: { show: true, position: 'top', color: '#475569', fontSize: 12, fontWeight: 'bold' }
    }]
  }
})

const radarOption = computed(() => {
  const grouped = new Map<string, CompetitorBenchmark>()
  benchmarks.value.forEach(b => { if (!grouped.has(b.competitorName) || b.visibilityScore > grouped.get(b.competitorName)!.visibilityScore) grouped.set(b.competitorName, b) })
  const items = Array.from(grouped.values())
  const maxMention = 100
  const maxRecommend = 100
  const maxFirst = 100
  const maxCitation = Math.max(...items.map(b => b.citationCount), 10)
  return {
    tooltip: { trigger: 'item', backgroundColor: '#fff', borderColor: '#e2e8f0', textStyle: { color: '#334155', fontSize: 12 } },
    legend: { bottom: 0, textStyle: { color: '#64748b', fontSize: 11 } },
    radar: {
      indicator: [
        { name: '可见度', max: 100 },
        { name: '提及率', max: maxMention },
        { name: '推荐率', max: maxRecommend },
        { name: '首选率', max: maxFirst },
        { name: '引用数', max: maxCitation }
      ],
      radius: '58%',
      center: ['50%', '46%'],
      splitNumber: 4,
      axisName: { color: '#64748b', fontSize: 11 },
      splitLine: { lineStyle: { color: '#f1f5f9' } },
      splitArea: { areaStyle: { color: ['rgba(15,118,110,0.02)', 'rgba(15,118,110,0.04)'] } },
      axisLine: { lineStyle: { color: '#e2e8f0' } }
    },
    series: [{
      type: 'radar',
      data: items.map((b, i) => ({
        value: [
          b.visibilityScore,
          b.brandMentionRate * 100,
          b.recommendRate * 100,
          b.firstPlaceRate * 100,
          b.citationCount
        ],
        name: b.competitorName,
        lineStyle: { width: 2, color: colors[i % colors.length] },
        itemStyle: { color: colors[i % colors.length] },
        areaStyle: { color: colors[i % colors.length], opacity: 0.1 }
      }))
    }]
  }
})

async function loadData() {
  loading.value = true
  try {
    const [p, g, b, ov, sov] = await Promise.all([
      getCompetitorProfiles(),
      getCompetitorContentGaps(),
      getCompetitorBenchmarks(),
      getCompetitorOverview(30).catch(() => null),
      getShareOfVoice().catch(() => null)
    ])
    profiles.value = p
    contentGaps.value = g
    benchmarks.value = b
    overview.value = ov
    shareOfVoice.value = sov
    if (p.length > 0) {
      const [cmp, td] = await Promise.all([
        getCompetitorComparison().catch(() => [] as CompetitorComparison[]),
        getCompetitorTrends(30, trendMetric.value).catch(() => null)
      ])
      comparison.value = cmp
      trend.value = td
    }
  } catch (error) {
    notifyError(error, '竞品分析数据加载失败')
  }
  loading.value = false
}

async function loadTrend() {
  try {
    trend.value = await getCompetitorTrends(30, trendMetric.value)
  } catch (error) {
    notifyError(error, '趋势数据加载失败')
  }
}

onMounted(loadData)

async function handleCreate() {
  if (!form.value.name) return
  creating.value = true
  try {
    await createCompetitorProfile({
      name: form.value.name,
      domain: form.value.domain,
      industry: form.value.industry,
      aliases: form.value.aliases ? form.value.aliases.split(',').map(s => s.trim()) : [],
      keywords: form.value.keywords ? form.value.keywords.split(',').map(s => s.trim()) : []
    })
    showCreateDialog.value = false
    form.value = { name: '', domain: '', industry: '', aliases: '', keywords: '' }
    await loadData()
    notifySuccess('竞品已添加')
  } catch (error) {
    notifyError(error, '添加竞品失败')
  }
  creating.value = false
}

async function handleDelete(id: number) {
  const profile = profiles.value.find((item) => item.id === id)
  const confirmed = await confirmAction(
    `确定要删除竞品「${profile?.name || '该竞品'}」吗？删除后无法恢复。`,
    { title: '删除竞品', confirmButtonText: '删除', tone: 'error' }
  )
  if (!confirmed) return

  try {
    await deleteCompetitorProfile(id)
    await loadData()
    notifySuccess('竞品已删除')
  } catch (error) {
    notifyError(error, '删除竞品失败')
  }
}

async function handleAnalyze(competitorId: number, _name: string) {
  analyzing.value = true
  try {
    await analyzeCompetitorGap(competitorId)
    await loadData()
    notifySuccess('竞品缺口分析已完成')
  } catch (error) {
    notifyError(error, '竞品缺口分析失败')
  }
  analyzing.value = false
}
</script>

<style scoped>
.metric-cards { display: flex; gap: 16px; margin-bottom: 20px; }
.metric-card { flex: 1; padding: 20px; border-radius: 16px; background: #fff; }
.metric-card small { display: block; color: #64748b; font-size: 13px; margin-bottom: 6px; }
.metric-card b { font-size: 28px; color: #0f172a; }

.charts-row { display: grid; grid-template-columns: 1fr 1fr; gap: 18px; margin-bottom: 18px; }
@media (max-width: 1024px) { .charts-row { grid-template-columns: 1fr; } }
.chart-panel { padding: 20px; border-radius: 16px; background: #fff; }
.chart-panel .panel-head { margin-bottom: 12px; }
.chart-panel .panel-head h3 { font-size: 16px; margin: 0; }
.chart-panel .panel-head p { font-size: 12px; color: #64748b; margin: 4px 0 0; }

.data-table { width: 100%; border-collapse: collapse; }
.data-table th, .data-table td { padding: 12px 16px; text-align: left; border-bottom: 1px solid #f0f2f0; }
.data-table th { font-size: 12px; color: #64748b; font-weight: 700; text-transform: uppercase; }
.data-table td { font-size: 14px; color: #334155; }

.status-tag { font-size: 12px; padding: 2px 10px; border-radius: 999px; background: #f1f5f9; color: #64748b; }
.status-tag.active { background: #dcfce7; color: #166534; }

.metric-card.accent-danger { background: #fef2f2; }
.metric-card.accent-warning { background: #fef9c3; }

.btn-link { border: none; background: none; color: #29a78f; cursor: pointer; font-size: 13px; margin-right: 12px; }
.btn-link.danger { color: #dc2626; }

.gap-list { display: flex; flex-direction: column; gap: 12px; }
.gap-item { padding: 16px; border-radius: 12px; background: #f8faf9; }
.gap-head { display: flex; align-items: center; gap: 10px; margin-bottom: 8px; }
.gap-head b { font-size: 14px; }
.gap-head small { color: #64748b; margin-left: auto; }
.gap-item p { font-size: 13px; color: #475569; margin: 0; line-height: 1.6; }

.severity-tag { font-size: 11px; padding: 2px 8px; border-radius: 4px; font-weight: 700; }
.severity-tag.high { background: #fef2f2; color: #dc2626; }
.severity-tag.medium { background: #fef9c3; color: #a16207; }
.severity-tag.low { background: #f0fdf4; color: #166534; }

.gap-keywords { display: flex; gap: 6px; flex-wrap: wrap; margin-top: 8px; }
.keyword-tag { font-size: 11px; padding: 2px 8px; border-radius: 4px; background: #e0f2fe; color: #0369a1; }

.gap-meta { display: flex; gap: 12px; margin-top: 6px; align-items: center; flex-wrap: wrap; }
.gap-meta span { font-size: 11px; color: #94a3b8; }
.gap-actions { display: flex; gap: 4px; margin-left: auto; flex-wrap: wrap; }
.muted-link { color: #94a3b8 !important; }

.gap-status { font-weight: 800; }
.st-open { background: #fef9c3; color: #a16207; }
.st-in_progress { background: #eff6ff; color: #2563eb; }
.st-content_generated { background: #f3e8ff; color: #7e22ce; }
.st-done { background: #ecfdf5; color: #047857; }
.st-ignored { background: #f1f5f9; color: #64748b; }

.action-list { display: flex; flex-direction: column; gap: 10px; }
.action-item {
  display: flex;
  gap: 14px;
  align-items: flex-start;
  padding: 14px 16px;
  border-radius: 12px;
  background: #f8fafc;
  border: 1px solid #eef2f7;
}
.action-index {
  flex-shrink: 0;
  width: 26px;
  height: 26px;
  border-radius: 50%;
  background: linear-gradient(135deg, #0f766e, #14b8a6);
  color: #fff;
  font-size: 12px;
  font-weight: 900;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-top: 2px;
}
.action-body { flex: 1; min-width: 0; }
.action-head { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-bottom: 6px; }
.action-head b { font-size: 14px; }
.action-competitor { color: #94a3b8; font-size: 11px; margin-left: auto; }
.action-body p { font-size: 12px; color: #475569; margin: 0 0 8px; line-height: 1.6; }

.dialog-overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.3); display: flex; align-items: center; justify-content: center; z-index: 100; }
.dialog-card { width: 480px; padding: 28px; border-radius: 20px; background: #fff; }
.dialog-card h3 { margin: 0 0 20px; }
.form-field { margin-bottom: 14px; }
.form-field label { display: block; font-size: 13px; font-weight: 600; margin-bottom: 6px; color: #334155; }
.form-field input { width: 100%; padding: 10px 12px; border: 1px solid #e2e8f0; border-radius: 10px; font-size: 14px; box-sizing: border-box; }
.dialog-actions { display: flex; gap: 10px; justify-content: flex-end; margin-top: 20px; }

.analyzing-overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.3); display: flex; align-items: center; justify-content: center; z-index: 100; }
.analyzing-card { padding: 32px; border-radius: 16px; background: #fff; text-align: center; }
.spinner { width: 36px; height: 36px; border: 3px solid #e2e8f0; border-top-color: #29a78f; border-radius: 50%; animation: spin 0.8s linear infinite; margin: 0 auto 16px; }
@keyframes spin { to { transform: rotate(360deg); } }

.loading, .empty { padding: 24px; text-align: center; color: #6d7f7b; }

/* ===== New Components ===== */
.metric-select {
  padding: 6px 12px;
  border: 1px solid #d1d5db;
  border-radius: 8px;
  font-size: 13px;
  color: #334155;
  background: #fff;
  cursor: pointer;
}

.comparison-table td { font-size: 13px; }
.comparison-table th { white-space: nowrap; }
.table-wrap { overflow-x: auto; }

.loading, .empty { padding: 24px; text-align: center; color: #6d7f7b; }
.score-bar {
  position: relative;
  height: 24px;
  background: #f1f5f9;
  border-radius: 12px;
  overflow: hidden;
  min-width: 80px;
}
.score-fill {
  height: 100%;
  border-radius: 12px;
  transition: width 0.4s ease;
}
.score-bar span {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  font-size: 11px;
  font-weight: 700;
  color: #1e293b;
}
</style>
