<template>
  <el-card shadow="never" class="post-publisher">
    <div class="post-publisher__body">
      <el-avatar :size="36" :src="authStore.user?.avatar">
        {{ authStore.user?.nickname?.charAt(0) || authStore.user?.username?.charAt(0) }}
      </el-avatar>
      <el-input
        v-model="content"
        type="textarea"
        :rows="3"
        placeholder="分享你的想法..."
        maxlength="5000"
        show-word-limit
        resize="none"
      />
    </div>

    <!-- 图片预览区 -->
    <div v-if="imagePreviews.length > 0" class="post-publisher__images">
      <div
        v-for="(preview, idx) in imagePreviews"
        :key="idx"
        class="post-publisher__image-item"
      >
        <img :src="preview" alt="预览" />
        <div class="post-publisher__image-mask" @click="removeImage(idx)">
          <el-icon><Close /></el-icon>
        </div>
        <span v-if="uploading && !uploadedUrls[idx]" class="post-publisher__image-status">
          上传中...
        </span>
      </div>
    </div>

    <div class="post-publisher__footer">
      <div class="post-publisher__footer-left">
        <input
          ref="fileInput"
          type="file"
          accept="image/jpeg,image/png,image/gif,image/webp"
          multiple
          hidden
          @change="onFilesSelected"
        />
        <el-tooltip content="添加图片" placement="top">
          <el-button
            circle
            size="small"
            :disabled="imageFiles.length >= 9"
            @click="triggerFileInput"
          >
            <el-icon><Picture /></el-icon>
          </el-button>
        </el-tooltip>
        <span class="post-publisher__image-count" v-if="imageFiles.length > 0">
          {{ imageFiles.length }} / 9
        </span>
      </div>
      <div class="post-publisher__footer-right">
        <span class="post-publisher__hint">
          {{ content.length }} / 5000
        </span>
        <el-button
          type="primary"
          :loading="loading"
          :disabled="!canPublish"
          @click="handlePublish"
        >
          发布
        </el-button>
      </div>
    </div>
  </el-card>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Close, Picture } from '@element-plus/icons-vue'
import { createPostApi } from '@/api/post'
import { uploadImageApi } from '@/api/file'
import { useAuthStore } from '@/stores/auth'
import type { Post } from '@/types/post'

const MAX_IMAGES = 9

const authStore = useAuthStore()
const content = ref('')
const loading = ref(false)
const uploading = ref(false)

const fileInput = ref<HTMLInputElement>()
const imageFiles = ref<File[]>([])
const imagePreviews = ref<string[]>([])
const uploadedUrls = ref<string[]>([])

const canPublish = computed(() => content.value.trim().length > 0)

const emit = defineEmits<{
  published: [post: Post]
}>()

function triggerFileInput() {
  fileInput.value?.click()
}

function onFilesSelected(e: Event) {
  const input = e.target as HTMLInputElement
  const files = input.files
  if (!files) return

  const remaining = MAX_IMAGES - imageFiles.value.length
  const toAdd = Math.min(files.length, remaining)

  for (let i = 0; i < toAdd; i++) {
    const file = files[i]
    if (!file.type.startsWith('image/')) continue
    if (file.size > 10 * 1024 * 1024) {
      ElMessage.warning(`图片 ${file.name} 超过 10MB`)
      continue
    }
    imageFiles.value.push(file)
    uploadedUrls.value.push('')
    imagePreviews.value.push(URL.createObjectURL(file))
  }

  // 重置 input 以便重复选择同一文件
  input.value = ''
}

function removeImage(idx: number) {
  URL.revokeObjectURL(imagePreviews.value[idx])
  imageFiles.value.splice(idx, 1)
  imagePreviews.value.splice(idx, 1)
  uploadedUrls.value.splice(idx, 1)
}

async function handlePublish() {
  const trimmed = content.value.trim()
  if (!trimmed) return

  loading.value = true
  try {
    let imageUrls: string[] = []

    // 上传图片
    if (imageFiles.value.length > 0) {
      uploading.value = true
      const results = await Promise.allSettled(
        imageFiles.value.map((file, idx) => {
          if (uploadedUrls.value[idx]) {
            return Promise.resolve(uploadedUrls.value[idx])
          }
          return uploadImageApi(file).then((res) => res.url)
        }),
      )

      imageUrls = results.map((r, idx) => {
        if (r.status === 'fulfilled') return r.value
        ElMessage.warning(`第 ${idx + 1} 张图片上传失败`)
        return ''
      }).filter(Boolean)

      uploading.value = false
    }

    const post = await createPostApi({
      content: trimmed,
      images: imageUrls.length > 0 ? imageUrls : undefined,
    })

    ElMessage.success('发布成功')
    content.value = ''
    clearImages()
    emit('published', post)
  } finally {
    loading.value = false
    uploading.value = false
  }
}

function clearImages() {
  imagePreviews.value.forEach((url) => URL.revokeObjectURL(url))
  imageFiles.value = []
  imagePreviews.value = []
  uploadedUrls.value = []
}
</script>

<style scoped lang="scss">
.post-publisher {
  margin-bottom: 16px;
}

.post-publisher__body {
  display: flex;
  gap: 12px;
}

.post-publisher__images {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
  padding-left: 48px;
}

.post-publisher__image-item {
  position: relative;
  width: 80px;
  height: 80px;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid var(--el-border-color-light);

  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }
}

.post-publisher__image-mask {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(0, 0, 0, 0.4);
  color: #fff;
  font-size: 18px;
  opacity: 0;
  cursor: pointer;
  transition: opacity 0.2s;

  &:hover {
    opacity: 1;
  }
}

.post-publisher__image-status {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 2px 4px;
  font-size: 11px;
  text-align: center;
  color: #fff;
  background: rgba(0, 0, 0, 0.6);
}

.post-publisher__footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 12px;
}

.post-publisher__footer-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.post-publisher__footer-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.post-publisher__image-count {
  font-size: 12px;
  color: var(--el-text-color-placeholder);
}

.post-publisher__hint {
  font-size: 12px;
  color: var(--el-text-color-placeholder);
}
</style>