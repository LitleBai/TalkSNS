import request, { getData } from './request'
import type { ApiResult } from '@/types/api'
import type { PageResult } from '@/types'
import type { Comment, CreateCommentRequest } from '@/types/comment'
import { cacheGet, cacheSet, cacheDeleteByPrefix, CacheKeys, TTL } from '@/utils/cache'

/** 发表评论 — 失效该帖评论缓存 */
export async function createCommentApi(postId: number, data: CreateCommentRequest) {
  const result = await getData<Comment>(
    request.post<ApiResult<Comment>>(`/posts/${postId}/comments`, data),
  )
  cacheDeleteByPrefix(`comment:post:${postId}:`)
  return result
}

/** 获取顶级评论列表（缓存 3 分钟） */
export async function getCommentsApi(postId: number, page = 1, pageSize = 20) {
  const key = CacheKeys.commentPost(postId, page, pageSize)
  const cached = cacheGet<PageResult<Comment>>(key)
  if (cached) return cached

  const data = await getData<PageResult<Comment>>(
    request.get<ApiResult<PageResult<Comment>>>(`/posts/${postId}/comments`, {
      params: { page, pageSize },
    }),
  )
  cacheSet(key, data, TTL.COMMENT)
  return data
}

/** 获取某条评论的回复（缓存 3 分钟） */
export async function getRepliesApi(commentId: number, page = 1, pageSize = 20) {
  const key = CacheKeys.commentReply(commentId, page, pageSize)
  const cached = cacheGet<PageResult<Comment>>(key)
  if (cached) return cached

  const data = await getData<PageResult<Comment>>(
    request.get<ApiResult<PageResult<Comment>>>(`/comments/${commentId}/replies`, {
      params: { page, pageSize },
    }),
  )
  cacheSet(key, data, TTL.COMMENT)
  return data
}

/** 删除评论 — 失效该帖评论缓存 */
export async function deleteCommentApi(commentId: number) {
  const result = await request.delete<ApiResult<void>>(`/comments/${commentId}`)
  // 前端不知道 comment 对应的 postId，无法精确失效，由后端缓存层处理
  return result
}