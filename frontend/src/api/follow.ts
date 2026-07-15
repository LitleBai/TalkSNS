import request, { getData } from './request'
import type { ApiResult } from '@/types/api'
import type { PageResult } from '@/types'
import type { User } from '@/types/user'

/** 关注用户 */
export function followApi(userId: number) {
  return request.post<ApiResult<void>>(`/follows/${userId}`)
}

/** 取消关注 */
export function unfollowApi(userId: number) {
  return request.delete<ApiResult<void>>(`/follows/${userId}`)
}

/** 获取用户主页信息（含关注数据） */
export function getUserProfileApi(userId: number) {
  return getData<User>(request.get<ApiResult<User>>(`/users/${userId}`))
}

/** 粉丝列表 */
export function getFollowersApi(userId: number, page = 1, pageSize = 20) {
  return getData<PageResult<User>>(
    request.get<ApiResult<PageResult<User>>>(`/users/${userId}/followers`, {
      params: { page, pageSize },
    }),
  )
}

/** 关注列表 */
export function getFollowingApi(userId: number, page = 1, pageSize = 20) {
  return getData<PageResult<User>>(
    request.get<ApiResult<PageResult<User>>>(`/users/${userId}/following`, {
      params: { page, pageSize },
    }),
  )
}