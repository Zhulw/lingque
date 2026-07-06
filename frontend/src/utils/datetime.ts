export function formatBeijingTime(value?: string) {
  if (!value) return '-'

  try {
    const hasTimezone = /[zZ]$|[+-]\d{2}:\d{2}$/.test(value)
    const normalized = hasTimezone ? value : `${value}Z`
    const date = new Date(normalized)

    if (Number.isNaN(date.getTime())) {
      return value.replace('T', ' ').slice(0, 16)
    }

    return date.toLocaleString('zh-CN', {
      timeZone: 'Asia/Shanghai',
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
      hour12: false
    }).replace(/\//g, '-')
  } catch {
    return value.replace('T', ' ').slice(0, 16)
  }
}
