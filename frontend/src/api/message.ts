import request, { getData } from './request'
import type { ApiResult, PageResult } from '@/types/api'
import type { Conversation, Message, SendMessageRequest } from '@/types/message'

/** 获取会话列表 */
export function getConversationsApi() {
  return getData<Conversation[]>(
    request.get<ApiResult<Conversation[]>>('/conversations'),
  )
}

/** 获取会话消息（分页） */
export function getMessagesApi(conversationId: number, page = 1, pageSize = 20) {
  return getData<PageResult<Message>>(
    request.get<ApiResult<PageResult<Message>>>(`/conversations/${conversationId}/messages`, {
      params: { page, pageSize },
    }),
  )
}

/** 发送私信 */
export function sendMessageApi(userId: number, data: SendMessageRequest) {
  return getData<Message>(
    request.post<ApiResult<Message>>(`/conversations/${userId}/messages`, data),
  )
}