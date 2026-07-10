import request, { type ApiResponse, type PageResponse } from './request'

export interface BrandProfile {
  id: number
  tenantId: number
  brandName: string
  companyName: string
  logoFileId?: number
  logoUrl?: string
  website: string
  industry: string
  mainProducts: string
  targetCustomers: string
  coreAdvantages: string
  competitors: string
  brandTone: string
  forbiddenWords: string
  brandVoice?: string
  status: string
  createdAt: string
  updatedAt: string
}

export interface BrandCreateRequest {
  brandName: string
  companyName?: string
  logoFileId?: number
  logoUrl?: string
  website?: string
  industry?: string
  mainProducts?: string
  targetCustomers?: string
  coreAdvantages?: string
  competitors?: string
  brandTone?: string
  forbiddenWords?: string
  brandVoice?: string
}

export interface BrandUpdateRequest extends Partial<BrandCreateRequest> {
  status?: string
}

export async function getBrands(params?: {
  pageNo?: number
  pageSize?: number
  keyword?: string
}): Promise<PageResponse<BrandProfile>> {
  const response = await request.get<ApiResponse<PageResponse<BrandProfile>>>('/brands', {
    params: {
      pageNo: params?.pageNo || 1,
      pageSize: params?.pageSize || 10,
      keyword: params?.keyword
    }
  })
  return response.data.data
}

export async function getCurrentBrand(): Promise<BrandProfile> {
  const response = await request.get<ApiResponse<BrandProfile>>('/brands/current')
  return response.data.data
}

export async function getBrandById(id: number): Promise<BrandProfile> {
  const response = await request.get<ApiResponse<BrandProfile>>(`/brands/${id}`)
  return response.data.data
}

export async function createBrand(data: BrandCreateRequest): Promise<BrandProfile> {
  const response = await request.post<ApiResponse<BrandProfile>>('/brands', data)
  return response.data.data
}

export async function updateBrand(id: number, data: BrandUpdateRequest): Promise<BrandProfile> {
  const response = await request.put<ApiResponse<BrandProfile>>(`/brands/${id}`, data)
  return response.data.data
}

export async function deleteBrand(id: number): Promise<void> {
  await request.delete<ApiResponse<void>>(`/brands/${id}`)
}

export default {
  getBrands,
  getCurrentBrand,
  getBrandById,
  createBrand,
  updateBrand,
  deleteBrand
}
