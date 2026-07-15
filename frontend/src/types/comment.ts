import type { User } from './user'

/** 评论 */
export interface Comment {
  id: number
  postId: number
  parentId: number | null
  content: string
  user: User
  /** 子回复数量 */
  replyCount: number
  createdAt: string
}

/** 发表评论请求 */
export interface CreateCommentRequest {
  content: string
  parentId?: number
}