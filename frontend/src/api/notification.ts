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

export async function markNotificationAsRead(id: number): Promise<Notification> {
  const response = await request.post<ApiResponse<Notification>>(`/notifications/${id}/read`)
  return response.data.data
}

export async function markAllNotificationsAsRead(): Promise<void> {
  await request.post<ApiResponse<void>>('/notifications/read-all')
}

export async function getUnreadNotificationCount(): Promise<number> {
  const response = await request.get<ApiResponse<number>>('/notifications/unread-count')
  return response.data.data
}

export async function deleteNotification(id: number): Promise<void> {
  await request.delete<ApiResponse<void>>(`/notifications/${id}`)
}

export default {
  getNotifications,
  markNotificationAsRead,
  markAllNotificationsAsRead,
  getUnreadNotificationCount,
  deleteNotification
}
