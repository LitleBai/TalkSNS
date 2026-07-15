import type { User } from './user'

/** 会话 */
export interface Conversation {
  id: number
  otherUser: User
  lastMessage: string | null
  lastMessageAt: string | null
  createdAt: string
}

/** 消息 */
export interface Message {
  id: number
  conversationId: number
  sender: User
  content: string
  createdAt: string
}

/** 发送消息请求 */
export interface SendMessageRequest {
  content: string
}