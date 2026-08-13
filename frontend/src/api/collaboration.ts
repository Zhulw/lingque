import request, { type ApiResponse } from './request'

export interface CollaborationMember {
  id: number
  username: string
  realName: string
  role: string
}

export interface CollaborationComment {
  id: number
  targetType: string
  targetId: number
  userId: number
  userName: string
  content: string
  mentionNames: string[]
  createdAt: string
}

export interface CollaborationTask {
  id: number
  title: string
  description: string
  assigneeId: number | null
  assigneeName: string | null
  assignerId: number
  assignerName: string
  status: 'OPEN' | 'IN_PROGRESS' | 'DONE' | 'CANCELLED'
  priority: 'HIGH' | 'MEDIUM' | 'LOW'
  dueAt: string | null
  completedAt: string | null
  createdAt: string
}

export interface CollaborationOverview {
  openTasks: number
  inProgressTasks: number
  doneTasks: number
  myOpenTasks: number
  totalComments: number
  recentTasks: CollaborationTask[]
  recentComments: CollaborationComment[]
}

export async function getCollaborationMembers() {
  const response = await request.get<ApiResponse<CollaborationMember[]>>('/collaboration/members')
  return response.data.data
}

export async function getCollaborationComments(targetType: string, targetId: number) {
  const response = await request.get<ApiResponse<CollaborationComment[]>>('/collaboration/comments', {
    params: { targetType, targetId }
  })
  return response.data.data
}

export async function createCollaborationComment(payload: {
  targetType: string
  targetId: number
  content: string
}) {
  const response = await request.post<ApiResponse<CollaborationComment>>('/collaboration/comments', payload)
  return response.data.data
}

export async function getCollaborationTasks(status?: string, assigneeId?: number) {
  const response = await request.get<ApiResponse<CollaborationTask[]>>('/collaboration/tasks', {
    params: { status, assigneeId }
  })
  return response.data.data
}

export async function createCollaborationTask(payload: {
  title: string
  description?: string
  assigneeId?: number
  dueAt?: string
  priority?: 'HIGH' | 'MEDIUM' | 'LOW'
}) {
  const response = await request.post<ApiResponse<CollaborationTask>>('/collaboration/tasks', payload)
  return response.data.data
}

export async function updateCollaborationTaskStatus(id: number, status: string) {
  const response = await request.post<ApiResponse<CollaborationTask>>(`/collaboration/tasks/${id}/status`, { status })
  return response.data.data
}

export async function getCollaborationOverview() {
  const response = await request.get<ApiResponse<CollaborationOverview>>('/collaboration/overview')
  return response.data.data
}
