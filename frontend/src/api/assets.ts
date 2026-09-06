import request, { type ApiResponse, type PageResponse } from './request'

export type AssetType = 'image' | 'document' | 'video'
export type AssetRole = 'source_material' | 'company' | 'product' | 'case' | 'proof' | 'article_image' | 'cover'

export interface Asset {
  id: string
  tenantId: string
  brandProfileId?: string
  knowledgeItemId?: string
  fileId: string
  assetType: AssetType
  assetRole: AssetRole
  title: string
  description?: string
  sortOrder: number
  fileName: string
  originalName: string
  fileUrl: string
  fileSize: number
  fileType: string
  mimeType: string
  storageType: string
  thumbnailUrl?: string
  thumbnailStatus?: string
  thumbnailWidth?: number
  thumbnailHeight?: number
  thumbnailSize?: number
  knowledgeCount: number
  createdAt: string
  updatedAt: string
}

export interface AssetSummary {
  total: number
  imageCount: number
  documentCount: number
  videoCount: number
  roleCounts: Record<string, number>
}

export interface AssetUpdateRequest {
  assetType?: AssetType
  assetRole?: AssetRole
  title?: string
  description?: string
  sortOrder?: number
}

export interface AssetRelation {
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

export interface AssetRelationRequest {
  knowledgeItemId: string
  relationType?: string
  evidenceStrength?: number
  quoteText?: string
  pageNo?: number
  remark?: string
}

export async function getAssetPage(params: {
  pageNo?: number
  pageSize?: number
  assetType?: string
  assetRole?: string
  keyword?: string
  brandProfileId?: string
  knowledgeItemId?: string
} = {}): Promise<PageResponse<Asset>> {
  const response = await request.get<ApiResponse<PageResponse<Asset>>>('/assets/page', { params })
  return response.data.data
}

export async function getAssetSummary(): Promise<AssetSummary> {
  const response = await request.get<ApiResponse<AssetSummary>>('/assets/summary')
  return response.data.data
}

export async function getAsset(id: string): Promise<Asset> {
  const response = await request.get<ApiResponse<Asset>>(`/assets/${id}`)
  return response.data.data
}

export async function uploadAsset(
  file: File,
  data: { brandProfileId?: string; assetRole?: AssetRole; title?: string; description?: string } = {}
): Promise<Asset> {
  const form = new FormData()
  form.append('file', file)
  if (data.brandProfileId) form.append('brandProfileId', data.brandProfileId)
  if (data.assetRole) form.append('assetRole', data.assetRole)
  if (data.title) form.append('title', data.title)
  if (data.description) form.append('description', data.description)

  const response = await request.post<ApiResponse<Asset>>('/assets/upload', form, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
  return response.data.data
}

export async function updateAsset(id: string, data: AssetUpdateRequest): Promise<Asset> {
  const response = await request.put<ApiResponse<Asset>>(`/assets/${id}`, data)
  return response.data.data
}

export async function deleteAsset(id: string): Promise<void> {
  await request.delete<ApiResponse<void>>(`/assets/${id}`)
}

export async function batchDeleteAssets(ids: string[]): Promise<number> {
  const response = await request.post<ApiResponse<{ deleted: number }>>('/assets/batch-delete', { ids })
  return response.data.data.deleted
}

export async function getAssetRelations(assetId: string): Promise<AssetRelation[]> {
  const response = await request.get<ApiResponse<AssetRelation[]>>(`/assets/${assetId}/knowledge-relations`)
  return response.data.data
}

export async function getKnowledgeItemAssetRelations(knowledgeItemId: string): Promise<AssetRelation[]> {
  const response = await request.get<ApiResponse<AssetRelation[]>>(`/assets/knowledge-items/${knowledgeItemId}/relations`)
  return response.data.data
}

export async function createAssetRelation(assetId: string, data: AssetRelationRequest): Promise<AssetRelation> {
  const response = await request.post<ApiResponse<AssetRelation>>(`/assets/${assetId}/knowledge-relations`, data)
  return response.data.data
}

export async function deleteAssetRelation(assetId: string, relationId: string): Promise<void> {
  await request.delete<ApiResponse<void>>(`/assets/${assetId}/knowledge-relations/${relationId}`)
}

export const assetRoleLabels: Record<AssetRole, string> = {
  source_material: '企业资料',
  company: '企业资料',
  product: '产品素材',
  case: '客户案例',
  proof: '资质证明',
  article_image: '文章配图',
  cover: '文章封面'
}
