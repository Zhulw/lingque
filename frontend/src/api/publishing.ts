import request, { type ApiResponse, type PageResponse } from './request'

export interface PublishingTask {
  id: number
  tenantId: number
  articleId: number
  mediaOutletId: number
  status: string
  title: string
  content: string
  price: number
  publisherId: number
  publishUrl: string
  errorMessage: string
  supplierOrderId: string
  createdAt: string
  updatedAt: string
}

export interface PublishingTaskCreateRequest {
  articleId?: number
  mediaOutletId?: number
  title?: string
  content?: string
  price?: number
}

export interface PublishingTaskUpdateRequest extends Partial<PublishingTaskCreateRequest> {
  status?: string
  publishUrl?: string
  errorMessage?: string
}

export async function getPublishingTasks(params?: {
  pageNo?: number
  pageSize?: number
  articleId?: number
  mediaOutletId?: number
  status?: string
  keyword?: string
}): Promise<PageResponse<PublishingTask>> {
  const response = await request.get<ApiResponse<PageResponse<PublishingTask>>>('/publishing/tasks', {
    params: {
      pageNo: params?.pageNo || 1,
      pageSize: params?.pageSize || 10,
      articleId: params?.articleId,
      mediaOutletId: params?.mediaOutletId,
      status: params?.status,
      keyword: params?.keyword
    }
  })
  return response.data.data
}

export async function getPublishingTaskById(id: number): Promise<PublishingTask> {
  const response = await request.get<ApiResponse<PublishingTask>>(`/publishing/tasks/${id}`)
  return response.data.data
}

export async function createPublishingTask(data: PublishingTaskCreateRequest): Promise<PublishingTask> {
  const response = await request.post<ApiResponse<PublishingTask>>('/publishing/tasks', data)
  return response.data.data
}

export async function updatePublishingTask(id: number, data: PublishingTaskUpdateRequest): Promise<PublishingTask> {
  const response = await request.put<ApiResponse<PublishingTask>>(`/publishing/tasks/${id}`, data)
  return response.data.data
}

export async function deletePublishingTask(id: number): Promise<void> {
  await request.delete<ApiResponse<void>>(`/publishing/tasks/${id}`)
}

export default {
  getPublishingTasks,
  getPublishingTaskById,
  createPublishingTask,
  updatePublishingTask,
  deletePublishingTask
}
