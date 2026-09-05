import request, { type ApiResponse } from './request'
import type { OmnichannelPlatform } from './omnichannel'

export type PlatformConfigUpdate = Partial<Omit<OmnichannelPlatform, 'platform' | 'clientSecretConfigured' | 'updatedAt'>> & { clientSecret?: string }

export async function listPlatformPublishingConfigs() {
  const response = await request.get<ApiResponse<OmnichannelPlatform[]>>('/platform/omnichannel/platforms')
  return response.data.data || []
}
export async function updatePlatformPublishingConfig(platform: string, data: PlatformConfigUpdate) {
  const response = await request.put<ApiResponse<OmnichannelPlatform>>(`/platform/omnichannel/platforms/${platform}`, data)
  return response.data.data
}
