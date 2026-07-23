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

/**
 * 向运营指导智能体发送消息
 * @param message 用户输入的问题
 * @param sessionId 会话 ID，首次可为空
 */
export async function sendAssistantMessage(message: string, sessionId?: string, pageUrl?: string, pageTitle?: string): Promise<ChatReply> {
  const response = await request.post<ApiResponse<ChatReply>>('/assistant/chat', {
    message,
    sessionId,
    pageUrl,
    pageTitle
  })
  return response.data.data
}

