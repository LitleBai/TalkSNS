<template>
  <div class="home-view">
    <PostPublisher @published="onPublished" />

    <div v-if="loading && posts.length === 0" class="home-view__loading">
      <el-skeleton :rows="3" animated />
      <el-skeleton :rows="3" animated style="margin-top: 12px" />
    </div>

    <div v-else-if="posts.length === 0" class="home-view__empty">
      <el-empty description="暂无动态，发布第一条吧" />
    </div>

    <template v-else>
      <PostCard
        v-for="post in posts"
        :key="post.id"
        :post="post"
        @deleted="onDeleted"
      />

      <div v-if="loading" class="home-view__more-loading">
        <el-icon class="is-loading"><Loading /></el-icon>
        加载中...
      </div>

      <div v-else-if="hasMore" class="home-view__load-more">
        <el-button text type="primary" :loading="loading" @click="loadMore">
          加载更多
        </el-button>
      </div>

      <div v-else class="home-view__no-more">
        没有更多了
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { Loading } from '@element-plus/icons-vue'
import { getTimelineApi } from '@/api/post'
import PostCard from '@/components/post/PostCard.vue'
import PostPublisher from '@/components/post/PostPublisher.vue'
import type { Post } from '@/types/post'

const posts = ref<Post[]>([])
const page = ref(1)
const total = ref(0)
const loading = ref(false)
const pageSize = 20

const hasMore = ref(true)

onMounted(() => {
  fetchTimeline()
})

async function fetchTimeline() {
  if (loading.value) return
  loading.value = true
  try {
    const result = await getTimelineApi(page.value, pageSize)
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
  fetchTimeline()
}

function onPublished(post: Post) {
  posts.value.unshift(post)
}

function onDeleted(postId: number) {
  posts.value = posts.value.filter((p) => p.id !== postId)
}
</script>

<style scoped lang="scss">
.home-view {
  max-width: 640px;
  margin: 0 auto;
}

.home-view__loading,
.home-view__empty {
  margin-top: 24px;
}

.home-view__more-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 16px 0;
  font-size: 14px;
  color: var(--el-text-color-secondary);
}

.home-view__load-more {
  display: flex;
  justify-content: center;
  padding: 16px 0;
}

.home-view__no-more {
  text-align: center;
  padding: 16px 0;
  font-size: 13px;
  color: var(--el-text-color-placeholder);
}
</style>