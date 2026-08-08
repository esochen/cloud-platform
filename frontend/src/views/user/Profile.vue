<template>
  <div class="profile-page">
    <el-row :gutter="20">
      <el-col :xs="24" :lg="12">
        <el-card>
          <template #header>
            <span>个人资料</span>
          </template>

          <el-form
              ref="profileForm"
              :model="profileForm"
              :rules="profileRules"
              label-width="90px">
            <el-form-item label="用户名">
              <el-input v-model="profileForm.username" disabled />
            </el-form-item>
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="profileForm.email" placeholder="请输入邮箱" />
            </el-form-item>
            <el-form-item label="头像" prop="avatar">
              <div class="avatar-editor">
                <img
                    v-if="profileForm.avatar && !avatarLoadFailed"
                    class="avatar-preview"
                    :src="resolvedAvatar"
                    alt="头像"
                    @error="avatarLoadFailed = true" />
                <div v-else-if="profileForm.avatar" class="invalid-avatar">
                  图片已失效
                </div>
                <el-input
                    v-model="profileForm.avatar"
                    placeholder="支持 upload:// 文件键或 HTTPS 图片 URL"
                    @input="avatarLoadFailed = false" />
                <el-upload
                    :action="uploadUrl"
                    :with-credentials="true"
                    :show-file-list="false"
                    :on-success="handleAvatarUploadSuccess">
                  <el-button size="small">上传头像</el-button>
                </el-upload>
              </div>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="savingProfile" @click="saveProfile">
                保存资料
              </el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="12" class="password-column">
        <el-card>
          <template #header>
            <span>修改密码</span>
          </template>

          <el-form
              ref="passwordForm"
              :model="passwordForm"
              :rules="passwordRules"
              label-width="100px">
            <el-form-item label="旧密码" prop="oldPassword">
              <el-input v-model="passwordForm.oldPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="passwordForm.newPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input v-model="passwordForm.confirmPassword" type="password" show-password />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="savingPassword" @click="changePassword">
                修改密码
              </el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script>
import { API_BASE_URL } from '@/utils/request'
import { resolveUploadUrl, toUploadStorageKey } from '@/utils/upload'

export default {
  inject: {
    refreshCurrentUser: {
      default: null
    }
  },
  data() {
    const validateConfirmPassword = (rule, value, callback) => {
      if (!value) {
        callback(new Error('请再次输入新密码'))
      } else if (value !== this.passwordForm.newPassword) {
        callback(new Error('两次输入的新密码不一致'))
      } else {
        callback()
      }
    }

    return {
      savingProfile: false,
      savingPassword: false,
      avatarLoadFailed: false,
      uploadUrl: `${API_BASE_URL}/upload/image`,
      profileForm: {
        username: '',
        email: '',
        avatar: ''
      },
      passwordForm: {
        oldPassword: '',
        newPassword: '',
        confirmPassword: ''
      },
      profileRules: {
        email: [
          { required: true, message: '请输入邮箱', trigger: 'blur' },
          { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
        ]
      },
      passwordRules: {
        oldPassword: [{ required: true, message: '请输入旧密码', trigger: 'blur' }],
        newPassword: [{ required: true, message: '请输入新密码', trigger: 'blur' }],
        confirmPassword: [{ validator: validateConfirmPassword, trigger: 'blur' }]
      }
    }
  },
  created() {
    this.loadCurrentUser()
  },
  computed: {
    resolvedAvatar() {
      return resolveUploadUrl(this.profileForm.avatar)
    }
  },
  methods: {
    async loadCurrentUser() {
      try {
        const res = await this.$axios.get('auth/current')
        if (res.success) {
          this.profileForm.username = res.data.username || ''
          this.profileForm.email = res.data.email || ''
          this.profileForm.avatar = res.data.avatar || ''
          this.avatarLoadFailed = false
        } else {
          this.$message.error(res.message || '获取个人资料失败')
        }
      } catch (error) {
        this.$message.error(error.response?.data?.message || '获取个人资料失败')
      }
    },
    saveProfile() {
      this.$refs.profileForm.validate(async valid => {
        if (!valid) return

        this.savingProfile = true
        try {
          const storedAvatar = toUploadStorageKey(this.profileForm.avatar)
          const payload = {
            email: this.profileForm.email,
            avatar: storedAvatar
          }
          const res = await this.$axios.post('user/updateInfo', payload)
          if (res.success) {
            this.profileForm.avatar = storedAvatar
            this.$message.success(res.message || '资料保存成功')
            if (this.refreshCurrentUser) {
              await this.refreshCurrentUser({ avatar: storedAvatar })
            }
          } else {
            this.$message.error(res.message || '资料保存失败')
          }
        } catch (error) {
          this.$message.error(error.response?.data?.message || '资料保存失败')
        } finally {
          this.savingProfile = false
        }
      })
    },
    handleAvatarUploadSuccess(res) {
      if (!res.success) {
        this.$message.error(res.message || '头像上传失败')
        return
      }

      const storageKey = res.data?.storageKey || toUploadStorageKey(res.data)
      if (!storageKey?.startsWith('upload://')) {
        this.$message.error('上传响应缺少有效的图片文件键')
        return
      }
      this.profileForm.avatar = storageKey
      this.avatarLoadFailed = false
      this.$message.success('头像上传成功，请保存资料')
    },
    changePassword() {
      this.$refs.passwordForm.validate(async valid => {
        if (!valid) return

        this.savingPassword = true
        try {
          const payload = {
            oldPassword: this.passwordForm.oldPassword,
            newPassword: this.passwordForm.newPassword
          }
          const res = await this.$axios.post('user/updatePassword', payload)
          if (res.success) {
            this.$message.success(res.message || '密码修改成功，请重新登录')
            this.$router.replace('/login')
          } else {
            this.$message.error(res.message || '密码修改失败')
          }
        } catch (error) {
          this.$message.error(error.response?.data?.message || '密码修改失败')
        } finally {
          this.savingPassword = false
        }
      })
    }
  }
}
</script>

<style scoped>
.profile-page {
  padding: 24px;
}

.avatar-editor {
  display: flex;
  flex: 1;
  flex-direction: column;
  align-items: flex-start;
  gap: 10px;
}

.avatar-preview,
.invalid-avatar {
  width: 80px;
  height: 80px;
  border-radius: 50%;
}

.avatar-preview {
  object-fit: cover;
}

.invalid-avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  box-sizing: border-box;
  padding: 8px;
  color: #c45656;
  font-size: 12px;
  line-height: 1.3;
  text-align: center;
  background: #fef0f0;
  border: 1px solid #fde2e2;
}

@media (max-width: 1199px) {
  .password-column {
    margin-top: 20px;
  }
}
</style>
