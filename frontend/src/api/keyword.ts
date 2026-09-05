import request, { type ApiResponse, type PageResponse } from './request'

export interface Keyword {
  id: number
  tenantId: number
  word: string
  category: string
  status: string
  searchVolume: number
  competition: number
  trend: number
  intentStage?: string
  cluster?: string
  intentScore?: number
  targetPrompt?: string
  createdAt: string
  updatedAt: string
}

export interface KeywordCreateRequest {
  word: string
  category?: string
  status?: string
  searchVolume?: number
  competition?: number
  trend?: number
  intentStage?: string
  cluster?: string
  intentScore?: number
  targetPrompt?: string
}

export interface KeywordUpdateRequest extends Partial<KeywordCreateRequest> {}

export interface IntentStageNode {
  stageCode: string
  stageName: string
  keywordCount: number
  totalSearchVolume: number
  avgCompetition: number
  description: string
}

export interface ClusterNode {
  clusterName: string
  intentStage: string
  keywordCount: number
  totalVolume: number
  topKeywords: string[]
}

export interface IntentGraphResponse {
  funnelStages: IntentStageNode[]
  clusters: ClusterNode[]
  edges: { source: string; target: string; weight: number }[]
  summary: {
    totalKeywords: number
    totalClusters: number
    highIntentCount: number
    avgIntentScore: number
  }
}

export interface IndustryTemplate {
  code: string
  name: string
  icon: string
  description: string
  keywords: {
    word: string
    category: string
    intentStage: string
    cluster: string
    intentScore: number
    targetPrompt: string
  }[]
  complianceGuidelines: string[]
  modelPreferences: string[]
}

export async function getKeywords(params?: {
  pageNo?: number
  pageSize?: number
  category?: string
  status?: string
  keyword?: string
}): Promise<PageResponse<Keyword>> {
  const response = await request.get<ApiResponse<PageResponse<Keyword>>>('/keywords', {
    params: {
      pageNo: params?.pageNo || 1,
      pageSize: params?.pageSize || 10,
      category: params?.category,
      status: params?.status,
      keyword: params?.keyword
    }
  })
  return response.data.data
}

export async function getKeywordById(id: number): Promise<Keyword> {
  const response = await request.get<ApiResponse<Keyword>>(`/keywords/${id}`)
  return response.data.data
}

export async function createKeyword(data: KeywordCreateRequest): Promise<Keyword> {
  const response = await request.post<ApiResponse<Keyword>>('/keywords', data)
  return response.data.data
}

export async function updateKeyword(id: number, data: KeywordUpdateRequest): Promise<Keyword> {
  const response = await request.put<ApiResponse<Keyword>>(`/keywords/${id}`, data)
  return response.data.data
}

export async function deleteKeyword(id: number): Promise<void> {
  await request.delete<ApiResponse<void>>(`/keywords/${id}`)
}

export async function fetchIntentGraph(): Promise<IntentGraphResponse> {
  const response = await request.get<ApiResponse<IntentGraphResponse>>('/keywords/intent-graph')
  return response.data.data
}

export async function fetchIndustryTemplates(): Promise<IndustryTemplate[]> {
  const response = await request.get<ApiResponse<IndustryTemplate[]>>('/keywords/industry-templates')
  return response.data.data
}

export async function applyIndustryTemplate(templateCode: string): Promise<number> {
  const response = await request.post<ApiResponse<number>>('/keywords/apply-template', null, {
    params: { templateCode }
  })
  return response.data.data
}

export default {
  getKeywords,
  getKeywordById,
  createKeyword,
  updateKeyword,
  deleteKeyword,
  fetchIntentGraph,
  fetchIndustryTemplates,
  applyIndustryTemplate
}
