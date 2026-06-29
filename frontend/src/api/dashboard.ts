import request, { type ApiResponse } from './request'

// 仪表盘统计数据
export interface DashboardStats {
  articleCount: number
  mediaCount: number
  keywordCount: number
  taskCount: number
  completedTaskCount: number
  mentionRate: number
  recommendRate: number
  growthRate: number
}

// 获取仪表盘统计数据
export async function getDashboardStats(): Promise<DashboardStats> {
  const response = await request.get<ApiResponse<DashboardStats>>('/dashboard/stats')
  return response.data.data
}

export default {
  getDashboardStats
}