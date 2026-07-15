<template>
  <div class="post-detail">
    <el-button text @click="goBack" class="post-detail__back">
      <el-icon><ArrowLeft /></el-icon>
      返回
    </el-button>

    <div v-if="loading" class="post-detail__loading">
      <el-skeleton :rows="6" animated />
    </div>

    <template v-else-if="post">
      <PostCard :post="post" @deleted="onDeleted" />

      <!-- 评论区块 -->
      <el-card shadow="never" class="post-detail__comments">
        <template #header>
          <span>评论 ({{ post.commentCount }})</span>
        </template>

        <!-- 评论列表加载 -->
        <div v-loading="commentsLoading" class="post-detail__comment-list">
          <el-empty
            v-if="!commentsLoading && comments.length === 0"
            description="暂无评论"
            :image-size="80"
          />
          <div
            v-for="c in comments"
            :key="c.id"
            class="post-detail__comment-item"
          >
            <el-avatar :size="36" :src="c.user.avatar" class="comment-item__avatar">
              {{ c.user.nickname?.charAt(0) || c.user.username?.charAt(0) }}
            </el-avatar>
            <div class="comment-item__body">
              <div class="comment-item__header">
                <span class="comment-item__author">
                  {{ c.user.nickname || c.user.username }}
                </span>
                <span class="comment-item__time">
                  {{ formatTimeAgo(c.createdAt) }}
                </span>
              </div>
              <div class="comment-item__content">{{ c.content }}</div>
              <!-- 删除按钮：本人或动态作者可见 -->
              <el-button
                v-if="canDeleteComment(c)"
                size="small"
                text
                type="danger"
                @click="handleDeleteComment(c.id)"
              >
                删除
              </el-button>
            </div>
          </div>
        </div>

        <!-- 发送评论 -->
        <div class="post-detail__comment-input">
          <el-input
            v-model="commentContent"
            type="textarea"
            :rows="3"
            placeholder="写下你的评论..."
            maxlength="500"
            show-word-limit
          />
          <el-button
            type="primary"
            :loading="submitting"
            :disabled="!commentContent.trim()"
            @click="handleSubmitComment"
          >
            发送
          </el-button>
        </div>
      </el-card>
    </template>

    <el-empty v-else description="动态不存在" />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
import { getPostApi } from '@/api/post'
import { createCommentApi, getCommentsApi, deleteCommentApi } from '@/api/comment'
import { useAuthStore } from '@/stores/auth'
import PostCard from '@/components/post/PostCard.vue'
import type { Post } from '@/types/post'
import type { Comment } from '@/types/comment'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const post = ref<Post | null>(null)
const loading = ref(true)

// 评论状态
const comments = ref<Comment[]>([])
const commentsLoading = ref(false)
const commentContent = ref('')
const submitting = ref(false)

// 当前用户 ID
const currentUserId = computed(() => authStore.user?.id)

onMounted(async () => {
  try {
    const id = Number(route.params.id)
    post.value = await getPostApi(id)
    // 加载评论列表
    loadComments()
  } catch {
    post.value = null
  } finally {
    loading.value = false
  }
})

/** 加载评论 */
async function loadComments() {
  if (!post.value) return
  commentsLoading.value = true
  try {
    const id = Number(route.params.id)
    const result = await getCommentsApi(id)
    comments.value = result.list
  } catch {
    // 错误已由拦截器提示
  } finally {
    commentsLoading.value = false
  }
}

/** 发送评论 */
async function handleSubmitComment() {
  const content = commentContent.value.trim()
  if (!content || !post.value) return

  submitting.value = true
  try {
    const id = Number(route.params.id)
    const newComment = await createCommentApi(id, { content })
    comments.value.push(newComment)
    // 更新动态评论数
    post.value.commentCount += 1
    commentContent.value = ''
    ElMessage.success('评论已发送')
  } catch {
    // 错误已由拦截器提示
  } finally {
    submitting.value = false
  }
}

/** 删除评论 */
async function handleDeleteComment(commentId: number) {
  try {
    await ElMessageBox.confirm('确定删除这条评论吗？', '删除确认', {
      type: 'warning',
    })
  } catch {
    return
  }
  await deleteCommentApi(commentId)
  comments.value = comments.value.filter((c) => c.id !== commentId)
  if (post.value) post.value.commentCount -= 1
  ElMessage.success('已删除')
}

/** 判断当前用户可否删除某条评论 */
function canDeleteComment(comment: Comment): boolean {
  if (!currentUserId.value) return false
  return currentUserId.value === comment.user.id || currentUserId.value === post.value?.user.id
}

function goBack() {
  if (window.history.length > 1) {
    router.back()
  } else {
    router.replace({ name: 'Home' })
  }
}

function onDeleted() {
  router.replace({ name: 'Home' })
}

/** 格式化相对时间 */
function formatTimeAgo(dateStr: string): string {
  const now = Date.now()
  const past = new Date(dateStr).getTime()
  const diff = Math.floor((now - past) / 1000)

  if (diff < 60) return '刚刚'
  if (diff < 3600) return `${Math.floor(diff / 60)} 分钟前`
  if (diff < 86400) return `${Math.floor(diff / 3600)} 小时前`
  if (diff < 2592000) return `${Math.floor(diff / 86400)} 天前`
  return new Date(dateStr).toLocaleDateString()
}
</script>

<style scoped lang="scss">
.post-detail {
  max-width: 640px;
  margin: 0 auto;
}

.post-detail__back {
  margin-bottom: 12px;
}

.post-detail__loading {
  margin-top: 24px;
}

.post-detail__comments {
  margin-top: 16px;
}

.post-detail__comment-list {
  min-height: 60px;
}

.post-detail__comment-item {
  display: flex;
  gap: 10px;
  padding: 12px 0;

  & + & {
    border-top: 1px solid var(--el-border-color-lighter);
  }
}

.comment-item__avatar {
  flex-shrink: 0;
}

.comment-item__body {
  flex: 1;
  min-width: 0;
}

.comment-item__header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

.comment-item__author {
  font-weight: 600;
  font-size: 13px;
  color: var(--el-text-color-primary);
}

.comment-item__time {
  font-size: 12px;
  color: var(--el-text-color-placeholder);
}

.comment-item__content {
  font-size: 14px;
  line-height: 1.5;
  color: var(--el-text-color-primary);
  white-space: pre-wrap;
  word-break: break-word;
}

.post-detail__comment-input {
  margin-top: 16px;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 10px;

  .el-button {
    min-width: 80px;
  }
}
</style>