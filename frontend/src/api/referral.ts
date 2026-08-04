import request, { type ApiResponse } from './request'

export interface ReferralTotals {
  sessions: number
  aiSessions: number
  pageviews: number
  conversions: number
  conversionRate: number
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
}

/** 公开埋点上报（不依赖登录态），失败静默不影响页面 */
export async function trackReferral(payload: ReferralTrackPayload): Promise<void> {
  try {
    await request.post('/public/analytics/referral/beacon', payload, { timeout: 8000 })
  } catch {
    // 埋点失败不影响用户体验
  }
}
