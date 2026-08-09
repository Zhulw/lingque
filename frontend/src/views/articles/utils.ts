import type { ArticleListItem } from '@/api/content'

export interface ArticleFilters {
  keyword: string
  sourceType: string
  reviewStatus: string
}

export function formatDate(date?: string) {
  if (!date) return '-'
  try {
    const d = new Date(date)
    if (isNaN(d.getTime())) {
      return date.replace('T', ' ').slice(0, 16)
    }
    const year = d.getFullYear()
    const month = String(d.getMonth() + 1).padStart(2, '0')
    const day = String(d.getDate()).padStart(2, '0')
    const hours = String(d.getHours()).padStart(2, '0')
    const minutes = String(d.getMinutes()).padStart(2, '0')
    return `${year}-${month}-${day} ${hours}:${minutes}`
  } catch {
    return date.replace('T', ' ').slice(0, 16)
  }
}

export function sourceLabel(value?: string) {
  const map: Record<string, string> = {
    AI_GENERATION: 'AI 自动化文章',
    UPLOAD: '上传的文章',
    MANUAL: '手动创建'
  }
  return map[value || ''] || value || '-'
}

export function reviewLabel(value?: string) {
  const map: Record<string, string> = {
    not_submitted: '未提交',
    pending: '待审核',
    approved: '已审核',
    rejected: '已驳回'
  }
  return map[value || ''] || value || '-'
}

export function publishLabel(value?: string) {
  const map: Record<string, string> = {
    unpublished: '未发布',
    partial_published: '部分发布',
    published: '已发布'
  }
  return map[value || ''] || value || '-'
}

export function recheckLabel(value?: string) {
  const map: Record<string, string> = {
    not_checked: '未回测',
    checking: '回测中',
    checked: '已回测',
    failed: '回测异常'
  }
  return map[value || ''] || value || '-'
}

export function normalizeArticles(list: any[]): ArticleListItem[] {
  return list.map((item) => ({
    id: String(item.id),
    title: item.title || '未命名文章',
    status: item.status || 'DRAFT',
    sourceType: item.sourceType || item.source_type || '',
    generationRecordId: item.generationRecordId || item.generation_record_id,
    reviewStatus: item.reviewStatus || item.review_status,
    publishStatus: item.publishStatus || item.publish_status,
    visibilityRecheckStatus: item.visibilityRecheckStatus || item.visibility_recheck_status,
    qualityScore: Number(item.qualityScore ?? item.quality_score ?? 0) || undefined,
    createdAt: item.createdAt || item.created_at || '',
    tags: item.tags || [],
    keywords: item.keywords || [],
    schemaJsonLd: item.schemaJsonLd || item.schema_json_ld,
    assigneeId: item.assigneeId != null ? String(item.assigneeId) : item.assignee_id != null ? String(item.assignee_id) : undefined,
    assigneeName: item.assigneeName || item.assignee_name,
    dueDate: item.dueDate || item.due_date
  }))
}
