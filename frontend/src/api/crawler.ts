import request, { type ApiResponse, type PageResponse } from './request'
import { getToken } from './request'

export interface CrawlerProgressEvent {
  taskId: string
  stage: string
  percent: number
  status: string
  message: string
}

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
  sentimentType: string
  isCoreRecommendation: boolean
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
  completedQueries?: number
  indexedCount: number
  notIndexedCount: number
  coverageRate: number
  progress?: number
  progressStage?: string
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

export function getCrawlerProgressSseUrl(taskId: number | string): string {
  return `/api/v1/crawler/tasks/${taskId}/progress?access_token=${encodeURIComponent(getToken() || '')}`
}

export async function exportCrawlerResults(taskId: number): Promise<CrawlerResult[]> {
  const response = await request.get<ApiResponse<CrawlerResult[]>>(
    `/crawler/tasks/${taskId}/export`
  )
  return response.data.data
}

// ─── 检测报告 ────────────────────────────────────────

import type { CrawlerReportSummary } from '@/views/crawler/types/CrawlerReportTypes'

export async function getReport(taskId: number): Promise<CrawlerReportSummary> {
  const response = await request.get<ApiResponse<CrawlerReportSummary>>(`/crawler/tasks/${taskId}/report`)
  return response.data.data
}

export async function deleteCrawlerTask(id: number): Promise<void> {
  await request.delete(`/crawler/tasks/${id}`)
}
