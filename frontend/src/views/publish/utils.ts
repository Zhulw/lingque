import type { ArticleListItem } from '@/api/content'

export function normalizeArticles(list: any[]): ArticleListItem[] {
  return list.map((item) => ({
    id: String(item.id),
    title: item.title || '未命名文章',
    status: item.status || 'DRAFT',
    sourceType: item.sourceType || item.source_type || '',
    generationRecordId: item.generationRecordId || item.generation_record_id,
    reviewStatus: item.reviewStatus || item.review_status,
    publishStatus: item.publishStatus || item.publish_status || 'unpublished',
    visibilityRecheckStatus: item.visibilityRecheckStatus || item.visibility_recheck_status,
    qualityScore: Number(item.qualityScore ?? item.quality_score ?? 0) || undefined,
    createdAt: item.createdAt || item.created_at || '',
    tags: item.tags || [],
    keywords: item.keywords || []
  }))
}

export function sourceLabel(value?: string) {
  const map: Record<string, string> = {
    AI_GENERATION: 'AI 知识增强生成',
    MANUAL: '手动文章',
    UPLOAD: '上传文章'
  }

  return map[value || ''] || value || '-'
}

export function publishLabel(value?: string) {
  return value === 'published' ? '已发布' : '未发布'
}
