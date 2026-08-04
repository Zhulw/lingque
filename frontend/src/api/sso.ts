import request, { type ApiResponse } from './request'

export interface SsoConfig {
  id: number | string
  tenantId: number | string
  providerName: string
  providerType: string
  clientId: string
  enabled: boolean
  autoCreateUser: boolean
  authorizationUri: string
  tokenUri: string
  userinfoUri: string
  scopes: string
  createdAt?: string
  updatedAt?: string
}

export interface SsoConfigRequest {
  providerName: string
  providerType: string
  clientId: string
  clientSecret?: string
  authorizationUri: string
  tokenUri: string
  userinfoUri: string
  scopes?: string
  enabled: boolean
  autoCreateUser: boolean
}

export interface SsoProviderInfo {
  providerName: string
  providerType: string
  authorizeUrl: string
}

export async function getSsoConfigs(): Promise<SsoConfig[]> {
  const response = await request.get<ApiResponse<SsoConfig[]>>('/sso-configs')
  return response.data.data
}

export async function createSsoConfig(data: SsoConfigRequest): Promise<SsoConfig> {
  const response = await request.post<ApiResponse<SsoConfig>>('/sso-configs', data)
  return response.data.data
}

export async function updateSsoConfig(id: number | string, data: SsoConfigRequest): Promise<SsoConfig> {
  const response = await request.put<ApiResponse<SsoConfig>>(`/sso-configs/${id}`, data)
  return response.data.data
}

export async function deleteSsoConfig(id: number | string): Promise<void> {
  await request.delete(`/sso-configs/${id}`)
}

export async function getSsoProviders(): Promise<SsoProviderInfo[]> {
  const response = await request.get<ApiResponse<SsoProviderInfo[]>>('/sso/providers')
  return response.data.data
}
