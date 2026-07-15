import request, { getData } from './request'
import type { ApiResult, PageResult } from '@/types/api'
import type { CreatePostRequest, Post } from '@/types/post'
import { cacheGet, cacheSet, cacheDeleteByPrefix, CacheKeys, TTL } from '@/utils/cache'

export function createPostApi(data: CreatePostRequest) {
  // 发帖后失效时间线和用户动态缓存（用户 ID 由后端返回，此处做兜底全清）
  cacheDeleteByPrefix('post:timeline:')
  return getData<Post>(
    request.post<ApiResult<Post>>('/posts', data),
  )
}

export function deletePostApi(id: number) {
  return getData<void>(
    request.delete<ApiResult<void>>(`/posts/${id}`),
  )
}

/** 查询动态详情（缓存 10 分钟） */
export async function getPostApi(id: number): Promise<Post> {
  const key = CacheKeys.postDetail(id)
  const cached = cacheGet<Post>(key)
  if (cached) return cached

  const data = await getData<Post>(
    request.get<ApiResult<Post>>(`/posts/${id}`),
  )
  cacheSet(key, data, TTL.POST_DETAIL)
  return data
}

/** 首页时间线（缓存 5 分钟） */
export async function getTimelineApi(page = 1, pageSize = 20): Promise<PageResult<Post>> {
  const key = CacheKeys.postTimeline(page, pageSize)
  const cached = cacheGet<PageResult<Post>>(key)
  if (cached) return cached

  const data = await getData<PageResult<Post>>(
    request.get<ApiResult<PageResult<Post>>>('/posts/timeline', {
      params: { page, pageSize },
    }),
  )
  cacheSet(key, data, TTL.POST_LIST)
  return data
}

/** 用户动态列表（缓存 5 分钟） */
export async function getUserPostsApi(userId: number, page = 1, pageSize = 20): Promise<PageResult<Post>> {
  const key = CacheKeys.postUser(userId, page, pageSize)
  const cached = cacheGet<PageResult<Post>>(key)
  if (cached) return cached

  const data = await getData<PageResult<Post>>(
    request.get<ApiResult<PageResult<Post>>>(`/users/${userId}/posts`, {
      params: { page, pageSize },
    }),
  )
  cacheSet(key, data, TTL.POST_LIST)
  return data
}

/** 编辑动态 */
export function updatePostApi(id: number, data: { content: string; images?: string[] }) {
  return getData<Post>(
    request.put<ApiResult<Post>>(`/posts/${id}`, data),
  )
}

/** 热门动态（按互动数+时间衰减排序） */
export function getHotPostsApi(page = 1, pageSize = 20) {
  return getData<PageResult<Post>>(
    request.get<ApiResult<PageResult<Post>>>('/posts/hot', {
      params: { page, pageSize },
    }),
  )
}