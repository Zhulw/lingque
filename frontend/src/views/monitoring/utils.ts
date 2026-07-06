import { formatBeijingTime } from '@/utils/datetime'  //导入时间格式化函数

export function canStartRun(status: string) {           //判断任务是否可以启动
  return ['pending', 'failed', 'partial_failed'].includes(status)
}

export function splitValues(value: string) {            //逗号换行空格分隔的文本拆成数组（处理用户输入的品牌别名、关键词、竞品名称）
  return value
    .split(/[,\n，、；;\s]+/)
    .map((item) => item.trim())
    .filter(Boolean)
}

export function splitLines(value: string) {             //按行拆分文本
  return value
    .split(/\n+/)
    .map((item) => item.trim())
    .filter(Boolean)
}

export function formatRate(value?: number) {            //将小数转为百分比字符串，保留两位小数
  if (value == null) return '0.00'
  return (Number(value) * 100).toFixed(2)
}

export function scoreText(value?: number) {             //将小数转为百分比字符串，保留整数
  if (value == null) return '0'
  return Number(value).toFixed(0)
}

export function formatDate(value?: string) {            //格式化时间
  return formatBeijingTime(value)
}

export function statusText(status: string) {            //状态转换为中文
  const map: Record<string, string> = {
    pending: '待开始',
    running: '检测中',
    completed: '已完成',
    partial_failed: '部分失败',
    failed: '失败',
    cancelled: '已取消'
  }

  return map[status] || status
}

export function statusClass(status: string) {           //状态转样式 class
  if (status === 'completed') return 'success'
  if (status === 'failed' || status === 'partial_failed') return 'danger'
  if (status === 'running') return 'gold'
  return 'neutral'
}