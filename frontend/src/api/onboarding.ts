import request, { type ApiResponse } from './request'

export interface OnboardingStep {
  key: string
  title: string
  description: string
  path: string
  done: boolean
}

export interface OnboardingOverview {
  steps: OnboardingStep[]
  completedCount: number
  totalCount: number
  completionPercentage: number
  completed: boolean
}

/** 获取新用户 7 步上手引导状态 */
export async function getOnboardingSteps(): Promise<OnboardingOverview> {
  const response = await request.get<ApiResponse<OnboardingOverview>>('/onboarding/steps')
  return response.data.data
}
