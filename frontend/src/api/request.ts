import axios, {
  type AxiosError,
  type AxiosInstance,
  type AxiosResponse,
  type InternalAxiosRequestConfig,
} from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'
import { useAuthStore } from '@/stores/auth'
import type { ApiResult } from '@/types/api'
import { API_SUCCESS_CODE } from '@/types/api'

const request: AxiosInstance = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 15000,
})

// 刷新锁：防止多个 401 响应同时触发刷新
let isRefreshing = false
let pendingQueue: Array<{
  resolve: (token: string) => void
  reject: (err: unknown) => void
}> = []

function processQueue(error: unknown, token: string | null) {
  pendingQueue.forEach(({ resolve, reject }) => {
    if (error) {
      reject(error)
    } else {
      resolve(token!)
    }
  })
  pendingQueue = []
}

request.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    const authStore = useAuthStore()
    const token = authStore.accessToken

    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }

    return config
  },
  (error: AxiosError) => Promise.reject(error),
)

request.interceptors.response.use(
  (response: AxiosResponse<ApiResult>) => {
    const result = response.data

    if (result.code !== API_SUCCESS_CODE) {
      ElMessage.error(result.message || '请求失败')
      return Promise.reject(new Error(result.message || '请求失败'))
    }

    return response
  },
  (error: AxiosError<ApiResult>) => {
    const originalRequest = error.config
    const status = error.response?.status
    const message = error.response?.data?.message || error.message || '网络异常'

    // 401 且不是刷新接口本身，尝试自动刷新 Token
    if (status === 401 && originalRequest && !originalRequest.url?.includes('/auth/refresh')) {
      const authStore = useAuthStore()

      if (!authStore.refreshToken) {
        // 无 Refresh Token，直接清除登录态
        authStore.clearAuth()
        redirectToLogin()
        return Promise.reject(error)
      }

      if (!isRefreshing) {
        isRefreshing = true
        authStore.refresh().then((success) => {
          if (success) {
            processQueue(null, authStore.accessToken)
          } else {
            processQueue(new Error('refresh failed'), null)
            redirectToLogin()
          }
        }).catch((err) => {
          processQueue(err, null)
          redirectToLogin()
        }).finally(() => {
          isRefreshing = false
        })
      }

      // 将当前请求加入等待队列，刷新完成后重试
      return new Promise((resolve, reject) => {
        pendingQueue.push({
          resolve: (token: string) => {
            originalRequest.headers.Authorization = `Bearer ${token}`
            resolve(request(originalRequest))
          },
          reject: (err: unknown) => {
            reject(err)
          },
        })
      })
    }

    if (status === 401) {
      // 刷新接口本身返回 401，清除登录态
      const authStore = useAuthStore()
      authStore.clearAuth()
      redirectToLogin()
    }

    ElMessage.error(message)
    return Promise.reject(error)
  },
)

export default request

export async function getData<T>(promise: Promise<AxiosResponse<ApiResult<T>>>): Promise<T> {
  const response = await promise
  return response.data.data
}

/** 跳转登录页（避免重复跳转） */
function redirectToLogin() {
  if (router.currentRoute.value.name !== 'Login') {
    router.push({
      name: 'Login',
      query: { redirect: router.currentRoute.value.fullPath },
    }).catch(() => undefined)
  }
}
