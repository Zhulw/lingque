import request, { type ApiResponse } from './request'

export type PlanFrequency = 'HOURLY' | 'DAILY' | 'WEEKLY' | 'MONTHLY'

export interface MonitoringPlan {
  id: number
  name: string
  brandName: string
  brandDomain?: string
  questions: string[]
  providers: string[]
  frequency: PlanFrequency
  enabled: boolean
  lastRunAt?: string
  nextRunAt?: string
  lastTaskId?: number
  lastRunStatus?: string
  lastCoverageRate?: number
  errorMessage?: string
  createdAt?: string
  updatedAt?: string
}

export interface MonitoringPlanCreateRequest {
  name: string
  brandName: string
  brandDomain?: string
  questions: string[]
  providers: string[]
  frequency: PlanFrequency
  enabled?: boolean
}

export interface MonitoringPlanUpdateRequest extends MonitoringPlanCreateRequest {}

export interface MarketSetting {
  countries: string[]
  languages: string[]
  priorityCountries: string[]
  targetUsers?: string
  industry?: string
  goals?: string
}

export interface MarketSettingUpdateRequest {
  countries?: string[]
  languages?: string[]
  priorityCountries?: string[]
  targetUsers?: string
  industry?: string
  goals?: string
}

export async function listMonitoringPlans(): Promise<MonitoringPlan[]> {
  const response = await request.get<ApiResponse<MonitoringPlan[]>>('/monitoring/plans')
  return response.data.data
}

export async function getMonitoringPlan(id: number): Promise<MonitoringPlan> {
  const response = await request.get<ApiResponse<MonitoringPlan>>(`/monitoring/plans/${id}`)
  return response.data.data
}

export async function createMonitoringPlan(data: MonitoringPlanCreateRequest): Promise<MonitoringPlan> {
  const response = await request.post<ApiResponse<MonitoringPlan>>('/monitoring/plans', data)
  return response.data.data
}

export async function updateMonitoringPlan(id: number, data: MonitoringPlanUpdateRequest): Promise<MonitoringPlan> {
  const response = await request.put<ApiResponse<MonitoringPlan>>(`/monitoring/plans/${id}`, data)
  return response.data.data
}

export async function deleteMonitoringPlan(id: number): Promise<void> {
  await request.delete<ApiResponse<void>>(`/monitoring/plans/${id}`)
}

/** 立即执行一次监测 */
export async function runMonitoringPlan(id: number): Promise<MonitoringPlan> {
  const response = await request.post<ApiResponse<MonitoringPlan>>(`/monitoring/plans/${id}/run`)
  return response.data.data
}

export async function getMarketSetting(): Promise<MarketSetting> {
  const response = await request.get<ApiResponse<MarketSetting>>('/monitoring/market-setting')
  return response.data.data
}

export async function updateMarketSetting(data: MarketSettingUpdateRequest): Promise<MarketSetting> {
  const response = await request.put<ApiResponse<MarketSetting>>('/monitoring/market-setting', data)
  return response.data.data
}
