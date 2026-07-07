export function formatAmount(amount: number) {
  return amount.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

export function formatDate(date: string) {
  return date.replace('T', ' ').slice(0, 16)
}

export function getTypeClass(type: string) {
  const typeMap: Record<string, string> = {
    RECHARGE: 'success',
    WITHDRAW: 'danger',
    TRANSFER_OUT: 'danger',
    TRANSFER_IN: 'success',
    CONSUME: 'neutral',
    FREEZE: 'gold',
    UNFREEZE: 'success'
  }

  return typeMap[type] || 'neutral'
}

export function getTypeLabel(type: string) {
  const labelMap: Record<string, string> = {
    RECHARGE: '充值',
    WITHDRAW: '提现',
    TRANSFER_OUT: '转出',
    TRANSFER_IN: '转入',
    CONSUME: '消费',
    FREEZE: '冻结',
    UNFREEZE: '解冻'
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
