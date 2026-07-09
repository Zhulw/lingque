import request from './request'
import type { ApiResponse } from './request'

export interface ChatReply {
  reply: string
}

/**
 * 向运营指导智能体发送消息
 * @param message 用户输入的问题
 */
export async function sendAssistantMessage(message: string): Promise<string> {
  const response = await request.post<ApiResponse<ChatReply>>('/assistant/chat', {
    message
  })
  return response.data.data.reply
}
