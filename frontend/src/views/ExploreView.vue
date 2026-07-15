<template>
  <div class="explore">
    <!-- 搜索栏 -->
    <el-input
      v-model="keyword"
      size="large"
      placeholder="搜索用户名或昵称..."
      clearable
      @keyup.enter="handleSearch"
      @clear="handleSearch"
      class="explore__search"
    >
      <template #prefix>
        <el-icon><Search /></el-icon>
      </template>
      <template #append>
        <el-button :icon="Search" :loading="loading" @click="handleSearch">
          搜索
        </el-button>
      </template>
    </el-input>

    <!-- 结果区域 -->
    <el-empty
      v-if="!loading && searched && users.length === 0"
      description="未找到匹配的用户"
    />
    <div v-else-if="searched || users.length > 0" class="explore__results">
      <p class="explore__summary" v-if="total > 0">
        找到 {{ total }} 个用户
      </p>
      <el-card
        v-for="user in users"
        :key="user.id"
        shadow="hover"
        class="explore__card"
        @click="goUser(user.id)"
      >
        <div class="explore__card-body">
          <el-avatar :size="48" :src="user.avatar">
            {{ user.nickname?.charAt(0) || user.username?.charAt(0) }}
          </el-avatar>
          <div class="explore__card-meta">
            <span class="explore__card-nickname">
              {{ user.nickname || user.username }}
            </span>
            <span class="explore__card-username">@{{ user.username }}</span>
            <span class="explore__card-bio" v-if="user.bio">{{ user.bio }}</span>
          </div>
        </div>
      </el-card>

      <!-- 分页 -->
      <el-pagination
        v-if="total > pageSize"
        class="explore__pagination"
        layout="prev, pager, next"
        :total="total"
        :page-size="pageSize"
        :current-page="page"
        @current-change="onPageChange"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { Search } from '@element-plus/icons-vue'
import { searchUsersApi } from '@/api/user'
import type { User } from '@/types/user'

const router = useRouter()
const keyword = ref('')
const users = ref<User[]>([])
const loading = ref(false)
const searched = ref(false)
const page = ref(1)
const total = ref(0)
const pageSize = 20

/** 执行搜索（重置分页） */
async function handleSearch() {
  page.value = 1
  await doSearch()
}

/** 执行搜索请求 */
async function doSearch() {
  const kw = keyword.value.trim()
  if (!kw) {
    users.value = []
    total.value = 0
    searched.value = true
    return
  }
  loading.value = true
  try {
    const result = await searchUsersApi(kw, page.value, pageSize)
    users.value = result.list
    total.value = result.total
    searched.value = true
  } catch {
    // 错误由拦截器统一提示
  } finally {
    loading.value = false
  }
}

/** 翻页 */
function onPageChange(p: number) {
  page.value = p
  doSearch()
}

/** 跳转用户主页 */
function goUser(id: number) {
  router.push({ name: 'UserProfile', params: { id } })
}
</script>

<style scoped lang="scss">
.explore {
  max-width: 640px;
  margin: 0 auto;
}

.explore__search {
  margin-bottom: 20px;
}

.explore__results {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.explore__summary {
  font-size: 14px;
  color: var(--el-text-color-secondary);
  margin: 0;
}

.explore__card {
  cursor: pointer;
}

.explore__card-body {
  display: flex;
  align-items: center;
  gap: 14px;
}

.explore__card-meta {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.explore__card-nickname {
  font-weight: 600;
  font-size: 15px;
  color: var(--el-text-color-primary);
}

.explore__card-username {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.explore__card-bio {
  font-size: 13px;
  color: var(--el-text-color-placeholder);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 400px;
}

.explore__pagination {
  margin-top: 8px;
  justify-content: center;
}
</style>