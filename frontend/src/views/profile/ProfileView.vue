<template>
  <div class="profile-page">
    <h2 class="profile-page__title">个人设置</h2>

    <el-card class="profile-page__card" shadow="never">
      <!-- 头像区域 -->
      <div class="profile-page__avatar-section">
        <el-avatar
          class="profile-page__avatar"
          :src="form.avatar"
          :size="120"
          :icon="UserFilled"
        />
        <div class="profile-page__avatar-actions">
          <p class="profile-page__avatar-tip">支持 JPG、PNG、GIF，不超过 10MB</p>
          <input
            ref="fileInputRef"
            type="file"
            accept="image/jpeg,image/png,image/gif,image/webp"
            style="display: none"
            @change="handleAvatarChange"
          />
          <el-button :loading="uploadingAvatar" @click="openFilePicker">
            更换头像
          </el-button>
          <el-button
            v-if="form.avatar"
            type="danger"
            plain
            @click="removeAvatar"
          >
            移除头像
          </el-button>
        </div>
      </div>

      <!-- 表单区域 -->
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="80px"
        class="profile-page__form"
      >
        <el-form-item label="用户名">
          <el-input :model-value="user?.username" disabled />
        </el-form-item>

        <el-form-item label="邮箱">
          <el-input :model-value="user?.email" disabled />
          <span class="profile-page__email-hint">邮箱不可修改</span>
        </el-form-item>

        <el-form-item label="昵称" prop="nickname">
          <el-input
            v-model="form.nickname"
            placeholder="请输入昵称"
            maxlength="30"
            show-word-limit
          />
        </el-form-item>

        <el-form-item label="性别" prop="gender">
          <el-radio-group v-model="form.gender">
            <el-radio :value="0">未知</el-radio>
            <el-radio :value="1">男</el-radio>
            <el-radio :value="2">女</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="所在地" prop="location">
          <el-input
            v-model="form.location"
            placeholder="请输入所在地"
            maxlength="100"
          />
        </el-form-item>

        <el-form-item label="简介" prop="bio">
          <el-input
            v-model="form.bio"
            type="textarea"
            placeholder="介绍一下自己吧"
            :rows="4"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>

        <el-form-item>
          <el-button
            type="primary"
            :loading="saving"
            @click="handleSave"
          >
            保存修改
          </el-button>
          <el-button @click="resetForm">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 修改密码 -->
    <el-card class="profile-page__card" shadow="never">
      <template #header><span>修改密码</span></template>
      <el-form
        ref="pwdFormRef"
        :model="pwdForm"
        :rules="pwdRules"
        label-width="100px"
        class="profile-page__form"
      >
        <el-form-item label="原密码" prop="oldPassword">
          <el-input
            v-model="pwdForm.oldPassword"
            type="password"
            placeholder="输入原密码"
            show-password
          />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input
            v-model="pwdForm.newPassword"
            type="password"
            placeholder="输入新密码（6-32 位）"
            show-password
          />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="pwdForm.confirmPassword"
            type="password"
            placeholder="再次输入新密码"
            show-password
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="changingPwd" @click="handleChangePassword">
            修改密码
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { UserFilled } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { getCurrentUserApi, updateProfileApi, changePasswordApi } from '@/api/user'
import { uploadImageApi } from '@/api/file'
import type { User } from '@/types/user'

const authStore = useAuthStore()
const router = useRouter()
const formRef = ref<FormInstance>()
const fileInputRef = ref<HTMLInputElement>()
const loading = ref(true)
const saving = ref(false)
const uploadingAvatar = ref(false)

const form = reactive({
  nickname: '',
  gender: 0,
  location: '',
  bio: '',
  avatar: '',
})

const rules: FormRules = {
  nickname: [
    { max: 30, message: '昵称最长 30 个字符', trigger: 'blur' },
  ],
  bio: [
    { max: 500, message: '简介最长 500 个字符', trigger: 'blur' },
  ],
  location: [
    { max: 100, message: '所在地最长 100 个字符', trigger: 'blur' },
  ],
}

const originalForm = ref({ ...form })

// 密码修改
const pwdFormRef = ref<FormInstance>()
const changingPwd = ref(false)
const pwdForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
})
const pwdRules: FormRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度 6-32 位', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    {
      validator: (_rule, value, cb) => {
        if (value !== pwdForm.newPassword) cb(new Error('两次输入的密码不一致'))
        else cb()
      },
      trigger: 'blur',
    },
  ],
}

onMounted(async () => {
  try {
    const user = await getCurrentUserApi()
    loadUser(user)
  } finally {
    loading.value = false
  }
})

function loadUser(user: User) {
  form.nickname = user.nickname || ''
  form.gender = user.gender ?? 0
  form.location = user.location || ''
  form.bio = user.bio || ''
  form.avatar = user.avatar || ''
  originalForm.value = { ...form }
  // 更新 store 中的用户信息
  authStore.setAuth({
    accessToken: authStore.accessToken,
    refreshToken: authStore.refreshToken,
    user,
  })
}

function resetForm() {
  Object.assign(form, originalForm.value)
}

function openFilePicker() {
  fileInputRef.value?.click()
}

async function handleAvatarChange(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return

  const allowedTypes = ['image/jpeg', 'image/png', 'image/gif', 'image/webp']
  if (!allowedTypes.includes(file.type)) {
    ElMessage.error('仅支持 JPG、PNG、GIF、WebP 格式')
    return
  }
  if (file.size > 10 * 1024 * 1024) {
    ElMessage.error('图片大小不能超过 10MB')
    return
  }

  uploadingAvatar.value = true
  try {
    const result = await uploadImageApi(file)
    form.avatar = result.url
    ElMessage.success('头像上传成功')
  } catch {
    // 错误已在拦截器中处理
  } finally {
    uploadingAvatar.value = false
    input.value = ''
  }
}

function removeAvatar() {
  form.avatar = ''
}

async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    const updated = await updateProfileApi({
      nickname: form.nickname || undefined,
      gender: form.gender,
      location: form.location || undefined,
      bio: form.bio || undefined,
      avatar: form.avatar || undefined,
    })
    // 更新 store
    authStore.setAuth({
      accessToken: authStore.accessToken,
      refreshToken: authStore.refreshToken,
      user: updated,
    })
    originalForm.value = { ...form }
    ElMessage.success('个人资料已更新')
  } catch {
    // 错误已在拦截器中处理
  } finally {
    saving.value = false
  }
}

/** 修改密码 */
async function handleChangePassword() {
  const valid = await pwdFormRef.value?.validate().catch(() => false)
  if (!valid) return

  changingPwd.value = true
  try {
    await changePasswordApi(pwdForm.oldPassword, pwdForm.newPassword)
    ElMessage.success('密码已修改，请重新登录')
    pwdForm.oldPassword = ''
    pwdForm.newPassword = ''
    pwdForm.confirmPassword = ''
    // 清除登录态并跳转登录页
    authStore.clearAuth()
    router.replace({ name: 'Login' })
  } catch {
    // 错误已在拦截器中处理
  } finally {
    changingPwd.value = false
  }
}
</script>

<style scoped lang="scss">
.profile-page {
  max-width: 720px;
  margin: 0 auto;
  padding: 24px 20px;
}

.profile-page__title {
  margin: 0 0 20px;
  font-size: 20px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.profile-page__card {
  :deep(.el-card__body) {
    padding: 32px;
  }
}

.profile-page__avatar-section {
  display: flex;
  align-items: center;
  gap: 24px;
  margin-bottom: 32px;
  padding-bottom: 24px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.profile-page__avatar {
  flex-shrink: 0;
}

.profile-page__avatar-actions {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.profile-page__avatar-tip {
  margin: 0;
  font-size: 13px;
  color: var(--el-text-color-secondary);
}

.profile-page__form {
  max-width: 480px;
}

.profile-page__email-hint {
  margin-left: 8px;
  font-size: 12px;
  color: var(--el-text-color-placeholder);
}
</style>