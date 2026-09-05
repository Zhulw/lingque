import request, { type ApiResponse, type PageResponse } from './request'

function unwrap<T>(response: any): T {
  return response?.data?.data ?? response?.data ?? response
}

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

export interface KeywordQuestionSummary {
  total: string
  coreCount: string
  longTailCount: string
  questionCount: string
  clusterCount: string
  typeCounts: Record<string, string>
  topClusters: string[]
}

export interface KeywordQuestionItem {
  id: string
  tenantId: string
  brandProfileId?: string
  itemType: string
  keywordType?: string
  questionType?: string
  text: string
  normalizedText?: string
  intent?: string
  clusterName?: string
  scenario?: string
  priority: number
  searchVolume?: string
  competition?: number
  trend?: number
  status: string
  sourceType: string
  useForGeneration?: boolean
  useForDiagnosis?: boolean
  useForRecheck?: boolean
  expectBrandMention?: boolean
  sourceTemplateId?: string
  remark?: string
  createdAt?: string
  updatedAt?: string
}

export interface KeywordQuestionItemRequest {
  brandProfileId?: string
  itemType: string
  keywordType?: string
  questionType?: string
  text: string
  normalizedText?: string
  intent?: string
  clusterName?: string
  scenario?: string
  priority: number
  searchVolume?: number
  competition?: number
  trend?: number
  status: string
  sourceType: string
  useForGeneration?: boolean
  useForDiagnosis?: boolean
  useForRecheck?: boolean
  expectBrandMention?: boolean
  sourceTemplateId?: string
  remark?: string
}

export interface KeywordTemplateIndustry {
  industryCode: string
  industryName: string
  subIndustryCode: string
  subIndustryName: string
  targetAudience?: string | null
  templateCount: number | string
}

export interface KeywordQuestionTemplate {
  id: string
  industryCode: string
  industryName: string
  subIndustryCode: string
  subIndustryName: string
  targetAudience?: string | null
  itemType: string
  text: string
  keywordType?: string | null
  questionType?: string | null
  intent?: string | null
  scenario?: string | null
  clusterName?: string | null
  priority?: number
  useForGeneration: boolean
  useForDiagnosis: boolean
  useForRecheck: boolean
  expectBrandMention: boolean
  status: string
  sortOrder?: number
  remark?: string | null
}

export interface KeywordOnboardingState {
  id: string
  tenantId: string
  brandProfileId?: string | null
  status: 'pending' | 'dismissed' | 'completed' | string
  selectedIndustryCode?: string | null
  selectedSubIndustryCode?: string | null
  selectedAudience?: string | null
  importedCount: number
  shouldShowGuide: boolean
  activeItemCount: number | string
  dismissedAt?: string | null
  completedAt?: string | null
  createdAt?: string | null
  updatedAt?: string | null
}

export interface KeywordTemplateImportRequest {
  brandProfileId?: string | null
  templateIds: string[]
  industryCode?: string
  subIndustryCode?: string
  targetAudience?: string | null
  useForGeneration?: boolean
  useForDiagnosis?: boolean
  useForRecheck?: boolean
  expectBrandMention?: boolean
}

export interface KeywordTemplateImportResponse {
  totalSelected: number
  importedCount: number
  skippedDuplicateCount: number
  onboardingStatus: string
}

export interface KeywordQuestionCsvImportResponse {
  importedCount: number
  skippedDuplicateCount: number
  totalRows: number
}

export interface KeywordExpandCandidate {
  text: string
  itemType: string
  keywordType?: string
  intent?: string
  clusterName?: string
  scenario?: string
  priority?: number
}

export interface KeywordExpandRequest {
  seedKeywords: string[]
  count?: number
  tone?: string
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

const questionLibraryPath = '/keywords/questions'

export async function getKeywordQuestionSummary(): Promise<KeywordQuestionSummary> {
  const response = await request.get(`${questionLibraryPath}/summary`)
  return unwrap<KeywordQuestionSummary>(response)
}

export async function getKeywordQuestionItems(params?: {
  itemType?: string
  keywordType?: string
  keyword?: string
  status?: string
}): Promise<KeywordQuestionItem[]> {
  const response = await request.get(`${questionLibraryPath}/items`, { params })
  return unwrap<KeywordQuestionItem[]>(response)
}

export async function createKeywordQuestionItem(data: KeywordQuestionItemRequest): Promise<KeywordQuestionItem> {
  const response = await request.post(`${questionLibraryPath}/items`, data)
  return unwrap<KeywordQuestionItem>(response)
}

export async function updateKeywordQuestionItem(id: string, data: KeywordQuestionItemRequest): Promise<KeywordQuestionItem> {
  const response = await request.put(`${questionLibraryPath}/items/${id}`, data)
  return unwrap<KeywordQuestionItem>(response)
}

export async function deleteKeywordQuestionItem(id: string): Promise<void> {
  const response = await request.delete(`${questionLibraryPath}/items/${id}`)
  return unwrap<void>(response)
}

export async function getKeywordTemplateIndustries(): Promise<KeywordTemplateIndustry[]> {
  const response = await request.get(`${questionLibraryPath}/templates/industries`)
  return unwrap<KeywordTemplateIndustry[]>(response)
}

export async function getKeywordTemplates(params?: {
  industryCode?: string
  subIndustryCode?: string
  targetAudience?: string
  itemType?: string
  keywordType?: string
  questionType?: string
  keyword?: string
}): Promise<KeywordQuestionTemplate[]> {
  const response = await request.get(`${questionLibraryPath}/templates`, { params })
  return unwrap<KeywordQuestionTemplate[]>(response)
}

export async function getKeywordOnboarding(brandProfileId?: string | null): Promise<KeywordOnboardingState> {
  const response = await request.get(`${questionLibraryPath}/onboarding`, {
    params: brandProfileId ? { brandProfileId } : {}
  })
  return unwrap<KeywordOnboardingState>(response)
}

export async function dismissKeywordOnboarding(brandProfileId?: string | null): Promise<KeywordOnboardingState> {
  const response = await request.post(`${questionLibraryPath}/onboarding/dismiss`, null, {
    params: brandProfileId ? { brandProfileId } : {}
  })
  return unwrap<KeywordOnboardingState>(response)
}

export async function importKeywordTemplates(data: KeywordTemplateImportRequest): Promise<KeywordTemplateImportResponse> {
  const response = await request.post(`${questionLibraryPath}/import/templates`, data)
  return unwrap<KeywordTemplateImportResponse>(response)
}

export async function importKeywordQuestionsCsv(file: File): Promise<KeywordQuestionCsvImportResponse> {
  const formData = new FormData()
  formData.append('file', file)
  const response = await request.post(`${questionLibraryPath}/import/csv`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 120000
  })
  return unwrap<KeywordQuestionCsvImportResponse>(response)
}

export async function expandKeywords(data: KeywordExpandRequest): Promise<KeywordExpandCandidate[]> {
  const response = await request.post(`${questionLibraryPath}/expand`, data)
  return unwrap<KeywordExpandCandidate[]>(response)
}

export default {
  getKeywords,
  getKeywordById,
  createKeyword,
  updateKeyword,
  deleteKeyword,
  fetchIntentGraph,
  fetchIndustryTemplates,
  applyIndustryTemplate,
  getKeywordQuestionSummary,
  getKeywordQuestionItems,
  createKeywordQuestionItem,
  updateKeywordQuestionItem,
  deleteKeywordQuestionItem,
  getKeywordTemplateIndustries,
  getKeywordTemplates,
  getKeywordOnboarding,
  dismissKeywordOnboarding,
  importKeywordTemplates,
  importKeywordQuestionsCsv,
  expandKeywords
}
