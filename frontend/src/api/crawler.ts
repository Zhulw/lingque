import request, { type ApiResponse, type PageResponse } from './request'

export interface CrawlerResult {
  id: number
  taskId: number
  provider: string
  model: string
  question: string
  answer: string
  brandMentioned: boolean
  mentionCount: number
  rankPosition: number | null
  answerLength: number
  durationMs: number
  status: string
  errorMessage: string | null
  createdAt: string
}

export interface CrawlerTask {
  id: number
  name: string
  brandName: string
  brandDomain: string
  questions: string[]
  providers: string[]
  status: string
  totalQueries: number
  indexedCount: number
  notIndexedCount: number
  coverageRate: number
  errorMessage: string | null
  createdAt: string
  updatedAt: string
}

export interface CrawlerTaskCreateRequest {
  name: string
  brandName: string
  brandDomain?: string
  questions: string[]
  providers?: string[]
}

export async function createCrawlerTask(
  data: CrawlerTaskCreateRequest
): Promise<CrawlerTask> {
  const response = await request.post<ApiResponse<CrawlerTask>>('/crawler/tasks', data)
  return response.data.data
}

export async function getCrawlerTasks(
  pageNo: number = 1,
  pageSize: number = 10
): Promise<PageResponse<CrawlerTask>> {
  const response = await request.get<ApiResponse<PageResponse<CrawlerTask>>>(
    '/crawler/tasks',
    { params: { pageNo, pageSize } }
  )
  return response.data.data
}

export async function getCrawlerTask(id: number): Promise<CrawlerTask> {
  const response = await request.get<ApiResponse<CrawlerTask>>(`/crawler/tasks/${id}`)
  return response.data.data
}

export async function getCrawlerResults(taskId: number): Promise<CrawlerResult[]> {
  const response = await request.get<ApiResponse<CrawlerResult[]>>(
    `/crawler/tasks/${taskId}/results`
  )
  return response.data.data
}
