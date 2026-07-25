import request, { type ApiResponse } from './request'

export interface NotificationSettingResponse {
  id: number
  visibilityChange: boolean
  competitorReplace: boolean
  alertThreshold: number
  emailNotification: boolean
  webhookUrl: string | null
  recipientEmail: string | null
}

export interface NotificationSettingUpdateRequest {
  visibilityChange?: boolean
  competitorReplace?: boolean
  alertThreshold?: number
  emailNotification?: boolean
  webhookUrl?: string
  recipientEmail?: string
}

export async function getNotificationSettings(): Promise<NotificationSettingResponse> {
  const response = await request.get<ApiResponse<NotificationSettingResponse>>('/notifications/settings')
  return response.data.data
}

export async function updateNotificationSettings(data: NotificationSettingUpdateRequest): Promise<NotificationSettingResponse> {
  const response = await request.put<ApiResponse<NotificationSettingResponse>>('/notifications/settings', data)
  return response.data.data
}
