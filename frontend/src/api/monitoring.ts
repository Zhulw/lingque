import request, { type ApiResponse, type PageResponse } from './request'

export interface MonitoringRecord {
  id: number
  tenantId: number
  platform: string
  mentionRate: number
  recommendRate: number
  totalMentions: number
  positiveMentions: number
  negativeMentions: number
  neutralMentions: number
  recordedAt: string
  createdAt: string
}

export interface VisibilityTestRequest {
  brandName: string
  industry?: string
  question: string
  competitors?: string[]
}

export interface VisibilityTestResult {
  brandName: string
  industry: string
  question: string
  provider: string
  model: string
  answer: string
  mentioned: boolean
  recommended: boolean
  mentionCount: number
  rankPosition: number | null
  competitorsMentioned: string[]
  visibilityScore: number
  summary: string
  testedAt: string
}

export async function testVisibility(data: VisibilityTestRequest): Promise<VisibilityTestResult> {
  const response = await request.post<ApiResponse<VisibilityTestResult>>('/visibility/test', data)
  return response.data.data
}

export async function getMonitoringSummary(): Promise<Record<string, unknown>> {
  const response = await request.get<ApiResponse<Record<string, unknown>>>('/monitoring/summary')
  return response.data.data
}

export async function getMonitoringRecords(params?: {
  pageNo?: number
  pageSize?: number
  platform?: string
}): Promise<PageResponse<MonitoringRecord>> {
  const response = await request.get<ApiResponse<PageResponse<MonitoringRecord>>>('/monitoring/records', {
    params: {
      pageNo: params?.pageNo || 1,
      pageSize: params?.pageSize || 10,
      platform: params?.platform
    }
  })
  return response.data.data
}

export async function getMonitoringRecordById(id: number): Promise<MonitoringRecord> {
  const response = await request.get<ApiResponse<MonitoringRecord>>(`/monitoring/records/${id}`)
  return response.data.data
}

export async function createMonitoringRecord(data: Partial<MonitoringRecord>): Promise<MonitoringRecord> {
  const response = await request.post<ApiResponse<MonitoringRecord>>('/monitoring/records', data)
  return response.data.data
}

export default {
  testVisibility,
  getMonitoringSummary,
  getMonitoringRecords,
  getMonitoringRecordById,
  createMonitoringRecord
}
