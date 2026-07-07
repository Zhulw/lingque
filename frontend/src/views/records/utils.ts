export function channelLabel(value: string) {
  const map: Record<string, string> = {
    SITE: '站内知识库'
  }

  return map[value] || value || '-'
}

export function statusLabel(value: string) {
  const map: Record<string, string> = {
    success: '发布成功',
    failed: '发布失败'
  }

  return map[value] || value || '-'
}

export function formatDate(value?: string) {
  if (!value) return '-'
  return value.replace('T', ' ').slice(0, 16)
}
