export interface ApiResult<T = unknown> {
  code: number
  message: string
  data: T
}

export const API_SUCCESS_CODE = 0
