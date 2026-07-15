import request, { getData } from './request'
import type { ApiResult, PageResult } from '@/types/api'
import type { UpdateProfileRequest, User } from '@/types/user'

export function getCurrentUserApi() {
  return getData<User>(request.get<ApiResult<User>>('/users/me'))
}

export function updateProfileApi(data: UpdateProfileRequest) {
  return getData<User>(request.put<ApiResult<User>>('/users/me', data))
}

/** 搜索用户 */
export function searchUsersApi(keyword: string, page = 1, pageSize = 20) {
  return getData<PageResult<User>>(
    request.get<ApiResult<PageResult<User>>>('/users/search', {
      params: { keyword, page, pageSize },
    }),
  )
}

/** 修改密码 */
export function changePasswordApi(oldPassword: string, newPassword: string) {
  return request.put<ApiResult<void>>('/users/me/password', {
    oldPassword,
    newPassword,
  })
}