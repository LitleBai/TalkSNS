<template>
  <div class="hot-view">
    <div class="hot-view__header">
      <h2>热门动态</h2>
      <span class="hot-view__desc">按互动热度排序</span>
    </div>

    <div v-if="loading && posts.length === 0" class="hot-view__loading">
      <el-skeleton :rows="3" animated />
      <el-skeleton :rows="3" animated style="margin-top: 12px" />
    </div>

    <div v-else-if="posts.length === 0" class="hot-view__empty">
      <el-empty description="暂无热门动态" />
    </div>

    <template v-else>
      <PostCard
        v-for="post in posts"
        :key="post.id"
        :post="post"
        @deleted="onDeleted"
      />

      <div v-if="loading" class="hot-view__more-loading">
        <el-icon class="is-loading"><Loading /></el-icon>
        加载中...
      </div>

      <div v-else-if="hasMore" class="hot-view__load-more">
        <el-button text type="primary" :loading="loading" @click="loadMore">
          加载更多
        </el-button>
      </div>

      <div v-else class="hot-view__no-more">没有更多了</div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { Loading } from '@element-plus/icons-vue'
import { getHotPostsApi } from '@/api/post'
import PostCard from '@/components/post/PostCard.vue'
import type { Post } from '@/types/post'

const posts = ref<Post[]>([])
const page = ref(1)
const total = ref(0)
const loading = ref(false)
const pageSize = 20
const hasMore = ref(true)

onMounted(() => {
  fetchHotPosts()
})

async function fetchHotPosts() {
  if (loading.value) return
  loading.value = true
  try {
    const result = await getHotPostsApi(page.value, pageSize)
    if (page.value === 1) {
      posts.value = result.list
    } else {
      posts.value.push(...result.list)
    }
    total.value = result.total
    hasMore.value = posts.value.length < total.value
  } finally {
    loading.value = false
  }
}

function loadMore() {
  page.value++
  fetchHotPosts()
}

function onDeleted(postId: number) {
  posts.value = posts.value.filter((p) => p.id !== postId)
}
</script>

<style scoped lang="scss">
.hot-view {
  max-width: 640px;
  margin: 0 auto;
}

.hot-view__header {
  padding: 16px 0;
  border-bottom: 1px solid var(--el-border-color-lighter);
  margin-bottom: 16px;

  h2 {
    margin: 0;
    font-size: 18px;
    font-weight: 600;
  }
}

.hot-view__desc {
  font-size: 13px;
  color: var(--el-text-color-secondary);
  margin-top: 4px;
  display: inline-block;
}

.hot-view__loading,
.hot-view__empty {
  margin-top: 24px;
}

.hot-view__more-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 16px 0;
  font-size: 14px;
  color: var(--el-text-color-secondary);
}

.hot-view__load-more {
  display: flex;
  justify-content: center;
  padding: 16px 0;
}

.hot-view__no-more {
  text-align: center;
  padding: 16px 0;
  font-size: 13px;
  color: var(--el-text-color-placeholder);
}
</style>