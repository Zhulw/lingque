import request, { type ApiResponse, type PageResponse } from './request'

export interface CurrentTenant {
  id: string
  name: string
  shortName?: string
  industry?: string
  contactName?: string
  contactPhone?: string
  contactEmail?: string
  status?: string
  remark?: string
  createdAt?: string
  updatedAt?: string
}

function unwrapResponse<T>(response: any): T {
  if (response && typeof response === 'object' && 'data' in response) {
    return response.data as T
  }

  return response as T
}

export async function getCurrentTenant(): Promise<CurrentTenant> {
  const response = await request.get('/tenants/current')
  return unwrapResponse<CurrentTenant>(response)
}

export async function getTenants(params?: {
  pageNo?: number
  pageSize?: number
  keyword?: string
}): Promise<PageResponse<CurrentTenant>> {
  const response = await request.get<ApiResponse<PageResponse<CurrentTenant>>>('/tenants', {
    params: {
      pageNo: params?.pageNo || 1,
      pageSize: params?.pageSize || 100,
      keyword: params?.keyword
    }
  })
  return response.data.data
}
