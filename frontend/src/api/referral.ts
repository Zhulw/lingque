import request, { type ApiResponse } from './request'

export interface ReferralTotals {
  sessions: number
  aiSessions: number
  pageviews: number
  conversions: number
  conversionRate: number
  conversionValue: number
}

export interface ReferralPlatformItem {
  code: string
  name: string
  ai: boolean
  sessions: number
  pageviews: number
  conversions: number
  conversionRate: number
  share: number
}

export interface ReferralTrendPoint {
  date: string
  pageviews: number
  conversions: number
  sessions: number
}

export interface ReferralArticleItem {
  articleId: string
  title: string
  sessions: number
  pageviews: number
  conversions: number
}

export interface ReferralOverview {
  totals: ReferralTotals
  platforms: ReferralPlatformItem[]
  trend: ReferralTrendPoint[]
  topArticles: ReferralArticleItem[]
}

/** AI Referral 总览：AI 引用带来的会话/浏览/转化与落地页分布 */
export async function getReferralOverview(days = 30): Promise<ReferralOverview> {
  const response = await request.get<ApiResponse<ReferralOverview>>('/referral/overview', {
    params: { days }
  })
  return response.data.data
}

export interface ReferralTrackPayload {
  articleId: string
  sessionId: string
  referer: string
  pagePath: string
  eventType: 'pageview' | 'conversion'
  eventName?: string
  source?: string
  /** Stable client-side ID used to deduplicate retries. */
  eventId?: string
  eventValue?: number
  currency?: string
  orderId?: string
}

/** 公开埋点上报（不依赖登录态），失败静默不影响页面 */
export async function trackReferral(payload: ReferralTrackPayload): Promise<void> {
  try {
    await request.post('/public/analytics/referral/beacon', payload, { timeout: 8000 })
  } catch {
    // 埋点失败不影响用户体验
  }
}

// ─── 归因报表 ─────────────────────────────────────────

export interface AttributionFunnel {
  aiSessions: number
  aiPageviews: number
  aiConversions: number
  aiConversionRate: number
  allSessions: number
  allPageviews: number
  allConversions: number
  allConversionRate: number
}

export interface AttributionKeywordItem {
  keyword: string
  aiSessions: number
  sessions: number
  pageviews: number
  conversions: number
  conversionRate: number
}

export interface ConversionEventItem {
  id: string
  platformCode: string
  platformName: string
  ai: boolean
  articleId: string | null
  articleTitle: string
  eventName: string
  eventValue: number
  currency: string
  orderId: string
  entryPath: string
  occurredAt: string
}

export interface ReferralAttribution {
  funnel: AttributionFunnel
  keywords: AttributionKeywordItem[]
  conversions: ConversionEventItem[]
}

/** 归因报表：转化漏斗 + 关键词归因 + 转化明细 */
export async function getReferralAttribution(days = 30): Promise<ReferralAttribution> {
  const response = await request.get<ApiResponse<ReferralAttribution>>('/referral/attribution', {
    params: { days }
  })
  return response.data.data
}

export interface AttributionSite {
  id: number
  domain: string
  siteKey: string
  status: 'pending' | 'active'
  installed: boolean
  lastEventAt: string | null
  lastEventType: string | null
  snippet: string
}

export async function listAttributionSites(): Promise<AttributionSite[]> {
  const response = await request.get<ApiResponse<AttributionSite[]>>('/referral/sites')
  return response.data.data || []
}

export async function createAttributionSite(domain: string): Promise<AttributionSite> {
  const response = await request.post<ApiResponse<AttributionSite>>('/referral/sites', { domain })
  return response.data.data
}

export async function deleteAttributionSite(id: number): Promise<void> {
  await request.delete(`/referral/sites/${id}`)
}
