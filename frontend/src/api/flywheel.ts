import request, { type ApiResponse } from './request'

export interface FlywheelStageItem {
  stageIndex: number
  stageCode: string
  stageName: string
  description: string
  status: string
  inputSummary: string
  outputSummary: string
  itemCount: number
  actionLabel: string
  targetRoute: string
  updatedAt: string
}

export interface FlywheelPipelineResponse {
  tenantId: string
  tenantName: string
  isAutopilotEnabled: boolean
  activeStageIndex: number
  overallStatus: string
  overallHealthScore: number
  lastCycleAt: string
  stages: FlywheelStageItem[]
}

export interface StageProgressItem {
  stageIndex: number
  stageCode: string
  stageName: string
  status: string
  itemCount: number
  inputSummary: string
  outputSummary: string
  quickAction: string
  quickActionLabel: string
}

export interface HealthBreakdown {
  monitoringScore: number | null
  contentScore: number | null
  visibilityScore: number | null
  overallScore: number | null
}

export interface FlywheelCycleProgressResponse {
  totalStages: number
  completedStages: number
  currentStage: number
  completionPercent: number
  cycleCount: number
  cycleStartedAt: string | null
  lastCompletedAt: string | null
  stageProgress: StageProgressItem[]
  healthBreakdown: HealthBreakdown
}

export interface QuickAction {
  action: string
  label: string
  icon: string
  route: string
}

export interface StageConfigItem {
  stageIndex: number
  stageCode: string
  name: string
  shortName: string
  icon: string
  color: string
  description: string
  quickActionRoute: string
  quickActions: QuickAction[]
  keyMetrics: string[]
}

export interface FlywheelStageConfigResponse {
  stages: StageConfigItem[]
}

export async function fetchFlywheelPipeline(): Promise<FlywheelPipelineResponse> {
  const res = await request.get<ApiResponse<FlywheelPipelineResponse>>('/flywheel/pipeline')
  return res.data.data
}

export async function fetchCycleProgress(): Promise<FlywheelCycleProgressResponse> {
  const res = await request.get<ApiResponse<FlywheelCycleProgressResponse>>('/flywheel/cycle-progress')
  return res.data.data
}

export async function fetchStageConfig(): Promise<FlywheelStageConfigResponse> {
  const res = await request.get<ApiResponse<FlywheelStageConfigResponse>>('/flywheel/stage-config')
  return res.data.data
}

export async function advanceFlywheelStage(stageIndex: number, action = 'ADVANCE'): Promise<string> {
  const res = await request.post<ApiResponse<string>>('/flywheel/advance', { stageIndex, action })
  return res.data.data
}

export async function toggleFlywheelAutopilot(enabled: boolean): Promise<boolean> {
  const res = await request.post<ApiResponse<boolean>>('/flywheel/autopilot', { enabled, intervalHours: 24, autoPublish: true })
  return res.data.data
}

export async function completeFlywheelCycle(): Promise<string> {
  const res = await request.post<ApiResponse<string>>('/flywheel/complete-cycle')
  return res.data.data
}
