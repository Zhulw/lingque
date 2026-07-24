import request, { type ApiResponse } from './request'

export interface GeoHealthScoreResponse {
  totalScore: number
  knowledgeScore: number
  contentScore: number
  schemaScore: number
  visibilityScore: number
  evaluationNote: string
  knowledge: KnowledgeDimension
  content: ContentDimension
  schema: SchemaDimension
  visibility: VisibilityDimension
  createdAt: string
}

export interface KnowledgeDimension {
  itemCount: number
  completenessRate: number
}

export interface ContentDimension {
  articleCount: number
  avgScore: number
}

export interface SchemaDimension {
  taggedCount: number
  totalCount: number
  coverageRate: number
}

export interface VisibilityDimension {
  engineCount: number
  visibilityRate: number
}

export interface ScoreHistoryResponse {
  totalScore: number
  knowledgeScore: number
  contentScore: number
  schemaScore: number
  visibilityScore: number
  createdAt: string
}

export async function getLatestHealthScore(): Promise<GeoHealthScoreResponse> {
  const res = await request.get<ApiResponse<GeoHealthScoreResponse>>('/health/score/latest')
  return res.data.data
}

export async function evaluateHealthScore(): Promise<GeoHealthScoreResponse> {
  const res = await request.post<ApiResponse<GeoHealthScoreResponse>>('/health/score/evaluate')
  return res.data.data
}

export async function getHealthScoreHistory(days: number = 30): Promise<ScoreHistoryResponse[]> {
  const res = await request.get<ApiResponse<ScoreHistoryResponse[]>>('/health/score/history', { params: { days } })
  return res.data.data
}