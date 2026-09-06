import request, { type ApiResponse } from './request'

export interface OmnichannelPlatform {
  platform: string
  displayName: string
  enabled: boolean
  capability: 'DIRECT' | 'ASSISTED' | string
  capabilityNote: string
  docsUrl?: string
  authUrl?: string
  tokenUrl?: string
  apiBaseUrl?: string
  clientId?: string
  clientSecretConfigured: boolean
  scopes?: string
  clientIdParam?: string
  clientSecretParam?: string
  codeParam?: string
  accessTokenPath?: string
  refreshTokenPath?: string
  openIdPath?: string
  expiresInPath?: string
  maxAccountsPerTenant: number
  updatedAt?: string
}

export interface OmnichannelAccount {
  id: string
  platform: string
  platformName: string
  accountName: string
  externalAccountId?: string
  authorizationMode: 'OAUTH' | 'QR_SCAN' | 'ASSISTED' | 'LOCAL_ASSISTED' | string
  authStatus: 'READY' | 'PENDING' | 'ERROR' | 'AUTH_REQUIRED' | string
  expiresAt?: string
  lastCheckedAt?: string
  lastError?: string
  createdAt?: string
}

export interface OmnichannelDelivery {
  id: string
  accountId: string
  platform: string
  accountName: string
  status: string
  publishUrl?: string
  externalId?: string
  assistPayload?: Record<string, any>
  errorCode?: string
  errorMessage?: string
  attempts: number
  nextRetryAt?: string
  confirmedAt?: string
  updatedAt?: string
}

export interface OmnichannelJob {
  id: string
  articleId: string
  title: string
  scheduleAt: string
  status: string
  riskConfirmed: boolean
  successCount: number
  failedCount: number
  assistedCount: number
  startedAt?: string
  finishedAt?: string
  createdAt?: string
  deliveries: OmnichannelDelivery[]
}

export interface AssistantPairing {
  pairingId: string
  pairingToken: string
  platform: string
  platformName: string
  status: 'WAITING' | 'READY' | 'ERROR' | 'EXPIRED' | string
  officialUrl: string
  expiresAt: string
  accountId: string
  lastError?: string
}

export interface AssistantPairingStatus {
  pairingId: string
  platform: string
  platformName: string
  status: 'WAITING' | 'READY' | 'ERROR' | 'EXPIRED' | string
  officialUrl: string
  expiresAt: string
  accountId?: string
  account?: OmnichannelAccount
  lastError?: string
}

export async function listOmnichannelPlatforms() {
  const response = await request.get<ApiResponse<OmnichannelPlatform[]>>('/publishing/omnichannel/platforms')
  return response.data.data || []
}

export async function listOmnichannelAccounts() {
  const response = await request.get<ApiResponse<OmnichannelAccount[]>>('/publishing/omnichannel/accounts')
  return response.data.data || []
}

export async function startOmnichannelOAuth(platform: string) {
  const response = await request.get<ApiResponse<{ authorizeUrl: string }>>(`/publishing/omnichannel/oauth/${platform.toLowerCase()}/start`)
  return response.data.data
}

export async function createAssistedAccount(data: { platform: string; accountName: string }) {
  const response = await request.post<ApiResponse<OmnichannelAccount>>('/publishing/omnichannel/accounts/assisted', data)
  return response.data.data
}

export async function createAssistantPairing(data: { platform: string; accountName: string; accountId?: string }) {
  const response = await request.post<ApiResponse<AssistantPairing>>('/publishing/omnichannel/assistant/pairings', data)
  return response.data.data
}

export async function deleteOmnichannelAccount(id: string) {
  await request.delete<ApiResponse<void>>(`/publishing/omnichannel/accounts/${id}`)
}

export async function getAssistantPairing(pairingId: string) {
  const response = await request.get<ApiResponse<AssistantPairingStatus>>(`/publishing/omnichannel/assistant/pairings/${pairingId}`)
  return response.data.data
}

export async function checkOmnichannelAccount(id: string) {
  await request.post<ApiResponse<void>>(`/publishing/omnichannel/accounts/${id}/check`)
}

// Article IDs are generated as 64-bit Snowflake/IdWorker values. Keep them as
// strings in the browser so JavaScript never rounds them past MAX_SAFE_INTEGER.
export async function createOmnichannelJob(data: { articleId: string; accountIds: string[]; scheduleAt?: string; riskConfirmed: boolean }) {
  const response = await request.post<ApiResponse<OmnichannelJob>>('/publishing/omnichannel/jobs', data)
  return response.data.data
}

export async function getOmnichannelJob(id: string) {
  const response = await request.get<ApiResponse<OmnichannelJob>>(`/publishing/omnichannel/jobs/${id}`)
  return response.data.data
}

export async function retryOmnichannelJob(id: string) {
  const response = await request.post<ApiResponse<OmnichannelJob>>(`/publishing/omnichannel/jobs/${id}/retry`)
  return response.data.data
}

export async function confirmOmnichannelDelivery(id: string, publishUrl: string) {
  const response = await request.post<ApiResponse<OmnichannelJob>>(`/publishing/omnichannel/deliveries/${id}/confirm`, null, { params: { publishUrl } })
  return response.data.data
}
