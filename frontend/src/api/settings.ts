import request, { type ApiResponse } from './request'

export interface SystemSettingsResponse {
  concurrencyLimit: number
  visibilityThreshold: number
  competitorSensitivity: string
  dataRetentionDays: number
}

export interface SystemSettingsUpdateRequest {
  concurrencyLimit?: number
  visibilityThreshold?: number
  competitorSensitivity?: string
  dataRetentionDays?: number
}

export async function getAdvancedSettings(): Promise<SystemSettingsResponse> {
  const response = await request.get<ApiResponse<SystemSettingsResponse>>('/system-settings/advanced')
  return response.data.data
}

export async function updateAdvancedSettings(data: SystemSettingsUpdateRequest): Promise<SystemSettingsResponse> {
  const response = await request.put<ApiResponse<SystemSettingsResponse>>('/system-settings/advanced', data)
  return response.data.data
}
