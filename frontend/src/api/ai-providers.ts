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
  /** 当前生效 Key 来源：PERSONAL 个人 / COMPANY 公司共享 / PLATFORM 平台兜底 / NONE 未配置 */
  keySource?: 'PERSONAL' | 'COMPANY' | 'PLATFORM' | 'NONE'
}

export interface ProviderUpdateRequest {
  enabled?: boolean
  baseUrl?: string
  model?: string
  apiKey?: string
  timeoutSeconds?: number
  maxRetries?: number
  dailyLimit?: number
  concurrencyLimit?: number
  sharedToCompany?: boolean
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

export interface TestProviderResponse {
  code: string
  available: boolean
  message?: string
  apiKeyConfigured?: boolean
  resultCode?: string
  latencyMs?: number
  testedAt?: string
  httpStatus?: number
}

export async function testAiProvider(code: string, data?: ProviderUpdateRequest): Promise<TestProviderResponse> {
  const response = await request.post<ApiResponse<TestProviderResponse>>(`/ai-providers/${code}/test`, data || {})
  return response.data.data
}

export async function listPlatformAiProviders(): Promise<AiProviderConfig[]> {
  const response = await request.get<ApiResponse<AiProviderConfig[]>>('/platform/ai-providers')
  return response.data.data
}

export async function updatePlatformAiProvider(code: string, data: ProviderUpdateRequest): Promise<AiProviderConfig> {
  const response = await request.put<ApiResponse<AiProviderConfig>>(`/platform/ai-providers/${code}`, data)
  return response.data.data
}

export default {
  listAiProviders,
  getAiProvider,
  updateAiProvider,
  testAiProvider
}
