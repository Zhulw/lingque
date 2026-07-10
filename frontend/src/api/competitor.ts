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
