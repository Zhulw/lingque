import request, { type ApiResponse } from './request'

export interface GeoLocale {
  id: number
  locale: string
  language: string
  region: string
  targetEnginesJson: string
  keywordsJson: string
  isActive: boolean
  createdAt: string
}

export interface GeoLocaleCreateRequest {
  locale: string
  language: string
  region?: string
  targetEngines: string[]
  keywords: string[]
}

export interface CrossBorderRun {
  id: number
  localeId: number
  locale: string
  status: string
  visibilityScore: number
  brandMentionRate: number
  recommendRate: number
  totalQueries: number
  successQueries: number
  aiSuggestion: string
  createdAt: string
  completedAt?: string
}

export interface CrossBorderRunRequest {
  localeId: number
  brandName?: string
  industry?: string
}

export const languageOptions = [
  { value: 'zh', label: '中文' },
  { value: 'en', label: 'English' },
  { value: 'ja', label: '日本語' },
  { value: 'ko', label: '한국어' },
  { value: 'es', label: 'Español' }
]

export const engineOptions = [
  { value: 'chatgpt', label: 'ChatGPT' },
  { value: 'perplexity', label: 'Perplexity' },
  { value: 'gemini', label: 'Google Gemini' },
  { value: 'copilot', label: 'Microsoft Copilot' }
]

export async function getGeoLocales(): Promise<GeoLocale[]> {
  const res = await request.get<ApiResponse<GeoLocale[]>>('/cross-border/locales')
  return res.data.data
}

export async function createGeoLocale(data: GeoLocaleCreateRequest): Promise<GeoLocale> {
  const res = await request.post<ApiResponse<GeoLocale>>('/cross-border/locales', data)
  return res.data.data
}

export async function runCrossBorderDetection(data: CrossBorderRunRequest): Promise<CrossBorderRun> {
  const res = await request.post<ApiResponse<CrossBorderRun>>('/cross-border/run', data)
  return res.data.data
}

export async function getCrossBorderReports(): Promise<CrossBorderRun[]> {
  const res = await request.get<ApiResponse<CrossBorderRun[]>>('/cross-border/reports')
  return res.data.data
}

export async function getLocaleCount(): Promise<number> {
  const res = await request.get<ApiResponse<number>>('/cross-border/locale-count')
  return res.data.data
}

export interface RegionEngineInfo {
  region: string
  engines: string[]
}

export async function getRegionalEngines(): Promise<RegionEngineInfo[]> {
  const res = await request.get<ApiResponse<RegionEngineInfo[]>>('/cross-border/regional-engines')
  return res.data.data
}

export async function getRecommendedEngines(region?: string, locale?: string): Promise<string[]> {
  const params: Record<string, string> = {}
  if (region) params.region = region
  if (locale) params.locale = locale
  const res = await request.get<ApiResponse<string[]>>('/cross-border/regional-engines/recommend', { params })
  return res.data.data
}
