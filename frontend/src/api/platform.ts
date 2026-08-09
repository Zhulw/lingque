import request, { type ApiResponse } from './request'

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

export interface PlatformDashboard {
  summary: {
    totalTenants: number
    activeTenants: number
    totalUsers: number
    activeUsers: number
    activeSubscriptions: number
    pendingCertifications: number
    pendingArticles: number
    failedVisibilityRuns24h: number
    todayNewUsers: number
    todayArticles: number
    totalArticles: number
    monthlyIncome: number
    todayAiRequests: number
    todayAiCost: number
    todayVisibilityRuns: number
    visibilityOkRuns24h: number
    visibilityFailRuns24h: number
  }
  growthTrend: Array<{ day: string; newUsers: number; newTenants: number; newArticles: number }>
  tenantHealth: Array<{
    tenantId: number
    tenantName: string
    tenantStatus: string
    userCount: number
    activeUserCount: number
    articleCount: number
    visibilityRunCount: number
    lastActivityAt?: string
    health: 'healthy' | 'at_risk' | 'suspended'
    planName?: string | null
    subscriptionStatus?: string | null
    subscriptionEndDate?: string | null
  }>
  actionQueue: Array<{
    type: string
    severity: 'high' | 'medium' | 'low'
    title: string
    description: string
    count: number
    actionLabel: string
    actionUrl: string
  }>
  subscriptionDistribution: Array<{ name: string; value: number }>
  aiUsageTrend: Array<{ day: string; requests: number; cost: number }>
  reviewTrend: Array<{ day: string; newArticles: number; approved: number; rejected: number }>
  visibilityTrend: Array<{ day: string; success: number; failed: number }>
}

export async function getPlatformDashboard(): Promise<PlatformDashboard> {
  const resp = await request.get<ApiResponse<PlatformDashboard>>('/platform/dashboard')
  return resp.data.data
}

export interface PlatformTenantSubscription {
  tenantId: number
  tenantName: string
  tenantStatus: string
  planId: number | null
  planName: string | null
  planShortName: string | null
  subscriptionStatus: string | null
  subscriptionStartDate: string | null
  subscriptionEndDate: string | null
  quotas: Array<{
    id: number
    tenantId: number
    resourceType: string
    resourceName: string
    used: number
    limit: number
    remaining: number
    percentage: number
    resetPeriod: string
    lastResetAt: string
    nextResetAt: string
    createdAt: string
    updatedAt: string
  }>
}

/** 平台超管：租户订阅与配额总览 */
export async function getPlatformTenantSubscriptions(): Promise<PlatformTenantSubscription[]> {
  const resp = await request.get<ApiResponse<PlatformTenantSubscription[]>>('/platform/subscriptions')
  return resp.data.data
}

/** 平台超管：为租户指派套餐 */
export async function assignTenantPlan(tenantId: number, planId: number): Promise<PlatformTenantSubscription> {
  const resp = await request.put<ApiResponse<PlatformTenantSubscription>>(`/platform/subscriptions/${tenantId}/plan`, { planId })
  return resp.data.data
}

/** 平台超管：调整租户配额上限 */
export async function adjustTenantQuota(tenantId: number, resourceType: string, quotaLimit: number): Promise<PlatformTenantSubscription['quotas'][number]> {
  const resp = await request.put<ApiResponse<PlatformTenantSubscription['quotas'][number]>>(`/platform/subscriptions/${tenantId}/quotas`, { resourceType, quotaLimit })
  return resp.data.data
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

export interface TrendItem {
  day: string
  count: number
  pending_count: number
  approved_count: number
  rejected_count: number
}

export interface SourceDistItem {
  source_type: string
  count: number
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

/** 审核单篇文章（approved / rejected） */
export async function reviewPlatformArticle(id: number, decision: 'approved' | 'rejected'): Promise<void> {
  await request.put(`/platform/content/articles/${id}/review`, { decision })
}

/** 批量审核文章 */
export async function batchReviewArticles(ids: number[], decision: 'approved' | 'rejected'): Promise<number> {
  const resp = await request.put<ApiResponse<{ affected: number }>>('/platform/content/articles/batch-review', { ids, decision })
  return resp.data.data.affected
}

/** 更新文章状态 */
export async function updatePlatformArticleStatus(id: number, status: string): Promise<void> {
  await request.put(`/platform/content/articles/${id}/status`, { status })
}

/** 获取近7天趋势 */
export async function getPlatformTrend(): Promise<TrendItem[]> {
  const resp = await request.get<ApiResponse<TrendItem[]>>('/platform/content/stats/trend')
  return resp.data.data
}

/** 获取来源分布 */
export async function getPlatformSourceDistribution(): Promise<SourceDistItem[]> {
  const resp = await request.get<ApiResponse<SourceDistItem[]>>('/platform/content/stats/source-distribution')
  return resp.data.data
}

/** 导出 CSV（返回 Blob） */
export async function exportPlatformArticlesCsv(params: PlatformArticleQuery): Promise<void> {
  const resp = await request.get('/platform/content/articles/export', {
    params,
    responseType: 'blob'
  })
  const blob = resp.data as Blob
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `content-export-${new Date().toISOString().slice(0, 10)}.csv`
  a.click()
  URL.revokeObjectURL(url)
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
