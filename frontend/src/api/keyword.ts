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
}

export interface KeywordUpdateRequest extends Partial<KeywordCreateRequest> {}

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

export default {
  getKeywords,
  getKeywordById,
  createKeyword,
  updateKeyword,
  deleteKeyword
}
