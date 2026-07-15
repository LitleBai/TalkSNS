<template>
  <el-aside class="app-sidebar" width="220px">
    <el-menu
      :default-active="activeMenu"
      class="app-sidebar__menu"
      router
    >
      <el-menu-item index="/">
        <el-icon><House /></el-icon>
        <span>首页</span>
      </el-menu-item>
      <el-menu-item index="/profile">
        <el-icon><Setting /></el-icon>
        <span>个人设置</span>
      </el-menu-item>
      <el-menu-item index="/explore">
        <el-icon><Search /></el-icon>
        <span>发现用户</span>
      </el-menu-item>
      <el-menu-item index="/hot">
        <el-icon><TrendCharts /></el-icon>
        <span>热门</span>
      </el-menu-item>
      <el-menu-item index="/messages">
        <el-icon><ChatDotRound /></el-icon>
        <span>私信</span>
      </el-menu-item>
      <el-menu-item @click="goProfile">
        <el-icon><User /></el-icon>
        <span>个人主页</span>
      </el-menu-item>
    </el-menu>
  </el-aside>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { House, Search, Setting, ChatDotRound, TrendCharts, User } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const activeMenu = computed(() => route.path)

function goProfile() {
  if (authStore.user?.id) {
    router.push({ name: 'UserProfile', params: { id: authStore.user.id } })
  }
}
</script>

<style scoped lang="scss">
.app-sidebar {
  border-right: 1px solid var(--el-border-color-light);
  background-color: var(--el-bg-color);
}

.app-sidebar__menu {
  border-right: none;
}
</style>
