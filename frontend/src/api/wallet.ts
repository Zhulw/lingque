import request, { type ApiResponse, type PageResponse } from './request'

// 钱包信息
export interface WalletInfo {
  id: number
  tenantId: number
  balance: number
  frozenBalance: number
  totalIncome: number
  totalExpense: number
  currency: string
  createdAt: string
  updatedAt: string
}

// 交易记录
export interface Transaction {
  id: number
  tenantId: number
  walletId: number
  type: string
  amount: number
  balanceBefore: number
  balanceAfter: number
  description: string
  relatedType: string
  relatedId: number
  status: string
  createdBy: number
  createdAt: string
}

// 充值请求
export interface RechargeRequest {
  amount: number
  description?: string
}

// 提现请求
export interface WithdrawRequest {
  amount: number
  remark?: string
}

// 转账请求
export interface TransferRequest {
  toUserId: number
  amount: number
  remark?: string
}

// 冻结请求
export interface FreezeRequest {
  amount: number
  remark?: string
}

// 解冻请求
export interface UnfreezeRequest {
  amount: number
  remark?: string
}

// 获取钱包信息
export async function getWallet(): Promise<WalletInfo> {
  const response = await request.get<ApiResponse<WalletInfo>>('/wallet')
  return response.data.data
}

// 获取交易记录列表
export async function getTransactions(params?: {
  pageNo?: number
  pageSize?: number
  type?: string
  status?: string
}): Promise<PageResponse<Transaction>> {
  const response = await request.get<ApiResponse<PageResponse<Transaction>>>('/wallet/transactions', {
    params: {
      pageNo: params?.pageNo || 1,
      pageSize: params?.pageSize || 10,
      type: params?.type,
      status: params?.status
    }
  })
  return response.data.data
}

// 获取单条交易记录
export async function getTransactionById(id: string): Promise<Transaction> {
  const response = await request.get<ApiResponse<Transaction>>(`/wallet/transactions/${id}`)
  return response.data.data
}

// 充值
export async function recharge(data: RechargeRequest): Promise<Transaction> {
  const response = await request.post<ApiResponse<Transaction>>('/wallet/recharge', data)
  return response.data.data
}

// 提现
export async function withdraw(data: WithdrawRequest): Promise<Transaction> {
  const response = await request.post<ApiResponse<Transaction>>('/wallet/withdraw', data)
  return response.data.data
}

// 转账
export async function transfer(data: TransferRequest): Promise<Transaction> {
  const response = await request.post<ApiResponse<Transaction>>('/wallet/transfer', data)
  return response.data.data
}

// 冻结余额
export async function freeze(data: FreezeRequest): Promise<Transaction> {
  const response = await request.post<ApiResponse<Transaction>>('/wallet/freeze', data)
  return response.data.data
}

// 解冻余额
export async function unfreeze(data: UnfreezeRequest): Promise<Transaction> {
  const response = await request.post<ApiResponse<Transaction>>('/wallet/unfreeze', data)
  return response.data.data
}

export default {
  getWallet,
  getTransactions,
  getTransactionById,
  recharge,
  withdraw,
  transfer,
  freeze,
  unfreeze
}