import request from './request'
import type { ApiResponse } from './request'

export interface ChatReply {
  reply: string
  sessionId: string
  suggestions: string[]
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

