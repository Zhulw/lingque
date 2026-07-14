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

// 交易记录（已桥接到 transaction_record）
export interface Transaction {
  id: number
  tenantId: number
  walletId?: number
  type: string
  amount: number
  balanceBefore: number
  balanceAfter: number
  description: string
  relatedType?: string
  relatedId?: number | null
  status?: string
  createdBy?: number
  createdAt: string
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

export default {
  getWallet,
  getTransactions,
  getTransactionById
}
