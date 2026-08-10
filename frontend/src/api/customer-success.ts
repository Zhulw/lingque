import request, { type ApiResponse } from './request'

export interface SupportTicket {
  id: number
  tenantId: number
  tenantName: string
  subject: string
  category: string
  priority: string
  description: string
  pageUrl?: string
  status: string
  serviceReply?: string
  createdAt: string
  repliedAt?: string
}

export async function getSupportTickets() {
  const response = await request.get<ApiResponse<SupportTicket[]>>('/customer-success/tickets')
  return response.data.data
}

export async function createSupportTicket(payload: {
  subject: string
  category: string
  priority: string
  description: string
  pageUrl?: string
}) {
  const response = await request.post<ApiResponse<SupportTicket>>('/customer-success/tickets', payload)
  return response.data.data
}

export async function getPlatformSupportTickets(status?: string) {
  const response = await request.get<ApiResponse<SupportTicket[]>>('/platform/customer-support/tickets', { params: { status } })
  return response.data.data
}

export async function replyPlatformSupportTicket(id: number, payload: { status: string; reply?: string }) {
  const response = await request.post<ApiResponse<SupportTicket>>(`/platform/customer-support/tickets/${id}/reply`, payload)
  return response.data.data
}
