import type { SiteConfig, SiteConfigCreateRequest } from '@/api/site'

export function createDefaultSiteForm(): SiteConfigCreateRequest {
  return {
    siteName: '',
    domain: '',
    siteDescription: '',
    logoUrl: '',
    faviconUrl: '',
    seoKeywords: '',
    seoDescription: '',
    socialLinks: '',
    contactInfo: '',
    customCss: '',
    customJs: '',
    isActive: true
  }
}

export function siteToForm(site: SiteConfig): SiteConfigCreateRequest {
  return {
    siteName: site.siteName,
    domain: site.domain,
    siteDescription: site.siteDescription,
    logoUrl: site.logoUrl,
    faviconUrl: site.faviconUrl,
    seoKeywords: site.seoKeywords,
    seoDescription: site.seoDescription,
    socialLinks: site.socialLinks,
    contactInfo: site.contactInfo,
    customCss: site.customCss,
    customJs: site.customJs,
    isActive: site.isActive
  }
}

export function formatDate(date?: string) {
  if (!date) return '-'
  return date.replace('T', ' ').slice(0, 10)
}
