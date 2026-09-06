import request, { type ApiResponse } from './request'

function unwrap<T>(response: any): T {
  return response?.data?.data ?? response?.data ?? response
}

export type ConversionTargetType = 'brand' | 'action'
export type ConversionTargetStatus = 'active' | 'inactive'
export type ConversionActionType =
  | 'consultation'
  | 'lead_form'
  | 'phone'
  | 'wechat'
  | 'website'
  | 'download'
  | 'purchase'
  | 'other'

export interface ConversionTargetRequest {
  targetType: ConversionTargetType
  name: string
  targetValue: string
  aliases: string[]
  actionType?: ConversionActionType
  description?: string
  status: ConversionTargetStatus
  priority: number
}

export interface ConversionTarget extends ConversionTargetRequest {
  id: string
  createdAt: string
  updatedAt: string
}

export async function getConversionTargets(params?: {
  targetType?: ConversionTargetType
  keyword?: string
  status?: ConversionTargetStatus | ''
}): Promise<ConversionTarget[]> {
  const response = await request.get<ApiResponse<ConversionTarget[]>>('/conversion-targets', { params })
  return unwrap<ConversionTarget[]>(response)
}

export async function createConversionTarget(data: ConversionTargetRequest): Promise<ConversionTarget> {
  const response = await request.post<ApiResponse<ConversionTarget>>('/conversion-targets', data)
  return unwrap<ConversionTarget>(response)
}

export async function updateConversionTarget(
  id: string,
  data: ConversionTargetRequest
): Promise<ConversionTarget> {
  const response = await request.put<ApiResponse<ConversionTarget>>(`/conversion-targets/${id}`, data)
  return unwrap<ConversionTarget>(response)
}

export async function deleteConversionTarget(id: string): Promise<void> {
  await request.delete<ApiResponse<void>>(`/conversion-targets/${id}`)
}

export default {
  getConversionTargets,
  createConversionTarget,
  updateConversionTarget,
  deleteConversionTarget
}
