import request, { type ApiResponse, type PageResponse } from './request'

export interface SiteConfig {
  id: number
  tenantId: number
  domain: string
  siteName: string
  siteDescription: string
  logoUrl: string
  faviconUrl: string
  seoKeywords: string
  seoDescription: string
  socialLinks: string
  contactInfo: string
  customCss: string
  customJs: string
  isActive: boolean
  createdAt: string
  updatedAt: string
}

export interface SiteConfigCreateRequest {
  siteName: string
  domain?: string
  siteDescription?: string
  logoUrl?: string
  faviconUrl?: string
  seoKeywords?: string
  seoDescription?: string
  socialLinks?: string
  contactInfo?: string
  customCss?: string
  customJs?: string
  isActive?: boolean
}

export interface SiteConfigUpdateRequest extends Partial<SiteConfigCreateRequest> {}

export async function getSiteConfigs(params?: {
  pageNo?: number
  pageSize?: number
  isActive?: boolean
}): Promise<PageResponse<SiteConfig>> {
  const response = await request.get<ApiResponse<PageResponse<SiteConfig>>>('/site-configs', {
    params: {
      pageNo: params?.pageNo || 1,
      pageSize: params?.pageSize || 10,
      isActive: params?.isActive
    }
  })
  return response.data.data
}

export async function getCurrentSiteConfig(): Promise<SiteConfig> {
  const response = await request.get<ApiResponse<SiteConfig>>('/site-configs/current')
  return response.data.data
}

export async function getSiteConfigById(id: number): Promise<SiteConfig> {
  const response = await request.get<ApiResponse<SiteConfig>>(`/site-configs/${id}`)
  return response.data.data
}

export async function createSiteConfig(data: SiteConfigCreateRequest): Promise<SiteConfig> {
  const response = await request.post<ApiResponse<SiteConfig>>('/site-configs', data)
  return response.data.data
}

export async function updateSiteConfig(id: number, data: SiteConfigUpdateRequest): Promise<SiteConfig> {
  const response = await request.put<ApiResponse<SiteConfig>>(`/site-configs/${id}`, data)
  return response.data.data
}

export async function deleteSiteConfig(id: number): Promise<void> {
  await request.delete<ApiResponse<void>>(`/site-configs/${id}`)
}

export default {
  getSiteConfigs,
  getCurrentSiteConfig,
  getSiteConfigById,
  createSiteConfig,
  updateSiteConfig,
  deleteSiteConfig
}
