import request from './request'
import type { ApiResponse } from './request'

export interface ChatReply {
  reply: string
  sessionId: string
  suggestions: string[]
  actionUrl?: string | null
  actionDraft?: AssistantActionDraft | null
}

export interface AssistantActionDraft {
  title: string
  description: string
  priority: 'HIGH' | 'MEDIUM' | 'LOW'
  dueDays: number
  actionUrl?: string | null
  draftId?: number | null
  actionType?: 'CREATE_TASK' | 'CREATE_FOLLOWUP' | 'START_VISIBILITY_RUN' | 'CREATE_ACQUISITION_CAMPAIGN' | null
  parameters?: Record<string, unknown>
  requiresConfirmation?: boolean
  permissionRole?: string | null
}

export interface AssistantActionResult {
  draftId: number
  status: string
  actionType: string
  message: string
  result?: unknown
  actionUrl?: string | null
  replayed?: boolean
}

export interface AssistantMessage {
  id: number
  role: 'user' | 'assistant'
  content: string
}

export interface PageData {
  type: string
  data: Record<string, any>
}

export interface ProactiveSuggestion {
  type: string
  level: 'high' | 'medium' | 'low'
  title: string
  description: string
  actionUrl: string
}

export interface AssistantBriefing {
  headline: string
  tone: 'risk' | 'attention' | 'healthy'
  urgentCount: number
  attentionCount: number
  actionCount: number
  focus?: ProactiveSuggestion | null
  generatedAt: string
}

/**
 * 向运营指导智能体发送消息
 * @param message 用户输入的问题
 * @param sessionId 会话 ID，首次可为空
 * @param pageUrl 当前页面 URL
 * @param pageTitle 当前页面标题
 * @param pageData 当前页面数据
 */
export async function sendAssistantMessage(message: string, sessionId?: string, pageUrl?: string, pageTitle?: string, pageData?: PageData): Promise<ChatReply> {
  const response = await request.post<ApiResponse<ChatReply>>('/assistant/chat', {
    message,
    sessionId,
    pageUrl,
    pageTitle,
    pageData
  })
  return response.data.data
}

/**
 * 获取主动建议
 */
export async function getProactiveSuggestions(): Promise<ProactiveSuggestion[]> {
  const response = await request.get<ApiResponse<ProactiveSuggestion[]>>('/assistant/suggestions')
  return response.data.data
}

export async function getAssistantBriefing(): Promise<AssistantBriefing> {
  const response = await request.get<ApiResponse<AssistantBriefing>>('/assistant/briefing')
  return response.data.data
}

/**
 * 清空指定会话的多轮上下文
 */
export async function clearAssistantSession(sessionId?: string): Promise<boolean> {
  const response = await request.post<ApiResponse<{ cleared: boolean }>>('/assistant/session/clear', {
    sessionId
  })
  return !!response.data.data?.cleared
}

export async function submitAssistantFeedback(data: {
  sessionId?: string
  rating: 'helpful' | 'unhelpful'
  message: string
  question?: string
  pageUrl?: string
}): Promise<boolean> {
  const response = await request.post<ApiResponse<{ saved: boolean }>>('/assistant/feedback', data)
  return !!response.data.data?.saved
}

export async function executeAssistantAction(draftId: number): Promise<AssistantActionResult> {
  const response = await request.post<ApiResponse<AssistantActionResult>>('/assistant/actions/execute', { draftId })
  return response.data.data
}
