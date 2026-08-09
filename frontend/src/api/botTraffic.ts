import request, { type ApiResponse } from './request'

export interface BotTrafficTotals {
  totalVisits: number
  aiBotVisits: number
  conversions: number
  conversionRate: number
}

export interface BotTrafficBotItem {
  name: string
  label: string
  category: string
  ai: boolean
  visits: number
  conversions: number
  conversionRate: number
  share: number
}

export interface BotTrafficCategoryItem {
  category: string
  label: string
  visits: number
}

export interface BotTrafficTrendPoint {
  day: string
  visits: number
  conversions: number
}

export interface BotTrafficPageStat {
  pageId: string
  title: string
  url: string
  visits: number
  conversions: number
}

export interface BotTrafficOverview {
  totals: BotTrafficTotals
  bots: BotTrafficBotItem[]
  trend: BotTrafficTrendPoint[]
  pages: BotTrafficPageStat[]
  categories: BotTrafficCategoryItem[]
}

export interface SitePage {
  id: string
  title: string
  url: string
  urlPath: string
  isConversion: boolean
  isActive: boolean
  visitCount: number
  conversionCount: number
  createdAt: string
}

export interface SitePageInput {
  title: string
  url: string
  isConversion?: boolean
  isActive?: boolean
}

/** Bot 流量总览：AI Bot 访问识别、趋势与转化归因 */
export async function getBotTrafficOverview(days = 30): Promise<BotTrafficOverview> {
  const response = await request.get<ApiResponse<BotTrafficOverview>>('/bot-traffic/overview', {
    params: { days }
  })
  return response.data.data
}

export async function getBotTrafficPages(): Promise<SitePage[]> {
  const response = await request.get<ApiResponse<SitePage[]>>('/bot-traffic/pages')
  return response.data.data
}

export async function createBotTrafficPage(data: SitePageInput): Promise<SitePage> {
  const response = await request.post<ApiResponse<SitePage>>('/bot-traffic/pages', data)
  return response.data.data
}

export async function updateBotTrafficPage(id: string, data: Partial<SitePageInput>): Promise<SitePage> {
  const response = await request.put<ApiResponse<SitePage>>(`/bot-traffic/pages/${id}`, data)
  return response.data.data
}

export async function deleteBotTrafficPage(id: string): Promise<void> {
  await request.delete(`/bot-traffic/pages/${id}`)
}

/** 公开埋点上报（不依赖登录态），失败静默不影响页面 */
export async function trackBotTraffic(payload: {
  url: string
  path?: string
  referer?: string
  eventType?: 'pageview' | 'conversion'
  statusCode?: number
}): Promise<void> {
  try {
    await request.post('/public/analytics/bot-traffic/beacon', payload, { timeout: 8000 })
  } catch {
    // 埋点失败不影响用户体验
  }
}
