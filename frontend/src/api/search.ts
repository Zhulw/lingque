import request, { type ApiResponse } from './request'

export interface SearchResultItem {
  type: string
  id: number
  title: string
  description: string
  url: string
  data: unknown
}

export interface SearchResponse {
  keyword: string
  articles: SearchResultItem[]
  keywords: SearchResultItem[]
  media: SearchResultItem[]
  total: number
}

export async function search(keyword: string, type?: string, limit?: number): Promise<SearchResponse> {
  const response = await request.get<ApiResponse<SearchResponse>>('/search', {
    params: {
      keyword,
      type,
      limit: limit || 10
    }
  })
  return response.data.data
}

export default {
  search
}
