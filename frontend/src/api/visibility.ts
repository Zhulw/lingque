import request, { type ApiResponse } from './request'

export interface PageResult<T> {
  records: T[]
  total: number
  size: number
  current: number
  pages?: number
}

export interface VisibilityRun {
  id: string
  tenantId: string
  name: string
  brandName: string
  brandId?: number
  industry?: string
  region?: string
  status: string
  totalJobs: number
  completedJobs: number
  failedJobs: number
  brandMentionRate?: number
  recommendRate?: number
  visibilityScore?: number
  createdAt: string
  startedAt?: string
  completedAt?: string
}

export interface VisibilityRunCreateRequest {
  name: string
  brandName: string
  brandId?: number
  brandAliases: string[]
  brandDomain?: string
  industry?: string
  targetCustomer?: string
  region?: string
  keywords: string[]
  competitors: string[]
  providers: string[]
  prompts: string[]
}

/** 分群统计项：按地区或模型角色聚合的单条结果 */
export interface BreakdownItem {
  dimension: string
  label: string
  answerCount: number
  mentionedCount: number
  recommendedCount: number
  firstPlaceCount: number
  mentionRate: number
  recommendRate: number
  avgScore: number
}

export interface VisibilityRunReport {
  overview: {
    id: string
    name: string
    brandName: string
    industry?: string
    region?: string
    status: string
    totalJobs: number
    completedJobs: number
    failedJobs: number
    brandMentionRate?: number
    recommendRate?: number
    firstPlaceRate?: number
    competitorPressureRate?: number
    sourceCoverageRate?: number
    modelCoverageRate?: number
    visibilityScore?: number
    topCompetitor?: string
    createdAt: string
    startedAt?: string
    completedAt?: string
  }
  responses: VisibilityResponseItem[]
  competitorMentions: CompetitorMentionItem[]
  apiUsages: ApiUsageItem[]
  citations: CitationAnalysis
  riskQuestions: RiskQuestionItem[]
  recommendations: RecommendationItem[]
  regionBreakdown?: BreakdownItem[]
  modelBreakdown?: BreakdownItem[]
}

export interface VisibilityResponseItem {
  id: string
  jobId: string
  promptId: string
  provider: string
  model: string
  question: string
  answer: string
  brandMentioned: boolean
  recommended: boolean
  mentionCount: number
  rankPosition?: number
  brandFirstPosition?: number
  visibilityScore?: number
  summary?: string
  answerLength?: number
  durationMs?: number
  status: string
  errorMessage?: string
  createdAt: string
}

export interface CompetitorMentionItem {
  id: string
  responseId: string
  competitorName: string
  mentionCount: number
  firstPosition?: number
  beforeBrand: boolean
  createdAt: string
}

export interface ApiUsageItem {
  id: string
  responseId: string
  provider: string
  model: string
  promptTokens?: number
  completionTokens?: number
  totalTokens?: number
  estimatedCost?: number
  createdAt: string
}

export interface VisibilityTrendPoint {
  runId: string
  runName: string
  completedAt?: string
  visibilityScore?: number
  totalCitations: number
  ownedCitations: number
  ownedCitationShare: number
  citedAnswerRate: number
  uniqueDomains: number
}

export interface VisibilityTrend {
  points: VisibilityTrendPoint[]
  visibilityDelta?: number
  ownedCitationShareDelta?: number
  domainDelta: number
}

export interface CitationAnalysis {
  totalCitations: number
  uniqueDomains: number
  ownedCitations: number
  ownedCitationRate: number
  responsesWithCitations: number
  responseCitationRate: number
  domains: SourceDomainItem[]
  urls: SourceUrlItem[]
  platforms: PlatformCitationItem[]
}

export interface SourceDomainItem {
  domain: string
  citationCount: number
  responseCount: number
  owned: boolean
  citationShare: number
}

export interface SourceUrlItem {
  url: string
  domain: string
  citationCount: number
  responseCount: number
  owned: boolean
}

export interface PlatformCitationItem {
  provider: string
  answerCount: number
  citedAnswerCount: number
  ownedCitedAnswerCount: number
  citationCount: number
  citationRate: number
}

export interface RiskQuestionItem {
  responseId: string
  question: string
  provider: string
  model: string
  riskType: string
  reason: string
  visibilityScore?: number
}

export interface RecommendationItem {
  type: string
  severity: string
  title: string
  content: string
}

export const providerOptions = [
  { code: 'deepseek', name: 'DeepSeek', enabled: true },
  { code: 'doubao', name: '豆包', enabled: true },
  { code: 'qwen', name: '通义千问', enabled: true },
  { code: 'kimi', name: 'Kimi', enabled: false },
  { code: 'baidu', name: '文心一言', enabled: false },
  { code: 'hunyuan', name: '腾讯混元', enabled: false }
]

export function providerName(code: string) {
  return providerOptions.find((item) => item.code === code)?.name || code
}

export const regionOptions = [
  { code: 'cn', name: '中国大陆' },
  { code: 'hkmo', name: '中国港澳台' },
  { code: 'us', name: '北美' },
  { code: 'eu', name: '欧洲' },
  { code: 'jp', name: '日本' },
  { code: 'kr', name: '韩国' },
  { code: 'sea', name: '东南亚' },
  { code: 'global', name: '全球' }
]

export function regionName(code?: string) {
  if (!code) return '未指定'
  return regionOptions.find((item) => item.code === code)?.name || code
}

export async function getVisibilityRuns(params?: {
  pageNo?: number
  pageSize?: number
  status?: string
}): Promise<PageResult<VisibilityRun>> {
  const response = await request.get<ApiResponse<PageResult<VisibilityRun>>>('/visibility/runs', {
    params: {
      pageNo: params?.pageNo || 1,
      pageSize: params?.pageSize || 10,
      status: params?.status || undefined
    }
  })
  return response.data.data
}

export async function getVisibilityTrend(limit = 12): Promise<VisibilityTrend> {
  const response = await request.get<ApiResponse<VisibilityTrend>>('/visibility/runs/trend', {
    params: { limit }
  })
  return response.data.data
}

export interface KeywordRankingItem {
  question: string
  latestRunName: string
  latestRunAt?: string
  answeredCount: number
  brandMentionCount: number
  mentionRate: number
  recommendRate: number
  avgRankPosition?: number | null
  visibilityScore?: number | null
  deltaDirection: 'up' | 'down' | 'flat' | 'new'
  mentionRateDelta?: number | null
}

export interface KeywordRanking {
  items: KeywordRankingItem[]
}

/** 关键词（问题）维度排名追踪：各提问的最新批次提及率/推荐率/顺位及跨批次变化 */
export async function getKeywordRanking(limit = 20): Promise<KeywordRanking> {
  const response = await request.get<ApiResponse<KeywordRanking>>('/visibility/runs/keyword-ranking', {
    params: { limit }
  })
  return response.data.data
}

export async function createVisibilityRun(data: VisibilityRunCreateRequest): Promise<VisibilityRun> {
  const response = await request.post<ApiResponse<VisibilityRun>>('/visibility/runs', data)
  return response.data.data
}

export async function startVisibilityRun(id: string): Promise<VisibilityRun> {
  const response = await request.post<ApiResponse<VisibilityRun>>(`/visibility/runs/${id}/start`)
  return response.data.data
}

export async function getVisibilityRun(id: string): Promise<VisibilityRun> {
  const response = await request.get<ApiResponse<VisibilityRun>>(`/visibility/runs/${id}`)
  return response.data.data
}

export async function getVisibilityRunReport(id: string): Promise<VisibilityRunReport> {
  const response = await request.get<ApiResponse<VisibilityRunReport>>(`/visibility/runs/${id}/report`)
  return response.data.data
}

export async function deleteVisibilityRun(id: string): Promise<void> {
  await request.delete(`/visibility/runs/${id}`)
}
