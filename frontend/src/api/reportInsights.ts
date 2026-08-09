import request, { type ApiResponse } from './request'

export interface SentimentItem {
  answerId: string
  provider: string | null
  question: string | null
  sentiment: string
  score: number
  excerpt: string | null
}

export interface SentimentOverview {
  runId: string
  total: number
  positive: number
  neutral: number
  negative: number
  positiveRate: number
  negativeRate: number
  analyzed: boolean
  items: SentimentItem[]
}

export interface DigestPreview {
  brandName: string
  period: string
  visibilityScore: string
  scoreChange: string
  mentionCount: number
  recommendCount: number
  newRecommendations: number
  publishedArticles: number
  referralConversions: number
  warningCount: number
  quotaStatus: string
  highlights: string
}

/** 品牌情绪总览；runId 为空时取最近一次已完成的检测任务 */
export async function getSentimentOverview(runId?: string | number): Promise<SentimentOverview> {
  const response = await request.get<ApiResponse<SentimentOverview>>('/report/insights/sentiment', {
    params: runId ? { runId } : {}
  })
  return response.data.data
}

/** 触发品牌情绪分析 */
export async function analyzeSentiment(runId?: string | number): Promise<SentimentOverview> {
  const response = await request.post<ApiResponse<SentimentOverview>>('/report/insights/sentiment/analyze', null, {
    params: runId ? { runId } : {}
  })
  return response.data.data
}

/** 每周摘要预览 */
export async function getDigestPreview(): Promise<DigestPreview> {
  const response = await request.get<ApiResponse<DigestPreview>>('/report/insights/digest/preview')
  return response.data.data
}
