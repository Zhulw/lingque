import type { EeatAssessment } from '@/api/eeat'

export interface EeatDimension {
  key: keyof Pick<
    EeatAssessment,
    'experienceScore' | 'expertiseScore' | 'authorityScore' | 'trustScore'
  >
  detailKey: string
  label: string
  icon: string
  color: string
  bg: string
}

export const dimensions: EeatDimension[] = [
  { key: 'experienceScore', detailKey: 'experience', label: '经验', icon: 'E', color: '#29a78f', bg: '#e6f8f1' },
  { key: 'expertiseScore', detailKey: 'expertise', label: '专业', icon: 'E', color: '#2563eb', bg: '#e6f0fe' },
  { key: 'authorityScore', detailKey: 'authority', label: '权威', icon: 'A', color: '#b7791f', bg: '#fef9e6' },
  { key: 'trustScore', detailKey: 'trust', label: '可信', icon: 'T', color: '#7c3aed', bg: '#f5f3ff' }
]

export const defaultAssessmentForm = {
  name: '',
  brandName: '灵雀数据科技',
  websiteUrl: 'https://www.lingquegeo.com',
  industry: 'GEO优化和AI搜索增长',
  contentSummary: ''
}

export function formatDate(date: string) {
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

export function formatScore(score: number | null | undefined, fractionDigits = 1) {
  return score ? score.toFixed(fractionDigits) : '-'
}

export function formatDimScore(score: number | null | undefined) {
  return score?.toFixed(0) || '-'
}

export function statusLabel(status: string) {
  const map: Record<string, string> = {
    PENDING: '待执行',
    RUNNING: '评估中',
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

export function scoreClass(score: number | null | undefined) {
  if (!score) return 'low'
  if (score >= 70) return 'high'
  if (score >= 40) return 'middle'
  return 'low'
}

export function dimensionLabel(dimension: string) {
  const map: Record<string, string> = {
    EXPERIENCE: '经验',
    EXPERTISE: '专业',
    AUTHORITY: '权威',
    TRUST: '可信'
  }
  return map[dimension] || dimension
}

export function dimStyle(dimension: string) {
  const dim = dimensions.find((item) =>
    item.key.replace('Score', '').toUpperCase() === dimension.toUpperCase()
  )

  if (!dim) return {}
  return { background: dim.bg, color: dim.color }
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
    OPEN: 'pending',
    ADOPTED: 'completed',
    IGNORED: 'failed'
  }
  return map[status] || ''
}
