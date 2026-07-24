import request, { type ApiResponse } from './request'

export interface TrackingItem {
  platform: string
  keyword: string
  brandName: string
  appeared: boolean
  position: number
  mentionType: string
  error?: string
}

export interface TrackingResultResponse {
  results: TrackingItem[]
  appearedCount: number
  totalCount: number
  visibilityRate: number
}

export interface TrackingHistoryResponse {
  platform: string
  keyword: string
  brandName: string
  appeared: boolean
  position: number
  mentionType: string
  createdAt: string
}

export interface ShoppingInsights {
  totalTracked: number
  appearedCount: number
  visibilityRate: number
  supportedPlatforms: string[]
}

export interface ShoppingTrackingRequest {
  platforms: string[]
  keywords: string[]
  brandName: string
}

export async function trackShoppingSearch(params: ShoppingTrackingRequest): Promise<TrackingResultResponse> {
  const res = await request.post<ApiResponse<TrackingResultResponse>>('/shopping/track', params)
  return res.data.data
}

export async function getTrackingHistory(platform?: string, limit: number = 20): Promise<TrackingHistoryResponse[]> {
  const res = await request.get<ApiResponse<TrackingHistoryResponse[]>>('/shopping/history', {
    params: { platform, limit }
  })
  return res.data.data
}

export async function getShoppingInsights(): Promise<ShoppingInsights> {
  const res = await request.get<ApiResponse<ShoppingInsights>>('/shopping/insights')
  return res.data.data
}