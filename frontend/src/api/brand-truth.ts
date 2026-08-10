import request, { type ApiResponse } from './request'

export interface BrandTruthComponent {
  key: string
  label: string
  value: number
  weight: number
  contribution: number
  explanation: string
}

export interface BrandTruthSummary {
  available: boolean
  truthHealthScore: number
  level: string
  totalClaims: number
  verifiedClaims: number
  pendingClaims: number
  overdueClaims: number
  evidenceBackedClaims: number
  criticalRiskClaims: number
  conflictingClaims: number
  protocolVersion: string
  components: BrandTruthComponent[]
  summary: string
}

export interface BrandTruthClaim {
  id: string
  category: string
  title: string
  content: string
  sourceName?: string
  sourceUrl?: string
  confidenceScore?: number
  knowledgeStatus: string
  governanceStatus: string
  riskLevel: string
  marketScope: string
  locale: string
  ownerUserId?: string
  ownerName?: string
  verifiedBy?: string
  verifierName?: string
  verifiedAt?: string
  reviewDueAt?: string
  evidenceCount: number
  citationCount: number
  conflict: boolean
  updatedAt: string
}

export interface BrandTruthReviewRequest {
  note?: string
  validDays?: number
  riskLevel?: string
  marketScope?: string
  locale?: string
}

export async function getBrandTruthSummary(): Promise<BrandTruthSummary> {
  const response = await request.get<ApiResponse<BrandTruthSummary>>('/brand-truth/summary')
  return response.data.data
}

export async function getBrandTruthClaims(params?: {
  governanceStatus?: string
  riskLevel?: string
  keyword?: string
}): Promise<BrandTruthClaim[]> {
  const response = await request.get<ApiResponse<BrandTruthClaim[]>>('/brand-truth/claims', { params })
  return response.data.data
}

export async function submitBrandTruthClaim(id: string, data: BrandTruthReviewRequest): Promise<BrandTruthClaim> {
  const response = await request.post<ApiResponse<BrandTruthClaim>>(`/brand-truth/claims/${id}/submit`, data)
  return response.data.data
}

export async function verifyBrandTruthClaim(id: string, data: BrandTruthReviewRequest): Promise<BrandTruthClaim> {
  const response = await request.post<ApiResponse<BrandTruthClaim>>(`/brand-truth/claims/${id}/verify`, data)
  return response.data.data
}

export async function rejectBrandTruthClaim(id: string, data: BrandTruthReviewRequest): Promise<BrandTruthClaim> {
  const response = await request.post<ApiResponse<BrandTruthClaim>>(`/brand-truth/claims/${id}/reject`, data)
  return response.data.data
}
