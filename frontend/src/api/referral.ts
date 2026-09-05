import request, { type ApiResponse } from './request'

export interface ReferralTotals {
  sessions: number
  aiSessions: number
  pageviews: number
  conversions: number
  conversionRate: number
  conversionValue: number
}

export interface ReferralImpact {
  aiConversionRate: number
  allConversionRate: number
  aiConversionValue: number
  allConversionValue: number
  aiAvgValuePerConversion: number
  allAvgValuePerConversion: number
  aiConversionShare: number
}

export interface ReferralPlatformItem {
  code: string
  name: string
  ai: boolean
  sessions: number
  pageviews: number
  conversions: number
  conversionValue: number
  conversionRate: number
  share: number
}

export interface ReferralTrendPoint {
  date: string
  pageviews: number
  conversions: number
  sessions: number
  conversionValue: number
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
  impact: ReferralImpact | null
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
  conversionValue: number
  platformCode: string
  platformName: string
  conversionRate: number
}

export interface AttributionChannelItem {
  channel: string
  sessions: number
  conversions: number
  conversionValue: number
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
  channels: AttributionChannelItem[]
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

/** 站点验证结果：lastEventAt 非空表示已检测到接入事件 */
export interface SiteVerifyResponse {
  id: number
  domain: string
  status: string
  installed: boolean
  lastEventAt: string | null
  lastEventType: string | null
}

/** 立即验证：探测官网是否已产生归因事件，返回最新状态 */
export async function verifyAttributionSite(id: number): Promise<SiteVerifyResponse> {
  const response = await request.post<ApiResponse<SiteVerifyResponse>>(`/referral/sites/${id}/verify`)
  return response.data.data
}

// ─── 摘要订阅（日报/周报） ─────────────────────────────

export interface ReferralDigestSetting {
  enabled: boolean
  frequency: 'DAILY' | 'WEEKLY'
  email: string | null
}

export interface ReferralDigestUpdateRequest {
  enabled: boolean
  frequency: 'DAILY' | 'WEEKLY'
  email: string | null
}

/** 读取 AI 流量归因摘要订阅设置 */
export async function getReferralDigestSetting(): Promise<ReferralDigestSetting> {
  const response = await request.get<ApiResponse<ReferralDigestSetting>>('/referral/digest-setting')
  return response.data.data
}

/** 更新 AI 流量归因摘要订阅设置 */
export async function updateReferralDigestSetting(payload: ReferralDigestUpdateRequest): Promise<ReferralDigestSetting> {
  const response = await request.put<ApiResponse<ReferralDigestSetting>>('/referral/digest-setting', payload)
  return response.data.data
}

/** 发送测试摘要邮件 */
export async function sendReferralDigestTest(): Promise<void> {
  await request.post<ApiResponse<void>>('/referral/digest/send-test')
}
