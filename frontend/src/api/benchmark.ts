import request, { type ApiResponse } from './request'

export interface BenchmarkOpportunity {
  question: string
  intent: string
  missingCount: number
  answerCount: number
  aiAnswerSample: string
  articleId: number | null
  articleTitle: string | null
  articleStatus: string | null
  type: 'CONTENT_GAP' | 'CONTENT_MISSING'
  suggestion: string
}

export interface BenchmarkGap {
  title: string
  detail: string
}

export interface BenchmarkAnalysis {
  question: string
  gaps: BenchmarkGap[]
  suggestion: string
  recommendedTitle: string
  recommendedSummary: string
  keywords: string[]
  provider: string
  fallback: boolean
}

export interface BenchmarkApplyResult {
  articleId: number
  title: string
  summary: string
  keywords: string
  status: string
}

export async function getBenchmarkOpportunities(limit = 20) {
  const response = await request.get<ApiResponse<BenchmarkOpportunity[]>>('/benchmark/opportunities', {
    params: { limit }
  })
  return response.data.data
}

export async function analyzeBenchmark(question: string, articleId?: number) {
  const response = await request.post<ApiResponse<BenchmarkAnalysis>>('/benchmark/analyze', null, {
    params: { question, articleId }
  })
  return response.data.data
}

export async function applyBenchmarkRewrite(payload: {
  articleId: number
  title?: string
  summary?: string
  keywords?: string[]
}) {
  const response = await request.post<ApiResponse<BenchmarkApplyResult>>('/benchmark/apply', payload)
  return response.data.data
}
