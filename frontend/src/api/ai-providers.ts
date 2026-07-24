import request, { type ApiResponse } from './request'

export interface AiProviderConfig {
  code: string
  name: string
  icon: string
  enabled: boolean
  baseUrl: string
  model: string
  apiKeyStatus: 'configured' | 'not_configured'
  timeoutSeconds: number
  maxRetries: number
  dailyLimit: number
  concurrencyLimit: number
}

export interface ProviderUpdateRequest {
  enabled?: boolean
  baseUrl?: string
  model?: string
  apiKey?: string
  timeoutSeconds?: number
  maxRetries?: number
  dailyLimit?: number
}

export async function listAiProviders(): Promise<AiProviderConfig[]> {
  const response = await request.get<ApiResponse<AiProviderConfig[]>>('/ai-providers')
  return response.data.data
}

export async function getAiProvider(code: string): Promise<AiProviderConfig> {
  const response = await request.get<ApiResponse<AiProviderConfig>>(`/ai-providers/${code}`)
  return response.data.data
}

export async function updateAiProvider(code: string, data: ProviderUpdateRequest): Promise<AiProviderConfig> {
  const response = await request.put<ApiResponse<AiProviderConfig>>(`/ai-providers/${code}`, data)
  return response.data.data
}

export async function testAiProvider(code: string): Promise<{ available: boolean; apiKeyConfigured: boolean }> {
  const response = await request.post<ApiResponse<{ available: boolean; apiKeyConfigured: boolean }>>(`/ai-providers/${code}/test`)
  return response.data.data
}

export default {
  listAiProviders,
  getAiProvider,
  updateAiProvider,
  testAiProvider
}
