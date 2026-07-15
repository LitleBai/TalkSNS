import type { User } from './user'

export interface LoginRequest {
  account: string
  password: string
}

export interface RegisterRequest {
  username: string
  email: string
  password: string
}

export interface AuthTokenResponse {
  accessToken: string
  refreshToken: string
  user: User
}

/** 刷新 Token 请求 */
export interface RefreshRequest {
  refreshToken: string
}
