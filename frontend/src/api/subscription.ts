import request, { type ApiResponse } from './request'

export interface SubscriptionPlan {
  id: number
  name: string
  shortName: string
  description: string
  price: number
  billingCycle: string
  status: string
  aiVisibilityCheckQuota: number
  articleGenerateQuota: number
  crawlerTaskQuota: number
  eeatAssessmentQuota: number
  contentOptimizerQuota: number
  brandKnowledgeAssetQuota: number
  mediaStorageQuotaMb: number
  maxUsers: number
  apiRequestQuota: number
  priority: number
  features: string
  createdAt: string
  updatedAt: string
}

export interface TenantSubscription {
  id: number
  tenantId: number
  planId: number
  planName: string
  planShortName: string
  status: string
  startDate: string
  endDate: string
  autoRenew: boolean
  billingPeriod: string
  totalAmount: number
  paidAmount: number
  invoiceInfo: string
  remark: string
  createdAt: string
  updatedAt: string
}

export interface UsageQuota {
  id: number
  tenantId: number
  resourceType: string
  resourceName: string
  used: number
  limit: number
  remaining: number
  percentage: number
  resetPeriod: string
  lastResetAt: string
  nextResetAt: string
  createdAt: string
  updatedAt: string
}

export async function getAllPlans(): Promise<SubscriptionPlan[]> {
  const response = await request.get<ApiResponse<SubscriptionPlan[]>>('/subscription/plans')
  return response.data.data
}

export async function getTenantSubscription(): Promise<TenantSubscription> {
  const response = await request.get<ApiResponse<TenantSubscription>>('/subscription/tenant')
  return response.data.data
}

export async function getTenantUsageQuotas(): Promise<UsageQuota[]> {
  const response = await request.get<ApiResponse<UsageQuota[]>>('/subscription/tenant/usage-quotas')
  return response.data.data
}

export interface RechargeOrder {
  id: number
  orderNo: string
  tenantId: number
  amount: number
  channel: string
  status: string
  expireTime: string
  payTime: string
  createdAt: string
}

export interface TenantWallet {
  id: number
  tenantId: number
  balance: number
  frozenBalance: number
}

export interface TransactionRecord {
  id: number
  tenantId: number
  type: string
  typeName: string
  amount: number
  balanceBefore: number
  balanceAfter: number
  relatedOrderNo: string
  description: string
  createdAt: string
}

export async function getTenantWallet(): Promise<TenantWallet> {
  const response = await request.get<ApiResponse<TenantWallet>>('/recharge/wallet')
  return response.data.data
}

export async function createRechargeOrder(amount: number, channel?: string): Promise<RechargeOrder> {
  const response = await request.post<ApiResponse<RechargeOrder>>('/recharge/orders', {
    amount,
    channel: channel || 'ALIPAY'
  })
  return response.data.data
}

export async function getRechargeOrder(orderNo: string): Promise<RechargeOrder> {
  const response = await request.get<ApiResponse<RechargeOrder>>(`/recharge/orders/${orderNo}`)
  return response.data.data
}

export async function simulatePayment(orderNo: string): Promise<void> {
  await request.post(`/recharge/orders/${orderNo}/simulate-payment`)
}

export async function upgradeSubscription(targetPlanId: number): Promise<TenantSubscription> {
  const response = await request.post<ApiResponse<TenantSubscription>>('/subscription/tenant/upgrade', {
    targetPlanId
  })
  return response.data.data
}

export default {
  getAllPlans,
  getTenantSubscription,
  getTenantUsageQuotas,
  getTenantWallet,
  createRechargeOrder,
  getRechargeOrder,
  simulatePayment,
  upgradeSubscription
}
