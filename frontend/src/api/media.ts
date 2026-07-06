import request, { type ApiResponse, type PageResponse } from './request'

export type MediaCategory = 'PAID_OFFICIAL' | 'THIRD_PARTY' | 'COMMERCIAL' | 'SELF_MEDIA'

export interface MediaOutlet {
  id: number
  code: string
  name: string
  category: MediaCategory
  region: string
  tags: string[]
  platforms: string[]
  price: number
  deliveryTime: string
  notes: string
  isAvailable: boolean
  supportsUrl: boolean
  supportsContact: boolean
  supportsImage: boolean
  isSelfMedia: boolean
  supplierCode: string
  createdAt: string
  updatedAt: string
}

export interface MediaCreateRequest {
  code: string
  name: string
  category: MediaCategory
  region?: string
  tags?: string[]
  platforms?: string[]
  price?: number
  deliveryTime?: string
  notes?: string
  isAvailable?: boolean
  supportsUrl?: boolean
  supportsContact?: boolean
  supportsImage?: boolean
  isSelfMedia?: boolean
  supplierCode?: string
}

export interface MediaUpdateRequest extends Partial<MediaCreateRequest> {}

export async function getMediaList(params?: {
  category?: MediaCategory
  q?: string
}): Promise<MediaOutlet[]> {
  const response = await request.get<ApiResponse<MediaOutlet[]>>('/media', {
    params: {
      category: params?.category,
      q: params?.q
    }
  })
  return response.data.data
}

export async function getMediaPage(params?: {
  pageNo?: number
  pageSize?: number
  category?: MediaCategory
  keyword?: string
}): Promise<PageResponse<MediaOutlet>> {
  const response = await request.get<ApiResponse<PageResponse<MediaOutlet>>>('/media/page', {
    params: {
      pageNo: params?.pageNo || 1,
      pageSize: params?.pageSize || 10,
      category: params?.category,
      keyword: params?.keyword
    }
  })
  return response.data.data
}

export async function getMediaById(id: number): Promise<MediaOutlet> {
  const response = await request.get<ApiResponse<MediaOutlet>>(`/media/${id}`)
  return response.data.data
}

export async function createMedia(data: MediaCreateRequest): Promise<MediaOutlet> {
  const response = await request.post<ApiResponse<MediaOutlet>>('/media', data)
  return response.data.data
}

export async function updateMedia(id: number, data: MediaUpdateRequest): Promise<MediaOutlet> {
  const response = await request.put<ApiResponse<MediaOutlet>>(`/media/${id}`, data)
  return response.data.data
}

export async function deleteMedia(id: number): Promise<void> {
  await request.delete<ApiResponse<void>>(`/media/${id}`)
}

export const mediaCategoryLabels: Record<MediaCategory, string> = {
  PAID_OFFICIAL: '付费官媒',
  THIRD_PARTY: '第三方媒体',
  COMMERCIAL: '商业媒体',
  SELF_MEDIA: '自媒体平台'
}

export default {
  getMediaList,
  getMediaPage,
  getMediaById,
  createMedia,
  updateMedia,
  deleteMedia
}
