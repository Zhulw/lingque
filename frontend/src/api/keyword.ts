import request, { type ApiResponse } from './request'

function unwrap<T>(response: any): T {
  return response?.data?.data ?? response?.data ?? response
}

export type KeywordGroupStatus = 'draft' | 'active' | 'inactive'
export type KeywordTermType = 'region' | 'modifier' | 'core' | 'industry' | 'question'

export interface KeywordGroupTerms {
  region: string[]
  modifier: string[]
  core: string[]
  industry: string[]
  question: string[]
}

export interface KeywordGroupRequest {
  name: string
  businessType?: string
  coreBusiness?: string
  description?: string
  status: KeywordGroupStatus
  terms: KeywordGroupTerms
  combinationRules: string[]
}

export interface KeywordGroupSummary {
  id: string
  name: string
  businessType?: string
  coreBusiness?: string
  status: KeywordGroupStatus
  termCount: number
  keywordCount: number
  questionCount: number
  createdAt: string
  updatedAt: string
}

export interface KeywordGroupDetail extends KeywordGroupRequest {
  id: string
  keywordPreview: string[]
  questionPreview: string[]
  keywordCount: number
  questionCount: number
  createdAt: string
  updatedAt: string
}

export interface KeywordGroupPreview {
  keywords: string[]
  questions: string[]
  keywordCount: number
  questionCount: number
  truncated: boolean
}

export interface KeywordQuestionSummary {
  total: number
  coreCount: number
  longTailCount: number
  questionCount: number
  clusterCount: number
  typeCounts: Record<string, number>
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

export async function getKeywordGroups(params?: {
  keyword?: string
  status?: string
}): Promise<KeywordGroupSummary[]> {
  const response = await request.get<ApiResponse<KeywordGroupSummary[]>>('/keywords/groups', { params })
  return unwrap<KeywordGroupSummary[]>(response)
}

export async function getKeywordGroup(id: string): Promise<KeywordGroupDetail> {
  const response = await request.get<ApiResponse<KeywordGroupDetail>>(`/keywords/groups/${id}`)
  return unwrap<KeywordGroupDetail>(response)
}

export async function createKeywordGroup(data: KeywordGroupRequest): Promise<KeywordGroupDetail> {
  const response = await request.post<ApiResponse<KeywordGroupDetail>>('/keywords/groups', data)
  return unwrap<KeywordGroupDetail>(response)
}

export async function updateKeywordGroup(id: string, data: KeywordGroupRequest): Promise<KeywordGroupDetail> {
  const response = await request.put<ApiResponse<KeywordGroupDetail>>(`/keywords/groups/${id}`, data)
  return unwrap<KeywordGroupDetail>(response)
}

export async function deleteKeywordGroup(id: string): Promise<void> {
  await request.delete<ApiResponse<void>>(`/keywords/groups/${id}`)
}

export async function previewKeywordGroup(
  data: Pick<KeywordGroupRequest, 'terms' | 'combinationRules'> & { limit?: number }
): Promise<KeywordGroupPreview> {
  const response = await request.post<ApiResponse<KeywordGroupPreview>>('/keywords/groups/preview', data)
  return unwrap<KeywordGroupPreview>(response)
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

export async function updateKeywordQuestionItem(
  id: string,
  data: KeywordQuestionItemRequest
): Promise<KeywordQuestionItem> {
  const response = await request.put(`${questionLibraryPath}/items/${id}`, data)
  return unwrap<KeywordQuestionItem>(response)
}

export async function deleteKeywordQuestionItem(id: string): Promise<void> {
  await request.delete(`${questionLibraryPath}/items/${id}`)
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
  getKeywordGroups,
  getKeywordGroup,
  createKeywordGroup,
  updateKeywordGroup,
  deleteKeywordGroup,
  previewKeywordGroup,
  getKeywordQuestionSummary,
  getKeywordQuestionItems,
  createKeywordQuestionItem,
  updateKeywordQuestionItem,
  deleteKeywordQuestionItem,
  importKeywordQuestionsCsv,
  expandKeywords
}
