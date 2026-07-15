<template>
  <div class="auth-layout">
    <div class="auth-layout__panel">
      <div class="auth-layout__brand">
        <h1>{{ appTitle }}</h1>
        <p>连接你我，分享生活</p>
      </div>
      <el-card shadow="never" class="auth-layout__card">
        <slot />
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
const appTitle = import.meta.env.VITE_APP_TITLE
</script>

<style scoped lang="scss">
.auth-layout {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  padding: 24px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.auth-layout__panel {
  width: 100%;
  max-width: 420px;
}

.auth-layout__brand {
  margin-bottom: 24px;
  text-align: center;
  color: #fff;

  h1 {
    margin: 0 0 8px;
    font-size: 32px;
    font-weight: 700;
  }

  p {
    margin: 0;
    font-size: 14px;
    opacity: 0.9;
  }
}

.auth-layout__card {
  border-radius: 12px;
}
</style>
