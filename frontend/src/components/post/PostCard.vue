<template>
  <el-card shadow="hover" class="post-card" @click="goDetail">
    <!-- 头部：作者 + 时间 -->
    <div class="post-card__header">
      <el-avatar :size="40" :src="post.user.avatar">
        {{ post.user.nickname?.charAt(0) || post.user.username?.charAt(0) }}
      </el-avatar>
      <div class="post-card__meta">
        <span class="post-card__author" @click.stop="goUser">
          {{ post.user.nickname || post.user.username }}
        </span>
        <span class="post-card__username">@{{ post.user.username }}</span>
        <span class="post-card__time">{{ timeAgo }}</span>
      </div>
      <el-button
        v-if="isAuthor && !editing"
        type="primary"
        size="small"
        text
        @click.stop="startEdit"
      >
        编辑
      </el-button>
      <el-button
        v-if="isAuthor"
        type="danger"
        size="small"
        text
        @click.stop="handleDelete"
      >
        删除
      </el-button>
      <el-button
        v-if="!isAuthor"
        type="primary"
        size="small"
        text
        @click.stop="goMessage"
      >
        私信
      </el-button>
    </div>

    <!-- 内容 -->
    <div v-if="editing" class="post-card__content" @click.stop>
      <el-input
        v-model="editContent"
        type="textarea"
        :rows="3"
        maxlength="5000"
        show-word-limit
      />
      <div class="post-card__edit-actions">
        <el-button size="small" type="primary" :loading="savingEdit" @click="handleSaveEdit">
          保存
        </el-button>
        <el-button size="small" @click="cancelEdit">取消</el-button>
      </div>
    </div>
    <div v-else class="post-card__content">{{ post.content }}</div>

    <!-- 图片 -->
    <div v-if="post.images?.length" class="post-card__images">
      <el-image
        v-for="(img, idx) in post.images"
        :key="idx"
        :src="img"
        fit="cover"
        class="post-card__image"
        lazy
        preview-teleported
        :preview-src-list="post.images"
        :initial-index="idx"
      />
    </div>

    <!-- 底部互动 -->
    <div class="post-card__actions" @click.stop>
      <!-- 点赞按钮 -->
      <span
        class="post-card__action"
        :class="{ 'is-liked': liked }"
        @click="handleToggleLike"
      >
        <el-icon><Pointer /></el-icon>
        {{ likeCount }}
      </span>
      <!-- 评论入口：点击跳转详情页 -->
      <span class="post-card__action" @click="goDetail">
        <el-icon><ChatDotRound /></el-icon>
        {{ post.commentCount }}
      </span>
    </div>
  </el-card>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ChatDotRound, Pointer } from '@element-plus/icons-vue'
import { deletePostApi, updatePostApi } from '@/api/post'
import { likeApi, unlikeApi } from '@/api/like'
import { useAuthStore } from '@/stores/auth'
import type { Post } from '@/types/post'

const props = defineProps<{
  post: Post
}>()

const emit = defineEmits<{
  deleted: [postId: number]
  updated: [post: Post]
}>()

const router = useRouter()
const authStore = useAuthStore()

const isAuthor = computed(() => authStore.user?.id === props.post.user.id)

const timeAgo = computed(() => formatTimeAgo(props.post.createdAt))

// 本地点赞状态，支持乐观更新
const liked = ref(props.post.isLiked ?? false)
const likeCount = ref(props.post.likeCount ?? 0)

// 外部数据变化时同步（如从详情页返回后刷新）
watch(
  () => props.post,
  (p) => {
    liked.value = p.isLiked ?? false
    likeCount.value = p.likeCount ?? 0
  },
)

/** 切换点赞 */
async function handleToggleLike() {
  const prevLiked = liked.value
  const prevCount = likeCount.value

  // 乐观更新
  liked.value = !liked.value
  likeCount.value += liked.value ? 1 : -1

  try {
    if (liked.value) {
      await likeApi(props.post.id)
    } else {
      await unlikeApi(props.post.id)
    }
  } catch {
    // 失败时回滚
    liked.value = prevLiked
    likeCount.value = prevCount
  }
}

// 编辑模式
const editing = ref(false)
const editContent = ref('')
const savingEdit = ref(false)

function startEdit() {
  editContent.value = props.post.content
  editing.value = true
}

function cancelEdit() {
  editing.value = false
  editContent.value = ''
}

async function handleSaveEdit() {
  const trimmed = editContent.value.trim()
  if (!trimmed) return
  savingEdit.value = true
  try {
    const updated = await updatePostApi(props.post.id, { content: trimmed })
    emit('updated', updated)
    editing.value = false
    ElMessage.success('已更新')
  } catch {
    // 错误已由拦截器提示
  } finally {
    savingEdit.value = false
  }
}

function goDetail() {
  router.push({ name: 'PostDetail', params: { id: props.post.id } })
}

function goUser() {
  router.push({ name: 'UserProfile', params: { id: props.post.user.id } })
}

function goMessage() {
  router.push({ name: 'Messages', query: { to: String(props.post.user.id) } })
}

async function handleDelete() {
  try {
    await ElMessageBox.confirm('确定删除这条动态吗？', '删除确认', {
      type: 'warning',
    })
  } catch {
    return
  }
  await deletePostApi(props.post.id)
  ElMessage.success('已删除')
  emit('deleted', props.post.id)
}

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
.post-card {
  margin-bottom: 12px;
  cursor: pointer;
}

.post-card__header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.post-card__meta {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.post-card__author {
  font-weight: 600;
  font-size: 14px;
  color: var(--el-text-color-primary);
  cursor: pointer;

  &:hover {
    color: var(--el-color-primary);
  }
}

.post-card__username {
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.post-card__time {
  font-size: 12px;
  color: var(--el-text-color-placeholder);
}

.post-card__content {
  font-size: 15px;
  line-height: 1.6;
  color: var(--el-text-color-primary);
  white-space: pre-wrap;
  word-break: break-word;
  margin-bottom: 12px;
}

.post-card__edit-actions {
  display: flex;
  gap: 8px;
  margin-top: 8px;
  justify-content: flex-end;
}

.post-card__images {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.post-card__image {
  width: 120px;
  height: 120px;
  border-radius: 8px;
}

.post-card__actions {
  display: flex;
  gap: 24px;
  padding-top: 10px;
  border-top: 1px solid var(--el-border-color-lighter);
}

.post-card__action {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  color: var(--el-text-color-secondary);
  cursor: pointer;
  user-select: none;

  &:hover {
    color: var(--el-color-primary);
  }

  &.is-liked {
    color: var(--el-color-danger);
  }
}
</style>