import request from '@/utils/request'

export interface NotificationResponse {
  id: string
  type: string
  title: string
  content: string
  link: string
  data: string | null
  isRead: boolean
  createdAt: string
}

export interface PageResponse<T> {
  pageNo: number
  pageSize: number
  total: number
  list: T[]
}

export interface ApiResponse<T> {
  code: number
  message: string
  data: T
}

export function getNotifications(
  pageNo = 1,
  pageSize = 10,
  type?: string,
  isRead?: boolean
) {
  return request.get<ApiResponse<PageResponse<NotificationResponse>>>('/notifications', {
    params: { pageNo, pageSize, type, isRead }
  })
}

export function getUnreadCount() {
  return request.get<ApiResponse<number>>('/notifications/unread-count')
}

export function markAsRead(id: string) {
  return request.post<ApiResponse<NotificationResponse>>(`/notifications/${id}/read`)
}

export function markAllAsRead() {
  return request.post<ApiResponse<void>>('/notifications/read-all')
}

export function deleteNotification(id: string) {
  return request.delete<ApiResponse<void>>(`/notifications/${id}`)
}

export function createNotification(data: {
  userId: number
  type: string
  title: string
  content: string
  level?: string
  relatedType?: string
  relatedId?: number
  actionUrl?: string
}) {
  return request.post<ApiResponse<NotificationResponse>>('/notifications', data)
}