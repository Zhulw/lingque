import request, { type ApiResponse } from './request'

export interface ContentHealthReport {
  id: number
  title: string
  sourceUrl: string
  articleId?: number
  totalScore: number
  structureScore: number
  authorityScore: number
  entityClarityScore: number
  qaMatchScore: number
  freshnessScore: number
  structureSuggestion: string
  authoritySuggestion: string
  entityClaritySuggestion: string
  qaMatchSuggestion: string
  freshnessSuggestion: string
  overallSuggestion: string
  status: string
  createdAt: string
}

export interface ContentHealthAuditRequest {
  title: string
  sourceUrl?: string
  articleId?: number
  content: string
}

export async function auditContent(data: ContentHealthAuditRequest): Promise<ContentHealthReport> {
  const res = await request.post<ApiResponse<ContentHealthReport>>('/content-health/audit', data)
  return res.data.data
}

export async function batchAuditContent(data: ContentHealthAuditRequest[]): Promise<ContentHealthReport[]> {
  const res = await request.post<ApiResponse<ContentHealthReport[]>>('/content-health/batch-audit', data)
  return res.data.data
}

export async function getContentHealthReports(): Promise<ContentHealthReport[]> {
  const res = await request.get<ApiResponse<ContentHealthReport[]>>('/content-health/reports')
  return res.data.data
}

export async function getContentHealthReport(id: number): Promise<ContentHealthReport> {
  const res = await request.get<ApiResponse<ContentHealthReport>>(`/content-health/reports/${id}`)
  return res.data.data
}

export async function getContentHealthAverageScore(): Promise<number> {
  const res = await request.get<ApiResponse<number>>('/content-health/average-score')
  return res.data.data
}
