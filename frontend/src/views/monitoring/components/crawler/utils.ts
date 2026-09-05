import type { CrawlerTask } from '@/api/crawler'

export function statusLabel(status?: string): string {
  if (!status) return '未知'
  const map: Record<string, string> = {
    PENDING: '待执行',
    RUNNING: '检测中',
    COMPLETED: '已完成',
    FAILED: '失败',
    PARTIAL_FAILED: '部分失败',
    CANCELLED: '已取消'
  }
  return map[status] || status
}

export function statusClass(status?: string): string {
  if (status === 'COMPLETED') return 'success'
  if (status === 'FAILED' || status === 'PARTIAL_FAILED') return 'danger'
  if (status === 'RUNNING') return 'running'
  if (status === 'CANCELLED') return 'muted'
  return 'pending'
}

export function formatCoverage(value?: number | null): string {
  if (value == null) return '0.00'
  return Number(value).toFixed(2)
}

export function coverageClass(value?: number | null): string {
  const rate = Number(value || 0)
  if (rate >= 80) return 'high'
  if (rate >= 50) return 'medium'
  return 'low'
}

export function formatDate(value?: string | null): string {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')} ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
}

export function formatDurationSeconds(value?: number | null): string {
  if (value == null) return '-'
  return (Number(value) / 1000).toFixed(1)
}

export function aggregateMetrics(tasks: CrawlerTask[]) {
  const total = tasks.length
  if (!total) {
    return { totalTasks: 0, totalIndexed: 0, totalNotIndexed: 0, avgCoverage: '0.00' }
  }
  const totalIndexed = tasks.reduce((sum, t) => sum + (t.indexedCount || 0), 0)
  const totalNotIndexed = tasks.reduce((sum, t) => sum + (t.notIndexedCount || 0), 0)
  const avgCoverage = tasks.reduce((sum, t) => sum + (t.coverageRate || 0), 0) / total
  return {
    totalTasks: total,
    totalIndexed,
    totalNotIndexed,
    avgCoverage: avgCoverage.toFixed(2)
  }
}

export function splitLines(value: string): string[] {
  return value
    .split(/\n+/)
    .map(item => item.trim())
    .filter(Boolean)
}

export function splitValues(value: string): string[] {
  return value
    .split(/[,\n，、；;\s]+/)
    .map(item => item.trim())
    .filter(Boolean)
}
