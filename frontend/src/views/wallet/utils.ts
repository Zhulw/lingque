export function formatAmount(amount: number) {
  return amount.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

export function formatDate(date: string) {
  return date.replace('T', ' ').slice(0, 16)
}

export function getTypeClass(type: string) {
  const typeMap: Record<string, string> = {
    RECHARGE: 'success',
    SUBSCRIPTION_PURCHASE: 'neutral',
    SUBSCRIPTION_UPGRADE: 'neutral',
    REFUND: 'success',
    MANUAL_ADJUST: 'gold',
    LEGACY: 'neutral'
  }

  return typeMap[type] || 'neutral'
}

export function getTypeLabel(type: string) {
  const labelMap: Record<string, string> = {
    RECHARGE: '充值',
    SUBSCRIPTION_PURCHASE: '套餐购买',
    SUBSCRIPTION_UPGRADE: '套餐升级',
    REFUND: '退款',
    MANUAL_ADJUST: '手动调整',
    LEGACY: '历史记录'
  }

  return labelMap[type] || type
}

export function getStatusClass(status: string) {
  const statusMap: Record<string, string> = {
    COMPLETED: 'success',
    PENDING: 'gold',
    FAILED: 'danger'
  }

  return statusMap[status] || 'neutral'
}
