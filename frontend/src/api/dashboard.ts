import request, { type ApiResponse } from './request'

export interface DashboardMetricData {
  mentionRate: number | null
  recommendRate: number | null
  brandMentionCount: number | null
  articleCount: number
  mediaCount: number
  keywordCount: number
  taskCount: number
  completedTaskCount: number
  growthRate: number | null
  competitorCount: number
  activeAlertCount: number
  contentHealthAvgScore: number
  crossBorderLocaleCount: number
}

export interface DashboardTrendData {
  dates: string[]
  mentionRates: Array<number | null>
  recommendRates: Array<number | null>
}

export interface DashboardPlatformItem {
  name: string
  icon: string
  mentionRate: number
  recommendRate: number
  recordedAt: string
}

export interface DashboardPublicationItem {
  id: string | number
  title: string
  platform: string
  time: string
  status: string
  statusClass: 'success' | 'warning' | 'danger' | 'neutral'
}

export interface DashboardOverview {
  metrics: DashboardMetricData
  trends: DashboardTrendData
  platforms: DashboardPlatformItem[]
  latestPublications: DashboardPublicationItem[]
  monitoringTotal: number
  hasMonitoringData: boolean
}

export interface DashboardStats {
  articleCount: number
  mediaCount: number
  keywordCount: number
  taskCount: number
  completedTaskCount: number
  mentionRate: number
  recommendRate: number
  growthRate: number
}

type RawVisibilityRun = {
  id?: string | number
  status?: string
  brandMentionRate?: number | string | null
  recommendRate?: number | string | null
  completedJobs?: number | string | null
  completedAt?: string
  createdAt?: string
}

type RawVisibilityReport = {
  overview?: {
    completedAt?: string
    createdAt?: string
  }
  responses?: Array<{
    provider?: string
    status?: string
    brandMentioned?: boolean
    recommended?: boolean
  }>
}

const EMPTY_METRICS: DashboardMetricData = {
  mentionRate: null,
  recommendRate: null,
  brandMentionCount: null,
  articleCount: 0,
  mediaCount: 0,
  keywordCount: 0,
  taskCount: 0,
  completedTaskCount: 0,
  growthRate: null,
  competitorCount: 0,
  activeAlertCount: 0,
  contentHealthAvgScore: 0,
  crossBorderLocaleCount: 0
}

function toFiniteNumber(value: unknown, fallback = 0) {
  const number = Number(value)
  return Number.isFinite(number) ? number : fallback
}

function toNullableNumber(value: unknown) {
  if (value === null || value === undefined || value === '') return null
  const number = Number(value)
  return Number.isFinite(number) ? number : null
}

function unwrapRecords(payload: unknown): any[] {
  if (Array.isArray(payload)) return payload
  if (!payload || typeof payload !== 'object') return []

  const data = payload as Record<string, unknown>
  for (const key of ['records', 'list', 'items']) {
    if (Array.isArray(data[key])) return data[key] as any[]
  }

  return []
}

function dateKey(value?: string) {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  return [
    date.getFullYear(),
    String(date.getMonth() + 1).padStart(2, '0'),
    String(date.getDate()).padStart(2, '0')
  ].join('-')
}

function formatDateLabel(date: Date) {
  return `${date.getMonth() + 1}/${date.getDate()}`
}

function toPercentPoints(value: unknown) {
  const ratio = toNullableNumber(value)
  return ratio === null ? null : Number((ratio * 100).toFixed(2))
}

function buildTrend(records: RawVisibilityRun[], days = 90): DashboardTrendData {
  const grouped = new Map<string, { mention: number[]; recommend: number[] }>()

  records.forEach((record) => {
    const key = dateKey(record.completedAt || record.createdAt)
    if (!key) return

    const bucket = grouped.get(key) || { mention: [], recommend: [] }
    const mention = toPercentPoints(record.brandMentionRate)
    const recommend = toPercentPoints(record.recommendRate)

    if (mention !== null) bucket.mention.push(mention)
    if (recommend !== null) bucket.recommend.push(recommend)
    grouped.set(key, bucket)
  })

  const dates: string[] = []
  const mentionRates: Array<number | null> = []
  const recommendRates: Array<number | null> = []
  const today = new Date()

  for (let offset = days - 1; offset >= 0; offset -= 1) {
    const date = new Date(today)
    date.setHours(0, 0, 0, 0)
    date.setDate(date.getDate() - offset)

    const key = dateKey(date.toISOString())
    const bucket = grouped.get(key)
    const average = (values: number[]) => {
      if (!values.length) return null
      return Number((values.reduce((sum, value) => sum + value, 0) / values.length).toFixed(1))
    }

    dates.push(formatDateLabel(date))
    mentionRates.push(average(bucket?.mention || []))
    recommendRates.push(average(bucket?.recommend || []))
  }

  return { dates, mentionRates, recommendRates }
}

function buildPlatforms(report?: RawVisibilityReport): DashboardPlatformItem[] {
  const grouped = new Map<string, { total: number; mentioned: number; recommended: number }>()

  ;(report?.responses || [])
    .filter((response) => String(response.status || '').toLowerCase() === 'success')
    .forEach((response) => {
      const provider = response.provider?.trim()
      if (!provider) return
      const item = grouped.get(provider) || { total: 0, mentioned: 0, recommended: 0 }
      item.total += 1
      if (response.brandMentioned) item.mentioned += 1
      if (response.recommended) item.recommended += 1
      grouped.set(provider, item)
    })

  const providerNames: Record<string, string> = {
    deepseek: 'DeepSeek',
    doubao: '豆包',
    qwen: '通义千问',
    kimi: 'Kimi',
    baidu: '文心一言',
    hunyuan: '腾讯混元'
  }
  const recordedAt = report?.overview?.completedAt || report?.overview?.createdAt || ''

  return Array.from(grouped.entries())
    .map(([provider, item]) => ({
      name: providerNames[provider.toLowerCase()] || provider,
      icon: (providerNames[provider.toLowerCase()] || provider).slice(0, 1).toUpperCase(),
      mentionRate: item.total ? Number(((item.mentioned / item.total) * 100).toFixed(1)) : 0,
      recommendRate: item.total ? Number(((item.recommended / item.total) * 100).toFixed(1)) : 0,
      recordedAt
    }))
    .sort((a, b) => b.recommendRate - a.recommendRate)
    .slice(0, 6)
}

function articleStatus(item: Record<string, any>) {
  const value = String(item.publishStatus || item.reviewStatus || item.status || '').toUpperCase()

  if (value === 'PUBLISHED' || value === 'COMPLETED' || value === 'SUCCESS') {
    return { text: '已发布', className: 'success' as const }
  }
  if (value === 'IN_REVIEW' || value === 'PENDING' || value === 'REVIEWING') {
    return { text: '审核中', className: 'warning' as const }
  }
  if (value === 'REJECTED' || value === 'FAILED') {
    return { text: '需修改', className: 'danger' as const }
  }
  if (value === 'APPROVED' || value === 'READY') {
    return { text: '待发布', className: 'warning' as const }
  }

  return { text: '草稿', className: 'neutral' as const }
}

function formatActivityTime(value?: string) {
  if (!value) return '时间未知'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '时间未知'
  return `${date.getMonth() + 1}月${date.getDate()}日 ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
}

function buildPublications(payload: unknown): DashboardPublicationItem[] {
  return unwrapRecords(payload)
    .slice()
    .sort((a, b) => {
      const right = new Date(b.createdAt || b.updatedAt || 0).getTime()
      const left = new Date(a.createdAt || a.updatedAt || 0).getTime()
      return right - left
    })
    .slice(0, 5)
    .map((item) => {
      const status = articleStatus(item)
      return {
        id: item.id,
        title: item.title || '未命名内容',
        platform: item.sourceType === 'AI_GENERATION' ? 'AI 生成内容' : '内容资产',
        time: formatActivityTime(item.updatedAt || item.createdAt),
        status: status.text,
        statusClass: status.className
      }
    })
}

export function getDefaultDashboardOverview(): DashboardOverview {
  return {
    metrics: { ...EMPTY_METRICS },
    trends: buildTrend([]),
    platforms: [],
    latestPublications: [],
    monitoringTotal: 0,
    hasMonitoringData: false
  }
}

export async function getDashboardOverview(): Promise<DashboardOverview> {
  const [statsResult, visibilityResult, articlesResult] = await Promise.allSettled([
    request.get<ApiResponse<Record<string, unknown>>>('/dashboard/stats'),
    request.get<ApiResponse<Record<string, unknown>>>('/visibility/runs', {
      params: { pageNo: 1, pageSize: 500 }
    }),
    request.get<ApiResponse<unknown>>('/content/articles')
  ])

  const overview = getDefaultDashboardOverview()

  if (statsResult.status === 'fulfilled') {
    const stats = statsResult.value.data.data || {}
    overview.metrics = {
      mentionRate: toNullableNumber(stats.mentionRate),
      recommendRate: toNullableNumber(stats.recommendRate),
      brandMentionCount: toNullableNumber(stats.totalMentions),
      articleCount: toFiniteNumber(stats.articleCount),
      mediaCount: toFiniteNumber(stats.mediaCount),
      keywordCount: toFiniteNumber(stats.keywordCount),
      taskCount: toFiniteNumber(stats.taskCount),
      completedTaskCount: toFiniteNumber(stats.completedTaskCount),
      growthRate: toNullableNumber(stats.growthRate),
      competitorCount: toFiniteNumber(stats.competitorCount),
      activeAlertCount: toFiniteNumber(stats.activeAlertCount),
      contentHealthAvgScore: toFiniteNumber(stats.contentHealthAvgScore),
      crossBorderLocaleCount: toFiniteNumber(stats.crossBorderLocaleCount)
    }
  }

  if (visibilityResult.status === 'fulfilled') {
    const page = visibilityResult.value.data.data || {}
    const records = (unwrapRecords(page) as RawVisibilityRun[])
      .filter((record) => ['completed', 'partial_failed'].includes(String(record.status).toLowerCase()))
    overview.monitoringTotal = records.length
    overview.hasMonitoringData = records.length > 0
    overview.trends = buildTrend(records)

    if (!overview.hasMonitoringData) {
      overview.metrics.mentionRate = null
      overview.metrics.recommendRate = null
      overview.metrics.brandMentionCount = null
      overview.metrics.growthRate = null
    } else {
      const latestRun = records[0]
      if (latestRun?.id != null) {
        try {
          const reportResult = await request.get<ApiResponse<RawVisibilityReport>>(
            `/visibility/runs/${latestRun.id}/report`
          )
          overview.platforms = buildPlatforms(reportResult.data.data)
        } catch (error) {
          console.warn('Latest visibility report unavailable:', error)
          overview.platforms = []
        }
      }
    }
  }

  if (articlesResult.status === 'fulfilled') {
    overview.latestPublications = buildPublications(articlesResult.value.data.data)
  }

  return overview
}

export async function getDashboardStats(): Promise<DashboardStats> {
  const overview = await getDashboardOverview()
  return {
    articleCount: overview.metrics.articleCount,
    mediaCount: overview.metrics.mediaCount,
    keywordCount: overview.metrics.keywordCount,
    taskCount: overview.metrics.taskCount,
    completedTaskCount: overview.metrics.completedTaskCount,
    mentionRate: overview.metrics.mentionRate || 0,
    recommendRate: overview.metrics.recommendRate || 0,
    growthRate: overview.metrics.growthRate || 0
  }
}
