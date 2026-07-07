export function statusLabel(value?: string) {
  const map: Record<string, string> = {
    running: '回测中',
    success: '已完成',
    failed: '失败'
  }
  return map[value || ''] || value || '-'
}

export function showScore(value?: number) {
  if (value === null || value === undefined) return '-'
  return Number(value).toFixed(1)
}

export function showPercent(value?: number) {
  if (value === null || value === undefined) return '-'
  return `${Number(value).toFixed(1)}%`
}
