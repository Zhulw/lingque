import request, { type ApiResponse, type PageResponse } from './request'

export interface Notification {
  id: number
  userId: number
  type: string
  title: string
  content: string
  level: string
  isRead: boolean
  readAt: string
  relatedType: string
  relatedId: number
  actionUrl: string
  createdAt: string
}

/** 获取通知分页列表 */
export async function getNotifications(params?: {
  pageNo?: number
  pageSize?: number
  type?: string
  isRead?: boolean
}): Promise<PageResponse<Notification>> {
  const response = await request.get<ApiResponse<PageResponse<Notification>>>('/notifications', {
    params: {
      pageNo: params?.pageNo || 1,
      pageSize: params?.pageSize || 10,
      type: params?.type,
      isRead: params?.isRead
    }
  })
  return response.data.data
}

/** 标记单条通知为已读 */
export async function markNotificationAsRead(id: number): Promise<Notification> {
  const response = await request.post<ApiResponse<Notification>>(`/notifications/${id}/read`)
  return response.data.data
}

/** 全部标记为已读 */
export async function markAllNotificationsAsRead(): Promise<void> {
  await request.post<ApiResponse<void>>('/notifications/read-all')
}

/** 获取未读通知数量 */
export async function getUnreadNotificationCount(): Promise<number> {
  const response = await request.get<ApiResponse<number>>('/notifications/unread-count')
  return response.data.data
}

/** 删除通知 */
export async function deleteNotification(id: number): Promise<void> {
  await request.delete<ApiResponse<void>>(`/notifications/${id}`)
}

/** 创建通知（内部调用） */
export async function createNotification(data: {
  userId: number
  type: string
  title: string
  content: string
  level?: string
  relatedType?: string
  relatedId?: number
  actionUrl?: string
}): Promise<Notification> {
  const response = await request.post<ApiResponse<Notification>>('/notifications', data)
  return response.data.data
}

/**
 * [测试用] 模拟可见度变化通知
 * @param payload 模拟参数，直接写入通知记录
 */
export async function simulateVisibilityChange(payload: {
  tenantId: number
  userId: number
  brandName: string
  changeType: 'increase' | 'decrease' | 'replaced'
  oldValue: number
  newValue: number
  keyword: string
  competitorName?: string
}): Promise<{ notification: Notification; unreadCount: number }> {
  const response = await request.post<ApiResponse<{
    notification: Notification
    unreadCount: number
  }>>('/notifications/test-visibility-change', payload)
  return response.data.data
}

export default {
  getNotifications,
  markNotificationAsRead,
  markAllNotificationsAsRead,
  getUnreadNotificationCount,
  deleteNotification,
  createNotification,
  simulateVisibilityChange
}
