import request, { type ApiResponse, type PageResponse } from './request'

export interface EeatSuggestion {
  id: number
  dimension: string
  priority: string
  title: string
  description: string
  action: string
  impactScore: number
  status: string
}

export interface EeatAssessment {
  id: number
  name: string
  brandName: string
  websiteUrl: string
  industry: string
  contentSummary: string
  status: string
  overallScore: number
  experienceScore: number
  expertiseScore: number
  authorityScore: number
  trustScore: number
  dimensionDetails: string
  suggestionCount: number
  highPriorityCount: number
  errorMessage: string | null
  createdAt: string
  updatedAt: string
  suggestions: EeatSuggestion[]
}

export interface EeatAssessmentCreateRequest {
  name: string
  brandName: string
  websiteUrl?: string
  industry?: string
  contentSummary?: string
}

export async function createEeatAssessment(
  data: EeatAssessmentCreateRequest
): Promise<EeatAssessment> {
  const response = await request.post<ApiResponse<EeatAssessment>>('/eeat/assessments', data)
  return response.data.data
}

export async function getEeatAssessments(
  pageNo: number = 1,
  pageSize: number = 10
): Promise<PageResponse<EeatAssessment>> {
  const response = await request.get<ApiResponse<PageResponse<EeatAssessment>>>(
    '/eeat/assessments',
    { params: { pageNo, pageSize } }
  )
  return response.data.data
}

export async function getEeatAssessment(id: number): Promise<EeatAssessment> {
  const response = await request.get<ApiResponse<EeatAssessment>>(`/eeat/assessments/${id}`)
  return response.data.data
}

export async function getSuggestions(assessmentId: number): Promise<EeatSuggestion[]> {
  const response = await request.get<ApiResponse<EeatSuggestion[]>>(
    `/eeat/assessments/${assessmentId}/suggestions`
  )
  return response.data.data
}

export async function updateSuggestionStatus(
  id: number,
  status: string
): Promise<void> {
  await request.put(`/eeat/suggestions/${id}/status`, { status })
}

export async function deleteEeatAssessment(id: number): Promise<void> {
  await request.delete(`/eeat/assessments/${id}`)
}

export async function autoEnhanceEeatAssessment(id: number): Promise<EeatAssessment> {
  const response = await request.post<ApiResponse<EeatAssessment>>(`/eeat/assessments/${id}/auto-enhance`)
  return response.data.data
}
