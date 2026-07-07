export function splitValues(value: string) {
  return value
    .split(/[,\n，、；;\s]+/)
    .map((item) => item.trim())
    .filter(Boolean)
}

export function formatDate(date?: string) {
  if (!date) return '-'
  return date.replace('T', ' ').slice(0, 16)
}

export function formatScore(score?: number | null) {
  return score ? score.toFixed(1) : '-'
}

export function statusLabel(status: string) {
  const map: Record<string, string> = {
    PENDING: '待执行',
    RUNNING: '执行中',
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

export function scoreClass(score?: number | null) {
  if (!score) return 'low'
  if (score >= 70) return 'high'
  if (score >= 40) return 'middle'
  return 'low'
}

export function categoryLabel(category: string) {
  const map: Record<string, string> = {
    CONTENT: '内容',
    META: '元数据',
    TECHNICAL: '技术',
    COMPETITOR: '竞品',
    KEYWORD: '关键词'
  }

  return map[category] || category
}

export function categoryClass(category: string) {
  return category.toLowerCase()
}

export function priorityLabel(priority: string) {
  const map: Record<string, string> = {
    HIGH: '高优先级',
    MEDIUM: '中优先级',
    LOW: '低优先级'
  }

  return map[priority] || priority
}

export function priorityClass(priority: string) {
  return priority.toLowerCase()
}

export function suggestionStatusLabel(status: string) {
  const map: Record<string, string> = {
    OPEN: '待处理',
    ADOPTED: '已采纳',
    IGNORED: '已忽略'
  }

  return map[status] || status
}

export function suggestionStatusClass(status: string) {
  const map: Record<string, string> = {
    OPEN: 'open',
    ADOPTED: 'adopted',
    IGNORED: 'ignored'
  }

  return map[status] || ''
}
