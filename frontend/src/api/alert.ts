import request, { type ApiResponse } from './request'

export interface AlertRule {
  id: number
  name: string
  alertType: string
  thresholdValue: number
  thresholdOperator: string
  targetCompetitorId?: number
  notifyChannel: string
  isActive: boolean
  cooldownMinutes: number
  lastTriggeredAt?: string
  createdAt: string
}

export interface AlertRuleCreateRequest {
  name: string
  alertType: string
  thresholdValue: number
  thresholdOperator?: string
  targetCompetitorId?: number
  notifyChannel?: string
  cooldownMinutes?: number
}

export interface AlertEvent {
  id: number
  ruleId: number
  alertType: string
  title: string
  content: string
  severity: string
  metricValue: number
  thresholdValue: number
  relatedRunId?: number
  relatedCompetitorId?: number
  status: string
  acknowledgedAt?: string
  createdAt: string
}

export const alertTypeOptions = [
  { value: 'VISIBILITY_DROP', label: '可见度下降', description: '品牌可见度分数下降超过阈值' },
  { value: 'CITATION_LOST', label: '引用丢失', description: '某话题的品牌引用消失' },
  { value: 'COMPETITOR_SURGE', label: '竞品引用突增', description: '竞品引用率突然增加' },
  { value: 'NEW_COMPETITOR', label: '新竞品出现', description: 'AI回答中出现新竞品' },
  { value: 'CONTENT_HALLUCINATION', label: '内容幻觉', description: 'AI对品牌产生错误描述' },
  { value: 'KEYWORD_RANK_DROP', label: '关键词排名下降', description: '品牌在目标关键词排名下降' },
  { value: 'SOURCE_DIVERSITY_WARNING', label: '信源多样性', description: '品牌引用信源过于集中' },
  { value: 'SEASONAL_FLUCTUATION', label: '季节性波动', description: '品牌可见度出现季节性下降' }
]

export async function getAlertRules(): Promise<AlertRule[]> {
  const res = await request.get<ApiResponse<AlertRule[]>>('/alert/rules')
  return res.data.data
}

export async function createAlertRule(data: AlertRuleCreateRequest): Promise<AlertRule> {
  const res = await request.post<ApiResponse<AlertRule>>('/alert/rules', data)
  return res.data.data
}

export async function updateAlertRule(id: number, data: AlertRuleCreateRequest): Promise<AlertRule> {
  const res = await request.put<ApiResponse<AlertRule>>(`/alert/rules/${id}`, data)
  return res.data.data
}

export async function toggleAlertRule(id: number, active: boolean): Promise<void> {
  await request.put(`/alert/rules/${id}/toggle`, null, { params: { active } })
}

export async function batchToggleAlertRules(active: boolean): Promise<number> {
  const res = await request.put<ApiResponse<number>>('/alert/rules/batch-toggle', null, { params: { active } })
  return res.data.data
}

export async function getAlertEvents(status?: string, limit: number = 50): Promise<AlertEvent[]> {
  const res = await request.get<ApiResponse<AlertEvent[]>>('/alert/events', {
    params: { status, limit }
  })
  return res.data.data
}

export async function acknowledgeAlertEvent(id: number): Promise<void> {
  await request.put(`/alert/events/${id}/ack`)
}

export async function getActiveAlertCount(): Promise<number> {
  const res = await request.get<ApiResponse<number>>('/alert/events/active-count')
  return res.data.data
}
