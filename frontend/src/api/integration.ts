import request, { type ApiResponse } from './request'

export interface IntegrationConfig {
  id: number | string
  tenantId: number | string
  userId: number | string
  type: string
  name: string
  enabled: boolean
  config: Record<string, any>
  status: string
  lastTestAt?: string
  lastTestMessage?: string
  createdAt?: string
  updatedAt?: string
}

export interface IntegrationConfigRequest {
  type: string
  name: string
  enabled: boolean
  config: Record<string, any>
}

export async function getIntegrations(): Promise<IntegrationConfig[]> {
  const response = await request.get<ApiResponse<IntegrationConfig[]>>('/integrations')
  return response.data.data
}

export async function createIntegration(data: IntegrationConfigRequest): Promise<IntegrationConfig> {
  const response = await request.post<ApiResponse<IntegrationConfig>>('/integrations', data)
  return response.data.data
}

export async function updateIntegration(id: number | string, data: IntegrationConfigRequest): Promise<IntegrationConfig> {
  const response = await request.put<ApiResponse<IntegrationConfig>>(`/integrations/${id}`, data)
  return response.data.data
}

export async function deleteIntegration(id: number | string): Promise<void> {
  await request.delete(`/integrations/${id}`)
}

export async function testIntegration(id: number | string): Promise<IntegrationConfig> {
  const response = await request.post<ApiResponse<IntegrationConfig>>(`/integrations/${id}/test`)
  return response.data.data
}
