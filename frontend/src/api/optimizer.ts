import request, { type ApiResponse, type PageResponse } from './request'

export interface OptimizerSuggestion {
  id: number
  category: string
  priority: string
  title: string
  description: string
  action: string
  impactScore: number
  status: string
}

export interface OptimizerTask {
  id: number
  name: string
  brandName: string
  industry: string
  targetKeywords: string[]
  status: string
  overallScore: number
  suggestionCount: number
  highPriorityCount: number
  visibilityRunId: number | null
  errorMessage: string | null
  createdAt: string
  updatedAt: string
  suggestions: OptimizerSuggestion[]
}

export interface OptimizerTaskCreateRequest {
  name: string
  brandName: string
  industry?: string
  targetKeywords?: string[]
  visibilityRunId?: number
}

export async function createOptimizerTask(
  data: OptimizerTaskCreateRequest
): Promise<OptimizerTask> {
  const response = await request.post<ApiResponse<OptimizerTask>>('/optimizer/tasks', data)
  return response.data.data
}

export async function getOptimizerTasks(
  pageNo: number = 1,
  pageSize: number = 10
): Promise<PageResponse<OptimizerTask>> {
  const response = await request.get<ApiResponse<PageResponse<OptimizerTask>>>(
    '/optimizer/tasks',
    { params: { pageNo, pageSize } }
  )
  return response.data.data
}

export async function getOptimizerTask(id: number): Promise<OptimizerTask> {
  const response = await request.get<ApiResponse<OptimizerTask>>(`/optimizer/tasks/${id}`)
  return response.data.data
}

export async function getSuggestions(taskId: number): Promise<OptimizerSuggestion[]> {
  const response = await request.get<ApiResponse<OptimizerSuggestion[]>>(
    `/optimizer/tasks/${taskId}/suggestions`
  )
  return response.data.data
}

export async function updateSuggestionStatus(
  id: number,
  status: string
): Promise<void> {
  await request.put(`/optimizer/suggestions/${id}/status`, { status })
}

export interface SuggestionToTaskPayload {
  assigneeId?: number
  dueAt?: string
}

/** 采纳优化建议（已下线模块协作任务已精简，直接标记为已采纳） */
export async function acceptSuggestion(id: number): Promise<void> {
  await request.post(`/optimizer/suggestions/${id}/accept`, {})
}

export async function deleteOptimizerTask(id: number): Promise<void> {
  await request.delete(`/optimizer/tasks/${id}`)
}
