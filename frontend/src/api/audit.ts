import request, { type ApiResponse, type PageResponse } from './request'

export interface OperationLog {
  id: number | string
  tenantId: number | string
  userId: number | string
  username: string
  module: string
  operation: string
  description: string
  requestMethod: string
  requestUrl: string
  requestParams: string
  responseStatus: number
  ipAddress: string
  userAgent: string
  executionTime: number
  createdAt: string
}

export async function getOperationLogs(params?: {
  pageNo?: number
  pageSize?: number
  module?: string
  operation?: string
  userId?: number
}): Promise<PageResponse<OperationLog>> {
  const response = await request.get<ApiResponse<PageResponse<OperationLog>>>('/operation-logs', {
    params: {
      pageNo: params?.pageNo || 1,
      pageSize: params?.pageSize || 10,
      module: params?.module || undefined,
      operation: params?.operation || undefined,
      userId: params?.userId ?? undefined
    }
  })
  return response.data.data
}
