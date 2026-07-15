import request, { getData } from './request'
import type { ApiResult } from '@/types/api'
import type { AuthTokenResponse, LoginRequest, RefreshRequest, RegisterRequest } from '@/types/auth'

export function loginApi(data: LoginRequest) {
  return getData<AuthTokenResponse>(
    request.post<ApiResult<AuthTokenResponse>>('/auth/login', data),
  )
}

export function registerApi(data: RegisterRequest) {
  return getData<AuthTokenResponse>(
    request.post<ApiResult<AuthTokenResponse>>('/auth/register', data),
  )
}

export function logoutApi() {
  return getData<void>(request.post<ApiResult<void>>('/auth/logout'))
}

/** 刷新 Access Token（使用 Refresh Token 换取新令牌对） */
export function refreshApi(data: RefreshRequest) {
  return getData<AuthTokenResponse>(
    request.post<ApiResult<AuthTokenResponse>>('/auth/refresh', data),
  )
}
