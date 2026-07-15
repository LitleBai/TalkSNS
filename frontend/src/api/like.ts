import request from './request'
import type { ApiResult } from '@/types/api'

/** 点赞 */
export function likeApi(postId: number) {
  return request.post<ApiResult<void>>(`/posts/${postId}/like`)
}

/** 取消点赞 */
export function unlikeApi(postId: number) {
  return request.delete<ApiResult<void>>(`/posts/${postId}/like`)
}