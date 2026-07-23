export function splitLines(value: string) {
  return value
    .split('\n')
    .map((item) => item.trim())
    .filter(Boolean)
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

export function statusLabel(status: string) {
  const map: Record<string, string> = {
    PENDING: '待执行',
    RUNNING: '抓取中',
    COMPLETED: '已完成',
    FAILED: '失败'
  }

  return map[status] || status
}

export function statusClass(status: string) {
  const map: Record<string, string> = {
    PENDING: 'pending',
    RUNNING: 'running',
    COMPLETED: 'completed',
    FAILED: 'failed'
  }

  return map[status] || ''
}

export function coverageClass(rate?: number | null) {
  if (!rate) return 'low'
  if (rate >= 50) return 'high'
  if (rate >= 20) return 'middle'
  return 'low'
}

export function formatCoverage(rate?: number | null) {
  return rate ? rate.toFixed(1) : '0'
}

export function formatDurationSeconds(durationMs?: number) {
  return Math.round((durationMs || 0) / 100) / 10
}
