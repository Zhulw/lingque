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

export async function fetchFlywheelPipeline(): Promise<FlywheelPipelineResponse> {
  const res = await request.get<ApiResponse<FlywheelPipelineResponse>>('/flywheel/pipeline')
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
