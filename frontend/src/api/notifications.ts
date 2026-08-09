import request, { type ApiResponse } from './request'

export interface NotificationSettingResponse {
  id: number
  visibilityChange: boolean
  competitorReplace: boolean
  alertThreshold: number
  emailNotification: boolean
  webhookUrl: string | null
  recipientEmail: string | null
  smtpHost?: string | null
  smtpPort?: number | null
  smtpUsername?: string | null
  smtpPassword?: string | null
  smtpPasswordConfigured: boolean
  weeklyDigestEnabled?: boolean
}

export interface NotificationSettingUpdateRequest {
  visibilityChange?: boolean
  competitorReplace?: boolean
  alertThreshold?: number
  emailNotification?: boolean
  webhookUrl?: string
  recipientEmail?: string
  smtpHost?: string
  smtpPort?: number
  smtpUsername?: string
  smtpPassword?: string
  weeklyDigestEnabled?: boolean
}

export async function getNotificationSettings(): Promise<NotificationSettingResponse> {
  const response = await request.get<ApiResponse<NotificationSettingResponse>>('/notifications/settings')
  return response.data.data
}

export async function updateNotificationSettings(data: NotificationSettingUpdateRequest): Promise<NotificationSettingResponse> {
  const response = await request.put<ApiResponse<NotificationSettingResponse>>('/notifications/settings', data)
  return response.data.data
}

export async function sendTestMail(toEmail?: string): Promise<string> {
  const response = await request.post<ApiResponse<{ status: string; to: string }>>('/notifications/mail-test', null, {
    params: { to: toEmail }
  })
  const result = response.data.data
  return result?.to ? `测试邮件已发送至 ${result.to}` : '测试邮件发送成功'
}
