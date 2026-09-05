import request, { type ApiResponse } from './request'

function unwrap<T>(response: any): T {
  return response?.data?.data ?? response?.data ?? response
}

export interface BrandKnowledgeSummary {
  total: string
  companyCount: string
  productCount: string
  caseCount: string
  proofCount: string
  faqCount: string
  termCount: string
  completeness: number
  categoryCounts: Record<string, string>
}


export interface BrandKnowledgeAsset {
  id: string
  tenantId: string
  brandProfileId?: string
  knowledgeItemId?: string
  fileId: string
  assetType: string
  assetRole: string
  title?: string
  description?: string
  sortOrder?: number
  fileName: string
  originalName: string
  fileUrl: string
  fileSize: number
  fileType: string
  mimeType: string
  storageType: string
  thumbnailUrl?: string | null
  thumbnailStatus?: string | null
  thumbnailWidth?: number | null
  thumbnailHeight?: number | null
  thumbnailSize?: number | string | null

  createdAt: string
  updatedAt: string
}

export interface BrandKnowledgeAssetRequest {
  brandProfileId?: string
  knowledgeItemId?: string
  fileId: string
  assetType?: string
  assetRole?: string
  title?: string
  description?: string
  sortOrder?: number
}

export interface BrandKnowledgeItem {
  id: string
  tenantId: string
  brandProfileId?: string
  category: string
  title: string
  content: string
  sourceType: string
  sourceName?: string
  sourceUrl?: string
  tags?: string
  confidenceScore?: number
  status: string
  sortOrder?: number
  version?: number
  citationCount?: number
  createdAt?: string
  updatedAt?: string
}

export interface BrandKnowledgeItemRequest {
  brandProfileId?: string
  category: string
  title: string
  content: string
  sourceType: string
  sourceName?: string
  sourceUrl?: string
  tags?: string
  confidenceScore?: number
  status: string
  sortOrder?: number
}


export async function getBrandKnowledgeAssets(params?: {
  brandProfileId?: string
  knowledgeItemId?: string
  assetType?: string
}): Promise<BrandKnowledgeAsset[]> {
  const response = await request.get<ApiResponse<BrandKnowledgeAsset[]>>('/knowledge/brand/assets', { params })
  return response.data.data
}

export async function createBrandKnowledgeAsset(data: BrandKnowledgeAssetRequest): Promise<BrandKnowledgeAsset> {
  const response = await request.post<ApiResponse<BrandKnowledgeAsset>>('/knowledge/brand/assets', data)
  return response.data.data
}

export async function deleteBrandKnowledgeAsset(id: string): Promise<void> {
  await request.delete<ApiResponse<void>>(`/knowledge/brand/assets/${id}`)
}

export async function getBrandKnowledgeSummary(): Promise<BrandKnowledgeSummary> {
  const response = await request.get('/knowledge/brand/summary')
  return unwrap<BrandKnowledgeSummary>(response)
}

export async function getBrandKnowledgeItems(params?: {
  category?: string
  keyword?: string
  status?: string
}): Promise<BrandKnowledgeItem[]> {
  const response = await request.get('/knowledge/brand/items', { params })
  return unwrap<BrandKnowledgeItem[]>(response)
}

export async function createBrandKnowledgeItem(data: BrandKnowledgeItemRequest): Promise<BrandKnowledgeItem> {
  const response = await request.post('/knowledge/brand/items', data)
  return unwrap<BrandKnowledgeItem>(response)
}

export async function updateBrandKnowledgeItem(id: string, data: BrandKnowledgeItemRequest): Promise<BrandKnowledgeItem> {
  const response = await request.put(`/knowledge/brand/items/${id}`, data)
  return unwrap<BrandKnowledgeItem>(response)
}

export async function deleteBrandKnowledgeItem(id: string): Promise<void> {
  const response = await request.delete(`/knowledge/brand/items/${id}`)
  return unwrap<void>(response)
}

export interface BrandKnowledgeAssetRelation {
  id: string
  tenantId: string
  brandProfileId?: string
  assetId: string
  knowledgeItemId: string
  relationType: string
  evidenceStrength: number
  quoteText?: string
  pageNo?: number
  remark?: string
  assetTitle?: string
  assetType?: string
  fileName?: string
  originalName?: string
  fileUrl?: string
  fileSize?: number
  fileType?: string
  knowledgeTitle?: string
  knowledgeCategory?: string
  createdAt?: string
  updatedAt?: string
}

export interface BrandKnowledgeAssetRelationRequest {
  brandProfileId?: string
  assetId: string
  knowledgeItemId: string
  relationType?: string
  evidenceStrength?: number
  quoteText?: string
  pageNo?: number
  remark?: string
}

export async function getAssetRelations(assetId: string): Promise<BrandKnowledgeAssetRelation[]> {
  const response = await request.get('/knowledge/brand/asset-relations', { params: { assetId } })
  return unwrap<BrandKnowledgeAssetRelation[]>(response)
}

export async function getItemRelations(knowledgeItemId: string): Promise<BrandKnowledgeAssetRelation[]> {
  const response = await request.get('/knowledge/brand/item-relations', { params: { knowledgeItemId } })
  return unwrap<BrandKnowledgeAssetRelation[]>(response)
}

export async function createAssetRelation(data: BrandKnowledgeAssetRelationRequest): Promise<BrandKnowledgeAssetRelation> {
  const response = await request.post('/knowledge/brand/asset-relations', data)
  return unwrap<BrandKnowledgeAssetRelation>(response)
}

export async function deleteAssetRelation(id: string): Promise<void> {
  const response = await request.delete(`/knowledge/brand/asset-relations/${id}`)
  return unwrap<void>(response)
}

export interface KnowledgeContextEvidence {
  id: string
  assetId: string
  fileId?: string
  relationType?: string
  evidenceStrength?: number
  quoteText?: string
  pageNo?: number | null
  remark?: string
  assetTitle?: string
  assetType?: string
  fileName?: string
  originalName?: string
  fileUrl?: string
  fileSize?: string | number
  fileType?: string
}

export interface KnowledgeContextItem {
  id: string
  category: string
  title: string
  content: string
  sourceType?: string
  sourceName?: string
  confidenceScore?: number
  sortOrder?: number
  evidences: KnowledgeContextEvidence[]
}

export interface KnowledgeContextBrandProfile {
  id?: string
  brandName?: string
  companyName?: string
  website?: string
  industry?: string
  mainProducts?: string
  targetCustomers?: string
  coreAdvantages?: string
  competitors?: string
  brandTone?: string
  forbiddenWords?: string
  logoUrl?: string
}

export interface KnowledgeContext {
  scene: string
  keyword: string
  limit: number
  brandProfile: KnowledgeContextBrandProfile | null
  summary: {
    total: string | number
    categoryCounts: Record<string, string | number>
    completeness: number
  }
  knowledgeItems: KnowledgeContextItem[]
  missingHints: string[]
  usageGuidelines: string[]
}

export interface KnowledgeItemCitation {
  id: string
  tenantId: string
  title: string
  status: string
  sourceType: string
  createdAt?: string
  updatedAt?: string
}

export async function getKnowledgeItemCitations(itemId: string): Promise<KnowledgeItemCitation[]> {
  const response = await request.get(`/knowledge/brand/items/${itemId}/citations`)
  return unwrap<KnowledgeItemCitation[]>(response)
}

export async function getKnowledgeContext(params?: {
  scene?: string
  keyword?: string
  limit?: number
}): Promise<KnowledgeContext> {
  const response = await request.get('/knowledge/context', { params })
  return unwrap<KnowledgeContext>(response)
}



// ─── 网页采集 ────────────────────────────────────────

export interface WebCrawlProgressEvent {
  taskId: string
  stage: string
  percent: number
  status: string
  message: string
}

export interface WebCrawlExtractResult {
  url: string
  pageTitle: string
  items: {
    category: string
    title: string
    content: string
    confidenceScore: number
  }[]
}

export interface WebCrawlTask {
  id: number
  tenantId: number
  brandProfileId?: number
  name: string
  urls: string[]
  status: string
  totalUrls: number
  completedUrls: number
  extractedItems: number
  importedItems: number
  progress: number
  progressStage: string
  results: WebCrawlExtractResult[]
  errorMessage: string | null
  createdAt: string
  updatedAt: string
}

export interface WebCrawlImportItem {
  category: string
  title: string
  content: string
  sourceName: string
  confidenceScore: number
}

export async function extractKnowledgeFromUrls(data: {
  urls: string[]
  brandProfileId?: string
}): Promise<WebCrawlTask> {
  const response = await request.post<ApiResponse<WebCrawlTask>>('/knowledge/web-crawl/extract', data)
  return response.data.data
}

export async function getWebCrawlTask(id: number): Promise<WebCrawlTask> {
  const response = await request.get<ApiResponse<WebCrawlTask>>(`/knowledge/web-crawl/tasks/${id}`)
  return response.data.data
}

export function getWebCrawlProgressSseUrl(taskId: number | string): string {
  return `/api/v1/knowledge/web-crawl/tasks/${taskId}/progress`
}

export async function importCrawledKnowledge(data: {
  brandProfileId?: string
  items: WebCrawlImportItem[]
}): Promise<{ importedCount: number; skippedDuplicateCount: number }> {
  const response = await request.post<ApiResponse<{ importedCount: number; skippedDuplicateCount: number }>>(
    '/knowledge/web-crawl/import',
    data
  )
  return response.data.data
}

