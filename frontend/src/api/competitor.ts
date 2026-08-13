import request, { type ApiResponse } from './request'

export interface CompetitorProfile {
  id: number
  name: string
  aliasesJson: string
  domain: string
  industry: string
  keywordsJson: string
  isActive: boolean
  createdAt: string
}

export interface CompetitorProfileCreateRequest {
  name: string
  aliases: string[]
  domain: string
  industry: string
  keywords: string[]
}

export interface CompetitorBenchmark {
  id: number
  competitorId: number
  competitorName: string
  snapshotDate: string
  visibilityScore: number
  brandMentionRate: number
  recommendRate: number
  firstPlaceRate: number
  citationCount: number
  sourceCount: number
}

export interface CompetitorContentGap {
  id: number
  competitorId: number
  competitorName: string
  topic: string
  gapType: string
  severity: string
  aiSuggestion: string
  relatedKeywords: string
  status: string
  createdAt: string
}

export async function getCompetitorProfiles(): Promise<CompetitorProfile[]> {
  const res = await request.get<ApiResponse<CompetitorProfile[]>>('/competitor/profiles')
  return res.data.data
}

export async function createCompetitorProfile(data: CompetitorProfileCreateRequest): Promise<CompetitorProfile> {
  const res = await request.post<ApiResponse<CompetitorProfile>>('/competitor/profiles', data)
  return res.data.data
}

export async function deleteCompetitorProfile(id: number): Promise<void> {
  await request.delete(`/competitor/profiles/${id}`)
}

export async function getCompetitorBenchmarks(competitorId?: number, days: number = 30): Promise<CompetitorBenchmark[]> {
  const res = await request.get<ApiResponse<CompetitorBenchmark[]>>('/competitor/benchmarks', {
    params: { competitorId, days }
  })
  return res.data.data
}

export async function getCompetitorContentGaps(status?: string): Promise<CompetitorContentGap[]> {
  const res = await request.get<ApiResponse<CompetitorContentGap[]>>('/competitor/content-gaps', {
    params: { status }
  })
  return res.data.data
}

export async function analyzeCompetitorGap(competitorId: number): Promise<CompetitorContentGap[]> {
  const res = await request.post<ApiResponse<CompetitorContentGap[]>>('/competitor/analyze', null, {
    params: { competitorId }
  })
  return res.data.data
}

export async function updateCompetitorGapStatus(id: number, status: string): Promise<CompetitorContentGap> {
  const res = await request.put<ApiResponse<CompetitorContentGap>>(`/competitor/content-gaps/${id}/status`, null, {
    params: { status }
  })
  return res.data.data
}

// ========== 新增 API ==========

export interface CompetitorOverview {
  totalCompetitors: number
  totalGaps: number
  highSeverityGaps: number
  mediumSeverityGaps: number
  lowSeverityGaps: number
  benchmarkDays: number
  profiles: CompetitorProfile[]
  latestBenchmarks: CompetitorBenchmark[]
  recentGaps: CompetitorContentGap[]
}

export interface ShareOfVoice {
  brandName: string
  brandShare: number
  competitors: CompetitorShareItem[]
  providerBreakdown: any[]
}

export interface CompetitorShareItem {
  competitorId: number
  name: string
  sharePercentage: number
  mentionCount: number
}

export interface CompetitorComparison {
  competitorId: number
  name: string
  visibilityScore: number
  mentionRate: number
  recommendRate: number
  firstPlaceRate: number
  citationCount: number
  sourceCount: number
  gapCount: number
  keywordOverlapRate: number
  overallScore: number
}

export interface CompetitorTrend {
  points: Array<{
    date: string
    metrics: Array<{ metric: string; value: number }>
  }>
  series: Array<{
    competitorId: number
    competitorName: string
    color: string
    values: Array<{ metric: string; value: number }>
  }>
}

export async function getCompetitorOverview(days: number = 30): Promise<CompetitorOverview> {
  const res = await request.get<ApiResponse<CompetitorOverview>>('/competitor/overview', { params: { days } })
  return res.data.data
}

export async function getShareOfVoice(): Promise<ShareOfVoice> {
  const res = await request.get<ApiResponse<ShareOfVoice>>('/competitor/share-of-voice')
  return res.data.data
}

export async function getCompetitorComparison(): Promise<CompetitorComparison[]> {
  const res = await request.get<ApiResponse<CompetitorComparison[]>>('/competitor/comparison')
  return res.data.data
}

export async function getCompetitorTrends(days: number = 30, metric: string = 'visibility_score'): Promise<CompetitorTrend> {
  const res = await request.get<ApiResponse<CompetitorTrend>>('/competitor/trends', { params: { days, metric } })
  return res.data.data
}
