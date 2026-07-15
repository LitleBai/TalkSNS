import type { User } from './user'

export interface Post {
  id: number
  content: string
  images: string[]
  repostOfId: number | null
  likeCount: number
  commentCount: number
  repostCount: number
  user: User
  createdAt: string
  /** 当前用户是否已点赞 */
  isLiked?: boolean
}

export interface CreatePostRequest {
  content: string
  images?: string[]
}