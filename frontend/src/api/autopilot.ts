import request, { type ApiResponse } from './request'

export interface AutopilotTask {
  id: number
  source: string
  category: string
  priority: 'high' | 'medium' | 'low'
  title: string
  description: string
  actionType: string
  actionUrl: string
  status: 'pending' | 'confirmed' | 'executed' | 'cancelled'
  score: number
  createdAt: string
  executedAt: string | null
  resultSummary: string | null
}

export interface AutopilotScanResult {
  scanned: number
  created: number
  skipped: number
}

export interface AutopilotDashboard {
  pending: number
  confirmed: number
  executed: number
  cancelled: number
  tasks: AutopilotTask[]
}

export interface AutopilotTaskPage {
  records: AutopilotTask[]
  total: number
  current: number
  size: number
}

export async function getAutopilotDashboard() {
  const response = await request.get<ApiResponse<AutopilotDashboard>>('/autopilot/dashboard')
  return response.data.data
}

export async function listAutopilotTasks(status?: string, category?: string, pageNo = 1, pageSize = 20) {
  const response = await request.get<ApiResponse<AutopilotTaskPage>>('/autopilot/tasks', {
    params: { status, category, pageNo, pageSize }
  })
  return response.data.data
}

export async function scanAutopilot() {
  const response = await request.post<ApiResponse<AutopilotScanResult>>('/autopilot/scan')
  return response.data.data
}

export async function confirmAutopilotTask(id: number) {
  const response = await request.post<ApiResponse<AutopilotTask>>(`/autopilot/tasks/${id}/confirm`)
  return response.data.data
}

export async function executeAutopilotTask(id: number) {
  const response = await request.post<ApiResponse<AutopilotTask>>(`/autopilot/tasks/${id}/execute`)
  return response.data.data
}

export async function cancelAutopilotTask(id: number) {
  const response = await request.post<ApiResponse<AutopilotTask>>(`/autopilot/tasks/${id}/cancel`)
  return response.data.data
}
