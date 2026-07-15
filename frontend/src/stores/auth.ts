import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { logoutApi, refreshApi } from '@/api/auth'
import type { AuthTokenResponse } from '@/types/auth'
import type { User } from '@/types/user'
import {
  clearAuthStorage,
  getRefreshToken,
  getStoredUser,
  getToken,
  setRefreshToken,
  setStoredUser,
  setToken,
} from '@/utils/storage'

export const useAuthStore = defineStore('auth', () => {
  const accessToken = ref(getToken())
  const refreshToken = ref(getRefreshToken())
  const user = ref<User | null>(getStoredUser<User>())

  const isLoggedIn = computed(() => Boolean(accessToken.value))

  function setAuth(data: AuthTokenResponse) {
    accessToken.value = data.accessToken
    refreshToken.value = data.refreshToken
    user.value = data.user
    setToken(data.accessToken)
    setRefreshToken(data.refreshToken)
    setStoredUser(data.user)
  }

  /** 使用 Refresh Token 换取新令牌对（返回 true 表示刷新成功） */
  async function refresh(): Promise<boolean> {
    if (!refreshToken.value) return false
    try {
      const data = await refreshApi({ refreshToken: refreshToken.value })
      setAuth(data)
      return true
    } catch {
      clearAuth()
      return false
    }
  }

  function clearAuth() {
    accessToken.value = ''
    refreshToken.value = ''
    user.value = null
    clearAuthStorage()
  }

  async function logout() {
    if (accessToken.value) {
      try {
        await logoutApi()
      } catch {
        // 退出时忽略接口错误，仍清除本地登录态
      }
    }
    clearAuth()
  }

  return {
    accessToken,
    refreshToken,
    user,
    isLoggedIn,
    setAuth,
    clearAuth,
    logout,
    refresh,
  }
})
