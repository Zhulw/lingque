import request, { type ApiResponse, type PageResponse } from './request'

export interface PlatformArticle {
  id: number
  tenantId: number
  tenantName: string | null
  authorId: number
  authorName: string | null
  title: string
  content: string
  summary: string | null
  contentType: string | null
  sourceType: string | null
  status: string
  reviewStatus: string | null
  publishStatus: string | null
  qualityScore: number | null
  tags: string | null
  keywords: string | null
  publishedPlatformCount: number
  createdAt: string
  updatedAt: string
}

export interface PlatformArticleStats {
  totalArticles: number
  publishedArticles: number
  pendingReviewArticles: number
  totalTenants: number
  totalAuthors: number
  todayArticles: number
}

export interface PlatformArticleQuery {
  keyword?: string
  tenantId?: number
  authorId?: number
  sourceType?: string
  reviewStatus?: string
  publishStatus?: string
  status?: string
  offset?: number
  limit?: number
}

export async function getPlatformArticleStats(): Promise<PlatformArticleStats> {
  const resp = await request.get<ApiResponse<PlatformArticleStats>>('/platform/content/stats')
  return resp.data.data
}

export async function getPlatformArticles(params: PlatformArticleQuery): Promise<PlatformArticle[]> {
  const resp = await request.get<ApiResponse<PlatformArticle[]>>('/platform/content/articles', { params })
  return resp.data.data
}

export async function getPlatformArticleCount(params: PlatformArticleQuery): Promise<number> {
  const resp = await request.get<ApiResponse<number>>('/platform/content/articles/count', { params })
  return resp.data.data
}

export async function getPlatformArticle(id: number): Promise<PlatformArticle> {
  const resp = await request.get<ApiResponse<PlatformArticle>>(`/platform/content/articles/${id}`)
  return resp.data.data
}

export const sourceTypeLabels: Record<string, string> = {
  ai: 'AI生成',
  manual: '人工撰写',
  crawler: 'AI收录',
  upload: '上传导入'
}

export const reviewStatusLabels: Record<string, string> = {
  not_submitted: '未提交',
  pending: '待审核',
  approved: '已通过',
  rejected: '已驳回'
}

export const publishStatusLabels: Record<string, string> = {
  unpublished: '未发布',
  published: '已发布'
}

export const statusLabels: Record<string, string> = {
  DRAFT: '草稿',
  PUBLISHED: '已发布',
  ARCHIVED: '已归档'
}
