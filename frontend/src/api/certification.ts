import request, { type ApiResponse, type PageResponse } from './request'

export type EnterpriseCertificationStatus =
  | 'UNVERIFIED'
  | 'PENDING'
  | 'APPROVED'
  | 'REJECTED'

export interface EnterpriseCertification {
  id: string | null
  tenantId: string
  tenantName: string
  companyName: string | null
  unifiedSocialCreditCode: string | null
  legalRepresentative: string | null
  enterpriseType: string | null
  registeredCapital: string | null
  establishedDate: string | null
  registeredAddress: string | null
  businessScope: string | null
  registrationAuthority: string | null
  licenseFileId: string | null
  licenseFileName: string | null
  licenseFileType: string | null
  licenseDownloadUrl: string | null
  licenseThumbnailUrl: string | null
  status: EnterpriseCertificationStatus
  rejectReason: string | null
  submittedAt: string | null
  reviewedAt: string | null
  createdAt: string | null
  updatedAt: string | null
  submittedBy: string | null
  submitterRole: string | null
}

export interface EnterpriseCertificationSubmitRequest {
  companyName: string
  unifiedSocialCreditCode: string
  legalRepresentative: string
  enterpriseType: string
  registeredCapital?: string
  establishedDate: string
  registeredAddress: string
  businessScope: string
  registrationAuthority: string
  licenseFileId: string
}

export interface EnterpriseCertificationReviewRequest {
  status: 'APPROVED' | 'REJECTED'
  rejectReason?: string
}

export async function getCurrentEnterpriseCertification() {
  const response = await request.get<ApiResponse<EnterpriseCertification>>(
    '/enterprise-certifications/current'
  )
  return response.data.data
}

export async function submitEnterpriseCertification(
  data: EnterpriseCertificationSubmitRequest
) {
  const response = await request.post<ApiResponse<EnterpriseCertification>>(
    '/enterprise-certifications/submit',
    data
  )
  return response.data.data
}

export async function getEnterpriseCertificationsForReview(params?: {
  pageNo?: number
  pageSize?: number
  status?: Exclude<EnterpriseCertificationStatus, 'UNVERIFIED'>
  keyword?: string
}) {
  const response = await request.get<ApiResponse<PageResponse<EnterpriseCertification>>>(
    '/enterprise-certifications/admin',
    { params }
  )
  return response.data.data
}

export async function reviewEnterpriseCertification(
  id: string,
  data: EnterpriseCertificationReviewRequest
) {
  const response = await request.put<ApiResponse<EnterpriseCertification>>(
    `/enterprise-certifications/${id}/review`,
    data
  )
  return response.data.data
}

export async function promoteEnterpriseCertification(id: string) {
  const response = await request.put<ApiResponse<EnterpriseCertification>>(
    `/enterprise-certifications/${id}/promote`
  )
  return response.data.data
}

export async function getEnterpriseCertificationLicenseForReview(id: string) {
  const response = await request.get<Blob>(
    `/enterprise-certifications/${id}/license`,
    { responseType: 'blob' }
  )
  return response.data
}
