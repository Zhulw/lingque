import request, { type ApiResponse } from './request'

export interface HealthItem {
  key: string
  title: string
  status: 'ok' | 'warn' | 'error' | 'info'
  userMessage: string
  adminDetail: string
  retryHint: string | null
}

export interface HealthSummary {
  overall: 'ok' | 'warn' | 'error'
  checkedAt: string
  items: HealthItem[]
}

/** 获取系统健康中心总览 */
export async function getHealthSummary(): Promise<HealthSummary> {
  const response = await request.get<ApiResponse<HealthSummary>>('/health-center/summary')
  return response.data.data
}
