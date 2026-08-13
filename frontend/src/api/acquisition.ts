import request, { type ApiResponse } from './request'

export type CampaignType = 'keyword' | 'local' | 'industry' | 'watchlist'
export interface AcquisitionCampaign {
  id: number; name: string; type: CampaignType; platform: string; keywords?: string; city?: string;
  radiusKm?: number; targetIndustry?: string; watchAccounts?: string; messageTemplate?: string;
  autoReplyEnabled: boolean; status: string; createdAt: string
}
export interface AcquisitionLead {
  id: number; campaignId: number; campaignName: string; platform: string; sourceType: string;
  sourceUrl?: string; publicHandle?: string; displayName?: string; publicContent: string;
  intentScore: number; intentLevel: string; intentReason: string; outreachStatus: string;
  consentStatus: string; createdAt: string
}
export interface PlatformCapability { platform: string; label: string; status: string; note: string }
export interface TenantAcquisitionPlatform {
  platform: string; label: string; enabled: boolean; templateReady: boolean; status: string;
  appIdMasked?: string; secretConfigured: boolean; externalAccountName?: string;
  authorizedAt?: string; expiresAt?: string; errorMessage?: string; callbackUrl: string; integrationNote?: string
}
export interface AcquisitionPlatformTemplate {
  platform: string; label: string; enabled: boolean; authorizationUrl?: string; tokenUrl?: string; scopes?: string;
  tokenMethod: 'GET' | 'POST'; officialDocUrl?: string; integrationNote?: string;
  clientIdParameter: string; clientSecretParameter: string; accessTokenField: string;
  refreshTokenField: string; expiresInField: string; ready: boolean
}
export interface AcquisitionOverview {
  campaignCount: number; activeCampaignCount: number; leadCount: number; highIntentCount: number;
  approvedCount: number; repliedCount: number; campaigns: AcquisitionCampaign[]; leads: AcquisitionLead[];
  platforms: PlatformCapability[]
}
export interface CampaignPayload {
  name: string; type: CampaignType; platform: string; keywords?: string; city?: string; radiusKm?: number;
  targetIndustry?: string; watchAccounts?: string; messageTemplate?: string; autoReplyEnabled?: boolean
}
export interface OutreachScriptResult { scripts: string[] }
export interface LeadReanalyzeResult { intentScore: number; intentLevel: string; intentReason: string }

export async function getAcquisitionOverview() {
  const res = await request.get<ApiResponse<AcquisitionOverview>>('/acquisition/overview')
  return res.data.data
}
export async function createAcquisitionCampaign(payload: CampaignPayload) {
  const res = await request.post<ApiResponse<AcquisitionCampaign>>('/acquisition/campaigns', payload)
  return res.data.data
}
export async function updateAcquisitionCampaignStatus(id: number, status: string) {
  const res = await request.post<ApiResponse<AcquisitionCampaign>>(`/acquisition/campaigns/${id}/status`, { status })
  return res.data.data
}
export async function approveAcquisitionLead(id: number, content: string) {
  const res = await request.post<ApiResponse<AcquisitionLead>>(`/acquisition/leads/${id}/approve`, { content })
  return res.data.data
}
export async function generateLeadOutreachScript(id: number, intention?: string) {
  const res = await request.post<ApiResponse<OutreachScriptResult>>(`/acquisition/leads/${id}/outreach-script`, intention ? { intention } : {})
  return res.data.data
}
export async function reanalyzeAcquisitionLead(id: number) {
  const res = await request.post<ApiResponse<LeadReanalyzeResult>>(`/acquisition/leads/${id}/reanalyze`)
  return res.data.data
}
export async function listTenantAcquisitionPlatforms() {
  const res = await request.get<ApiResponse<TenantAcquisitionPlatform[]>>('/acquisition/platforms')
  return res.data.data
}
export async function saveTenantPlatformCredential(platform: string, data: { appId: string; appSecret: string }) {
  const res = await request.put<ApiResponse<TenantAcquisitionPlatform>>(`/acquisition/platforms/${platform}/credentials`, data)
  return res.data.data
}
export async function startTenantPlatformAuthorization(platform: string) {
  const res = await request.post<ApiResponse<{ authorizationUrl: string }>>(`/acquisition/platforms/${platform}/authorize`)
  return res.data.data
}
export async function disconnectTenantPlatform(platform: string) {
  await request.delete(`/acquisition/platforms/${platform}/connection`)
}
export async function listPlatformAcquisitionTemplates() {
  const res = await request.get<ApiResponse<AcquisitionPlatformTemplate[]>>('/platform/acquisition-platforms')
  return res.data.data
}
export async function updatePlatformAcquisitionTemplate(platform: string, data: Partial<AcquisitionPlatformTemplate>) {
  const res = await request.put<ApiResponse<AcquisitionPlatformTemplate>>(`/platform/acquisition-platforms/${platform}`, data)
  return res.data.data
}
