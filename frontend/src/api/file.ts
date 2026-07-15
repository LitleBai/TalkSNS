import request, { getData } from './request'
import type { ApiResult } from '@/types/api'

export function uploadImageApi(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return getData<{ url: string }>(
    request.post<ApiResult<{ url: string }>>('/files/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }),
  )
}