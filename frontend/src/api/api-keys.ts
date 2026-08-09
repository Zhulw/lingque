import request, { type ApiResponse } from './request'

export interface ApiKeyListItem {
  id: number | string
  keyName: string
  status: string
  rateLimit?: number | null
  createdAt: string
}

export interface ApiKeyCreated {
  id: number | string
  keyName: string
  apiKey: string
  secret?: string
  createdAt: string
}

export async function listApiKeys(): Promise<ApiKeyListItem[]> {
  const response = await request.get<ApiResponse<ApiKeyListItem[]>>('/api-keys')
  return response.data.data
}

export async function createApiKey(keyName: string): Promise<ApiKeyCreated> {
  const response = await request.post<ApiResponse<ApiKeyCreated>>('/api-keys', { keyName })
  return response.data.data
}

export async function revokeApiKey(id: number | string): Promise<void> {
  await request.delete(`/api-keys/${id}`)
}
