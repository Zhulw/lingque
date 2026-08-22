import type { ArticlePublishRecord } from '@/api/content'

export function channelLabel(channel?: string | null): string {
  if (!channel) return '未知渠道'
  const map: Record<string, string> = {
    site: '品牌知识站',
    wechat: '微信公众号',
    weibo: '微博',
    xiaohongshu: '小红书',
    zhihu: '知乎',
    linkedin: 'LinkedIn',
    x: 'X (Twitter)',
    medium: 'Medium',
    wordpress: 'WordPress',
    shopify: 'Shopify'
  }
  return map[channel] || channel
}

export function statusLabel(status?: string | null): string {
  if (!status) return '未知状态'
  const map: Record<string, string> = {
    pending: '待发布',
    success: '已发布',
    failed: '发布失败',
    retrying: '重试中',
    cancelled: '已取消'
  }
  return map[status] || status
}

export function formatDate(value?: string | null): string {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')} ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
}

export function recordHasPublicPath(record: ArticlePublishRecord): boolean {
  return !!record.publicPath && record.publishStatus === 'success'
}
