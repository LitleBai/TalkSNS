<template>
  <el-header class="app-header">
    <router-link class="app-header__brand" to="/">
      {{ appTitle }}
    </router-link>
    <div class="app-header__actions">
      <template v-if="authStore.isLoggedIn">
        <span class="app-header__user">{{ displayName }}</span>
        <el-button type="primary" link @click="handleLogout">退出</el-button>
      </template>
      <template v-else>
        <el-button @click="goLogin">登录</el-button>
        <el-button type="primary" @click="goRegister">注册</el-button>
      </template>
    </div>
  </el-header>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()
const appTitle = import.meta.env.VITE_APP_TITLE

const displayName = computed(
  () => authStore.user?.nickname || authStore.user?.username || '用户',
)

function goLogin() {
  router.push({ name: 'Login' })
}

function goRegister() {
  router.push({ name: 'Register' })
}

async function handleLogout() {
  await authStore.logout()
  ElMessage.success('已退出登录')
  router.replace({ name: 'Login' })
}
</script>

<style scoped lang="scss">
.app-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 56px;
  padding: 0 20px;
  border-bottom: 1px solid var(--el-border-color-light);
  background-color: var(--el-bg-color);
}

.app-header__brand {
  font-size: 18px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.app-header__actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.app-header__user {
  font-size: 14px;
  color: var(--el-text-color-regular);
}
</style>
