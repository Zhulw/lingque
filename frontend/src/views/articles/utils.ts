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
    AI_GENERATION: 'AI 靶向自动化',
    UPLOAD: '上传文章',
    MANUAL: '专家人工撰写'
  }
  return map[value || ''] || value || '-'
}

export function reviewLabel(value?: string) {
  const map: Record<string, string> = {
    not_submitted: '待提交',
    pending: '审核中',
    approved: '已通过审核',
    rejected: '已驳回'
  }
  return map[value || ''] || value || '-'
}

export function publishLabel(value?: string) {
  const map: Record<string, string> = {
    unpublished: '未发布',
    partial_published: '部分发布',
    published: '已全网发布'
  }
  return map[value || ''] || value || '-'
}

export function recheckLabel(value?: string) {
  const map: Record<string, string> = {
    not_checked: '未回测',
    pending: '待回测',
    checking: '回测中',
    checked: '已完成回测',
    failed: '回测异常'
  }
  return map[value || ''] || value || '-'
}

export function normalizeArticles(list: any[]): ArticleListItem[] {
  return list.map((item) => {
    let parsedTags: string[] = []
    if (Array.isArray(item.tags)) {
      parsedTags = item.tags
    } else if (typeof item.tags === 'string' && item.tags.trim()) {
      try {
        const json = JSON.parse(item.tags)
        parsedTags = Array.isArray(json) ? json : item.tags.split(',')
      } catch {
        parsedTags = item.tags.split(',')
      }
    }

    let parsedKeywords: string[] = []
    if (Array.isArray(item.keywords)) {
      parsedKeywords = item.keywords
    } else if (typeof item.keywords === 'string' && item.keywords.trim()) {
      try {
        const json = JSON.parse(item.keywords)
        parsedKeywords = Array.isArray(json) ? json : item.keywords.split(',')
      } catch {
        parsedKeywords = item.keywords.split(',')
      }
    }

    return {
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
      updatedAt: item.updatedAt || item.updated_at || '',
      tags: parsedTags.map((s: string) => String(s).trim()).filter(Boolean),
      keywords: parsedKeywords.map((s: string) => String(s).trim()).filter(Boolean),
      schemaJsonLd: item.schemaJsonLd || item.schema_json_ld,
      assigneeId: item.assigneeId != null ? String(item.assigneeId) : item.assignee_id != null ? String(item.assignee_id) : undefined,
      assigneeName: item.assigneeName || item.assignee_name,
      dueDate: item.dueDate || item.due_date
    }
  })
}
