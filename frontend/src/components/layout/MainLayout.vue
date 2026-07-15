<template>
  <el-container class="main-layout">
    <AppHeader />
    <el-container>
      <AppSidebar />
      <el-main class="main-layout__content">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import AppHeader from './AppHeader.vue'
import AppSidebar from './AppSidebar.vue'
</script>

<style scoped lang="scss">
.main-layout {
  min-height: 100vh;
  background-color: var(--el-bg-color-page);
}

.main-layout__content {
  padding: 20px;
}
</style>
