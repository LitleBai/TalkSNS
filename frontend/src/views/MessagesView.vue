<template>
  <div class="messages-view">
    <!-- 会话列表 -->
    <div class="messages-view__sidebar">
      <div class="sidebar__title">私信</div>
      <div v-if="loadingConversations" class="sidebar__loading">
        <el-icon class="is-loading"><Loading /></el-icon>
      </div>
      <div v-else-if="conversations.length === 0 && !pendingToUserId" class="sidebar__empty">
        <el-empty description="暂无会话" :image-size="60" />
      </div>
      <div
        v-for="conv in conversations"
        :key="conv.id"
        class="sidebar__item"
        :class="{ 'sidebar__item--active': activeConv?.id === conv.id }"
        @click="selectConversation(conv)"
      >
        <el-avatar :size="40" :src="conv.otherUser.avatar">
          {{ conv.otherUser.nickname?.charAt(0) || conv.otherUser.username?.charAt(0) }}
        </el-avatar>
        <div class="sidebar__item-info">
          <div class="sidebar__item-name">
            {{ conv.otherUser.nickname || conv.otherUser.username }}
          </div>
          <div class="sidebar__item-preview">
            {{ conv.lastMessage || '暂无消息' }}
          </div>
        </div>
      </div>
    </div>

    <!-- 聊天窗口 -->
    <div class="messages-view__chat">
      <template v-if="activeConv">
        <!-- 聊天头部 -->
        <div class="chat__header">
          <span class="chat__header-name">
            {{ activeConv.otherUser.nickname || activeConv.otherUser.username }}
          </span>
        </div>

        <!-- 消息列表 -->
        <div class="chat__messages" ref="messageListRef">
          <div v-if="messagesLoading" class="chat__loading">
            <el-icon class="is-loading"><Loading /></el-icon>
          </div>

          <div
            v-for="msg in messages"
            :key="msg.id"
            class="chat__bubble"
            :class="{ 'chat__bubble--self': msg.sender.id === currentUserId }"
          >
            <div class="bubble__content">{{ msg.content }}</div>
            <div class="bubble__time">{{ formatTime(msg.createdAt) }}</div>
          </div>

          <div v-if="!messagesLoading && messages.length === 0" class="chat__empty">
            暂无消息，发送第一条吧
          </div>
        </div>

        <!-- 输入框 -->
        <div class="chat__input-area">
          <el-input
            v-model="inputContent"
            type="textarea"
            :rows="3"
            placeholder="输入消息..."
            maxlength="500"
            show-word-limit
            @keydown.enter.exact.prevent="handleSend"
          />
          <el-button
            type="primary"
            :disabled="!inputContent.trim()"
            :loading="sending"
            @click="handleSend"
          >
            发送
          </el-button>
        </div>
      </template>

      <!-- 待发送首条消息（从动态卡片跳转且尚无会话时） -->
      <template v-else-if="pendingToUserId">
        <div class="chat__header">
          <span class="chat__header-name">发送私信</span>
        </div>
        <div class="chat__messages chat__messages--pending">
          <span class="chat__empty">发送第一条消息开始对话</span>
        </div>
        <div class="chat__input-area">
          <el-input
            v-model="inputContent"
            type="textarea"
            :rows="3"
            placeholder="输入消息..."
            maxlength="500"
            show-word-limit
            @keydown.enter.exact.prevent="handleSend"
          />
          <el-button
            type="primary"
            :disabled="!inputContent.trim()"
            :loading="sending"
            @click="handleSend"
          >
            发送
          </el-button>
        </div>
      </template>

      <!-- 未选择会话 -->
      <div v-else class="chat__placeholder">
        <el-empty description="选择一个会话开始聊天" :image-size="80" />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, nextTick, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Loading } from '@element-plus/icons-vue'
import { getConversationsApi, getMessagesApi, sendMessageApi } from '@/api/message'
import { useAuthStore } from '@/stores/auth'
import type { Conversation, Message } from '@/types/message'

const route = useRoute()
const authStore = useAuthStore()
const currentUserId = computed(() => authStore.user?.id)

// ── 会话列表 ──
const conversations = ref<Conversation[]>([])
const loadingConversations = ref(false)

// ── 当前选中会话 ──
const activeConv = ref<Conversation | null>(null)
/** 目标用户 ID（从 ?to= 参数传入，尚无会话时用于发送首条消息） */
const pendingToUserId = ref<number | null>(null)
const messages = ref<Message[]>([])
const messagesLoading = ref(false)
const inputContent = ref('')
const sending = ref(false)
const messageListRef = ref<HTMLElement | null>(null)

onMounted(async () => {
  await loadConversations()

  // 从路由参数定位目标用户
  const toParam = route.query.to
  if (toParam && typeof toParam === 'string') {
    const toUserId = Number(toParam)
    if (!Number.isNaN(toUserId) && toUserId !== currentUserId.value) {
      const existing = conversations.value.find(c => c.otherUser.id === toUserId)
      if (existing) {
        await selectConversation(existing)
      } else {
        pendingToUserId.value = toUserId
      }
    }
  }
})

// 加载会话列表
async function loadConversations() {
  loadingConversations.value = true
  try {
    conversations.value = await getConversationsApi()
  } catch {
    // 错误已由拦截器处理
  } finally {
    loadingConversations.value = false
  }
}

// 选择会话
async function selectConversation(conv: Conversation) {
  activeConv.value = conv
  pendingToUserId.value = null
  messages.value = []
  await loadMessages()
}

// 加载消息
async function loadMessages() {
  if (!activeConv.value) return
  messagesLoading.value = true
  try {
    const result = await getMessagesApi(activeConv.value.id)
    messages.value = result.list
    await nextTick()
    scrollToBottom()
  } catch {
    // 错误已由拦截器处理
  } finally {
    messagesLoading.value = false
  }
}

// 发送消息（支持已有会话和新建会话两种场景）
async function handleSend() {
  const content = inputContent.value.trim()
  if (!content || !currentUserId.value) return

  // 确定接收者：已有会话取对方 ID，否则取待发送目标
  const targetUserId = activeConv.value?.otherUser.id ?? pendingToUserId.value
  if (!targetUserId) return

  sending.value = true
  try {
    const msg = await sendMessageApi(targetUserId, { content })
    messages.value.push(msg)
    inputContent.value = ''

    // 如果是首条消息（新建会话），刷新会话列表并选中新会话
    if (pendingToUserId.value) {
      pendingToUserId.value = null
      await loadConversations()
      const newConv = conversations.value.find(c => c.otherUser.id === targetUserId)
      if (newConv) {
        activeConv.value = newConv
        messages.value = [msg]
      }
    } else {
      // 更新已有会话的摘要并置顶
      const conv = conversations.value.find(c => c.id === activeConv.value?.id)
      if (conv) {
        conv.lastMessage = content.length > 50 ? content.substring(0, 50) + '...' : content
        conv.lastMessageAt = msg.createdAt
        conversations.value.sort((a, b) => {
          if (a.id === conv.id) return -1
          if (b.id === conv.id) return 1
          return 0
        })
      }
    }

    await nextTick()
    scrollToBottom()
  } catch {
    // 错误已由拦截器处理
  } finally {
    sending.value = false
  }
}

// 滚动到消息底部
function scrollToBottom() {
  if (messageListRef.value) {
    messageListRef.value.scrollTop = messageListRef.value.scrollHeight
  }
}

// 格式化时间
function formatTime(dateStr: string): string {
  const d = new Date(dateStr)
  const now = new Date()
  const isToday = d.toDateString() === now.toDateString()
  const hh = String(d.getHours()).padStart(2, '0')
  const mm = String(d.getMinutes()).padStart(2, '0')
  if (isToday) return `${hh}:${mm}`
  const M = d.getMonth() + 1
  const D = d.getDate()
  return `${M}/${D} ${hh}:${mm}`
}
</script>

<style scoped lang="scss">
.messages-view {
  display: flex;
  height: calc(100vh - 100px);
  max-width: 960px;
  margin: 0 auto;
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  overflow: hidden;
  background: var(--el-bg-color);
}

// ── 左侧会话列表 ──
.messages-view__sidebar {
  width: 280px;
  min-width: 280px;
  border-right: 1px solid var(--el-border-color-lighter);
  display: flex;
  flex-direction: column;
  overflow-y: auto;
}

.sidebar__title {
  padding: 16px;
  font-size: 16px;
  font-weight: 600;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.sidebar__loading,
.sidebar__empty {
  padding: 40px 16px;
  display: flex;
  justify-content: center;
}

.sidebar__item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px;
  cursor: pointer;
  transition: background-color 0.2s;

  &:hover {
    background-color: var(--el-fill-color-light);
  }

  &--active {
    background-color: var(--el-color-primary-light-9);
  }
}

.sidebar__item-info {
  flex: 1;
  min-width: 0;
}

.sidebar__item-name {
  font-size: 14px;
  font-weight: 500;
  margin-bottom: 2px;
}

.sidebar__item-preview {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

// ── 右侧聊天窗口 ──
.messages-view__chat {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.chat__header {
  padding: 12px 16px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.chat__header-name {
  font-size: 15px;
  font-weight: 600;
}

.chat__messages {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;

  &--pending {
    justify-content: center;
  }
}

.chat__loading,
.chat__empty {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;
  color: var(--el-text-color-secondary);
  font-size: 14px;
}

.chat__bubble {
  display: flex;
  flex-direction: column;
  max-width: 70%;

  &--self {
    align-self: flex-end;
  }
}

.bubble__content {
  padding: 10px 14px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.5;
  word-break: break-word;
  white-space: pre-wrap;

  .chat__bubble--self & {
    background-color: var(--el-color-primary);
    color: #fff;
    border-bottom-right-radius: 4px;
  }

  .chat__bubble:not(.chat__bubble--self) & {
    background-color: var(--el-fill-color-light);
    border-bottom-left-radius: 4px;
  }
}

.bubble__time {
  font-size: 11px;
  color: var(--el-text-color-placeholder);
  margin-top: 4px;

  .chat__bubble--self & {
    text-align: right;
  }
}

// ── 输入区域 ──
.chat__input-area {
  display: flex;
  gap: 10px;
  padding: 12px 16px;
  border-top: 1px solid var(--el-border-color-lighter);
  align-items: flex-end;

  .el-textarea {
    flex: 1;
  }

  .el-button {
    height: 40px;
  }
}

// ── 占位 ──
.chat__placeholder {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
}
</style>