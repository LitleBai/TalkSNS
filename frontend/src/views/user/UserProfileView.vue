<template>
  <div class="user-profile" v-loading="loading">
    <!-- 资料卡片 -->
    <div class="user-profile__card" v-if="user">
      <div class="user-profile__header">
        <el-avatar :src="user.avatar" :size="80" :icon="UserFilled" />
        <div class="user-profile__info">
          <h2 class="user-profile__nickname">{{ user.nickname }}</h2>
          <p class="user-profile__username">@{{ user.username }}</p>
          <p class="user-profile__bio" v-if="user.bio">{{ user.bio }}</p>
          <div class="user-profile__meta">
            <span v-if="user.location">
              <el-icon><Location /></el-icon> {{ user.location }}
            </span>
            <span>
              <el-icon><Calendar /></el-icon> {{ formatDate(user.createdAt) }} 加入
            </span>
          </div>
        </div>
      </div>

      <!-- 关注按钮 -->
      <div class="user-profile__actions" v-if="!isSelf">
        <el-button
          v-if="user.isFollowing"
          @click="handleUnfollow"
          :loading="followLoading"
        >
          已关注
        </el-button>
        <el-button
          v-else
          type="primary"
          @click="handleFollow"
          :loading="followLoading"
        >
          关注
        </el-button>
        <!-- 私信入口 -->
        <el-button @click="goMessage">私信</el-button>
      </div>

      <!-- 关注/粉丝统计 -->
      <div class="user-profile__stats">
        <span class="user-profile__stat user-profile__stat--link" @click="showFollowList('following')">
          <strong>{{ user.followingCount ?? 0 }}</strong> 关注
        </span>
        <span class="user-profile__stat user-profile__stat--link" @click="showFollowList('followers')">
          <strong>{{ user.followerCount ?? 0 }}</strong> 粉丝
        </span>
        <span class="user-profile__stat">
          <strong>{{ postsTotal }}</strong> 动态
        </span>
      </div>
    </div>

    <!-- 动态列表 -->
    <div class="user-profile__posts">
      <h3 class="user-profile__section-title">动态</h3>
      <PostCard
        v-for="post in posts"
        :key="post.id"
        :post="post"
        @deleted="handlePostDeleted"
      />
      <div class="user-profile__empty" v-if="!loading && posts.length === 0">
        暂无动态
      </div>
      <div class="user-profile__load-more" v-if="hasMore">
        <el-button :loading="loadingMore" @click="loadMore">加载更多</el-button>
      </div>
    </div>

    <!-- 关注 / 粉丝列表弹窗 -->
    <el-dialog
      v-model="followDialogVisible"
      :title="followDialogTitle"
      width="420px"
      destroy-on-close
    >
      <div v-loading="followListLoading" class="user-profile__follow-list">
        <div
          v-for="u in followList"
          :key="u.id"
          class="user-profile__follow-item"
          @click="goUser(u.id)"
        >
          <el-avatar :size="40" :src="u.avatar">
            {{ u.nickname?.charAt(0) || u.username?.charAt(0) }}
          </el-avatar>
          <div class="user-profile__follow-meta">
            <span class="user-profile__follow-nick">{{ u.nickname || u.username }}</span>
            <span class="user-profile__follow-username">@{{ u.username }}</span>
          </div>
        </div>
        <el-empty v-if="!followListLoading && followList.length === 0" description="暂无数据" />
      </div>
      <el-pagination
        v-if="followTotal > followPageSize"
        layout="prev, pager, next"
        :total="followTotal"
        :page-size="followPageSize"
        :current-page="followPage"
        small
        @current-change="onFollowPageChange"
      />
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { UserFilled, Location, Calendar } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { getUserProfileApi, followApi, unfollowApi, getFollowersApi, getFollowingApi } from '@/api/follow'
import { getUserPostsApi } from '@/api/post'
import PostCard from '@/components/post/PostCard.vue'
import type { User } from '@/types/user'
import type { Post } from '@/types/post'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const loading = ref(true)
const followLoading = ref(false)
const loadingMore = ref(false)
const user = ref<User | null>(null)
const posts = ref<Post[]>([])
const page = ref(1)
const pageSize = 20
const postsTotal = ref(0)
const hasMore = computed(() => posts.value.length < postsTotal.value)
const isSelf = computed(() => authStore.user?.id === user.value?.id)

onMounted(() => loadUserData())

watch(() => route.params.id, () => {
  page.value = 1
  posts.value = []
  loadUserData()
})

async function loadUserData() {
  loading.value = true
  try {
    const userId = Number(route.params.id)
    const [profile, postsResult] = await Promise.all([
      getUserProfileApi(userId),
      getUserPostsApi(userId, 1, pageSize),
    ])
    user.value = profile
    posts.value = postsResult.list
    postsTotal.value = postsResult.total
  } catch {
    // 拦截器已处理
  } finally {
    loading.value = false
  }
}

async function handleFollow() {
  if (!user.value) return
  followLoading.value = true
  try {
    await followApi(user.value.id)
    user.value.isFollowing = true
    user.value.followerCount = (user.value.followerCount ?? 0) + 1
    ElMessage.success('已关注')
  } catch {
    // 拦截器已处理
  } finally {
    followLoading.value = false
  }
}

async function handleUnfollow() {
  if (!user.value) return
  followLoading.value = true
  try {
    await unfollowApi(user.value.id)
    user.value.isFollowing = false
    user.value.followerCount = Math.max(0, (user.value.followerCount ?? 1) - 1)
    ElMessage.success('已取消关注')
  } catch {
    // 拦截器已处理
  } finally {
    followLoading.value = false
  }
}

async function loadMore() {
  loadingMore.value = true
  try {
    page.value++
    const result = await getUserPostsApi(Number(route.params.id), page.value, pageSize)
    posts.value.push(...result.list)
    postsTotal.value = result.total
  } catch {
    page.value--
  } finally {
    loadingMore.value = false
  }
}

function handlePostDeleted(postId: number) {
  posts.value = posts.value.filter((p) => p.id !== postId)
  postsTotal.value--
}

// 关注/粉丝列表弹窗
const followDialogVisible = ref(false)
const followDialogTitle = ref('')
const followList = ref<User[]>([])
const followListLoading = ref(false)
const followPage = ref(1)
const followTotal = ref(0)
const followPageSize = 20
const followMode = ref<'followers' | 'following'>('followers')

async function showFollowList(mode: 'followers' | 'following') {
  followMode.value = mode
  followDialogTitle.value = mode === 'followers' ? '粉丝列表' : '关注列表'
  followPage.value = 1
  followDialogVisible.value = true
  await loadFollowList()
}

async function loadFollowList() {
  if (!user.value) return
  followListLoading.value = true
  try {
    const api = followMode.value === 'followers' ? getFollowersApi : getFollowingApi
    const result = await api(user.value.id, followPage.value, followPageSize)
    followList.value = result.list
    followTotal.value = result.total
  } catch {
    // 拦截器已处理
  } finally {
    followListLoading.value = false
  }
}

function onFollowPageChange(p: number) {
  followPage.value = p
  loadFollowList()
}

/** 跳转用户主页 */
function goUser(id: number) {
  followDialogVisible.value = false
  router.push({ name: 'UserProfile', params: { id } })
}

/** 跳转私信页 */
function goMessage() {
  if (user.value) {
    router.push({ name: 'Messages', query: { to: String(user.value.id) } })
  }
}

function formatDate(dateStr: string) {
  return new Date(dateStr).toLocaleDateString('zh-CN')
}
</script>

<style scoped lang="scss">
.user-profile {
  max-width: 680px;
  margin: 0 auto;
  padding: 24px 20px;
}

.user-profile__card {
  padding: 24px;
  margin-bottom: 24px;
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
}

.user-profile__header {
  display: flex;
  gap: 20px;
  align-items: flex-start;
}

.user-profile__info {
  flex: 1;
  min-width: 0;
}

.user-profile__nickname {
  margin: 0 0 4px;
  font-size: 20px;
  font-weight: 600;
}

.user-profile__username {
  margin: 0 0 8px;
  font-size: 14px;
  color: var(--el-text-color-secondary);
}

.user-profile__bio {
  margin: 0 0 12px;
  font-size: 14px;
  color: var(--el-text-color-regular);
  line-height: 1.5;
}

.user-profile__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  font-size: 13px;
  color: var(--el-text-color-secondary);

  span {
    display: flex;
    align-items: center;
    gap: 4px;
  }
}

.user-profile__actions {
  margin-top: 16px;
}

.user-profile__stats {
  display: flex;
  gap: 24px;
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid var(--el-border-color-lighter);
  font-size: 14px;
  color: var(--el-text-color-secondary);
}

.user-profile__stat strong {
  color: var(--el-text-color-primary);
  margin-right: 4px;
}

.user-profile__stat--link {
  cursor: pointer;

  &:hover {
    color: var(--el-color-primary);
  }
}

.user-profile__section-title {
  margin: 0 0 16px;
  font-size: 16px;
  font-weight: 600;
}

.user-profile__empty {
  padding: 48px 0;
  text-align: center;
  color: var(--el-text-color-placeholder);
}

.user-profile__load-more {
  display: flex;
  justify-content: center;
  padding: 16px 0;
}

.user-profile__follow-list {
  min-height: 100px;
  max-height: 360px;
  overflow-y: auto;
}

.user-profile__follow-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 0;
  cursor: pointer;
  border-bottom: 1px solid var(--el-border-color-lighter);

  &:hover {
    background: var(--el-fill-color-light);
  }
}

.user-profile__follow-meta {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.user-profile__follow-nick {
  font-weight: 600;
  font-size: 14px;
  color: var(--el-text-color-primary);
}

.user-profile__follow-username {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
</style>