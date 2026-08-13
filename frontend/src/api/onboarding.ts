import request, { type ApiResponse } from './request'

export interface OnboardingStep {
  key: string
  title: string
  description: string
  path: string
  done: boolean
  category: string
}

export interface NextAction {
  key: string
  title: string
  description: string
  path: string
}

export interface OnboardingOverview {
  steps: OnboardingStep[]
  completedCount: number
  totalCount: number
  completionPercentage: number
  completed: boolean
  nextAction: NextAction | null
}

/** 获取客户上线向导状态 */
export async function getOnboardingSteps(): Promise<OnboardingOverview> {
  const response = await request.get<ApiResponse<OnboardingOverview>>('/onboarding/steps')
  return response.data.data
}
