import request, { type ApiResponse, type PageResponse } from './request'

export interface Automation {
  id: number
  tenantId: number
  name: string
  description: string
  triggerType: string
  triggerConfig: string
  actionType: string
  actionConfig: string
  status: string
  lastRunAt: string
  nextRunAt: string
  runCount: number
  successCount: number
  failCount: number
  createdAt: string
  updatedAt: string
}

export interface AutomationRunRecord {
  id: number
  automationId: number
  status: string
  startAt: string
  endAt: string
  duration: number
  result: string
  errorMessage: string
  createdAt: string
}

export interface AutomationCreateRequest {
  name: string
  description?: string
  triggerType: string
  triggerConfig?: string
  actionType: string
  actionConfig?: string
  status?: string
}

export interface AutomationUpdateRequest extends Partial<AutomationCreateRequest> {}

export async function getAutomations(params?: {
  pageNo?: number
  pageSize?: number
  status?: string
}): Promise<PageResponse<Automation>> {
  const response = await request.get<ApiResponse<PageResponse<Automation>>>('/automations', {
    params: {
      pageNo: params?.pageNo || 1,
      pageSize: params?.pageSize || 10,
      status: params?.status
    }
  })
  return response.data.data
}

export async function getAutomationById(id: number): Promise<Automation> {
  const response = await request.get<ApiResponse<Automation>>(`/automations/${id}`)
  return response.data.data
}

export async function createAutomation(data: AutomationCreateRequest): Promise<Automation> {
  const response = await request.post<ApiResponse<Automation>>('/automations', data)
  return response.data.data
}

export async function updateAutomation(id: number, data: AutomationUpdateRequest): Promise<Automation> {
  const response = await request.put<ApiResponse<Automation>>(`/automations/${id}`, data)
  return response.data.data
}

export async function deleteAutomation(id: number): Promise<void> {
  await request.delete<ApiResponse<void>>(`/automations/${id}`)
}

export async function executeAutomation(id: number): Promise<AutomationRunRecord> {
  const response = await request.post<ApiResponse<AutomationRunRecord>>(`/automations/${id}/execute`)
  return response.data.data
}

export async function enableAutomation(id: number): Promise<Automation> {
  const response = await request.post<ApiResponse<Automation>>(`/automations/${id}/enable`)
  return response.data.data
}

export async function disableAutomation(id: number): Promise<Automation> {
  const response = await request.post<ApiResponse<Automation>>(`/automations/${id}/disable`)
  return response.data.data
}

export async function getAutomationHistory(id: number, params?: {
  pageNo?: number
  pageSize?: number
}): Promise<PageResponse<AutomationRunRecord>> {
  const response = await request.get<ApiResponse<PageResponse<AutomationRunRecord>>>(`/automations/${id}/history`, {
    params: {
      pageNo: params?.pageNo || 1,
      pageSize: params?.pageSize || 10
    }
  })
  return response.data.data
}

export default {
  getAutomations,
  getAutomationById,
  createAutomation,
  updateAutomation,
  deleteAutomation,
  executeAutomation,
  enableAutomation,
  disableAutomation,
  getAutomationHistory
}
