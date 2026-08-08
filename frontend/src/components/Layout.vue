<template>
  <el-container class="app-shell">
    <el-header class="app-header">
      <div class="brand" @click="$router.push('/knowledge')">云文档平台</div>

      <el-menu
          class="main-nav"
          mode="horizontal"
          router
          :ellipsis="false"
          :default-active="$route.path">
        <el-menu-item index="/knowledge">我的知识库</el-menu-item>
        <el-menu-item index="/favorites">我的收藏</el-menu-item>
      </el-menu>

      <el-dropdown trigger="click" @command="handleCommand">
        <span class="user-trigger">
          <el-avatar
              v-if="!avatarLoadFailed"
              :size="34"
              :src="avatarUrl"
              @error="avatarLoadFailed = true">
            {{ userInitial }}
          </el-avatar>
          <el-tooltip v-else content="头像图片已失效" placement="bottom">
            <el-avatar :size="34">失效</el-avatar>
          </el-tooltip>
          <span class="username">{{ currentUser.username || '用户' }}</span>
        </span>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="profile">个人资料</el-dropdown-item>
            <el-dropdown-item command="history">浏览记录</el-dropdown-item>
            <el-dropdown-item command="favorites">我的收藏</el-dropdown-item>
            <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </el-header>

    <el-main class="app-main">
      <router-view />
    </el-main>
  </el-container>
</template>

<script>
import { resolveUploadUrl } from '@/utils/upload'

export default {
  name: 'Layout',
  data() {
    return {
      currentUser: {},
      avatarLoadFailed: false
    }
  },
  computed: {
    avatarUrl() {
      return resolveUploadUrl(this.currentUser.avatar)
    },
    userInitial() {
      return this.currentUser.username?.slice(0, 1).toUpperCase() || 'U'
    }
  },
  provide() {
    return {
      refreshCurrentUser: overrides => this.loadCurrentUser(overrides)
    }
  },
  created() {
    this.loadCurrentUser()
  },
  methods: {
    async loadCurrentUser(overrides = {}) {
      try {
        const res = await this.$axios.get('auth/current')
        if (res.success) {
          this.currentUser = {
            ...res.data,
            ...overrides
          }
          this.avatarLoadFailed = false
          return
        }
      } catch {
        // 路由守卫会处理未登录状态
      }
      this.$router.replace('/login')
    },
    handleCommand(command) {
      if (command === 'profile') {
        this.$router.push('/profile')
      } else if (command === 'history') {
        this.$router.push('/history')
      } else if (command === 'favorites') {
        this.$router.push('/favorites')
      } else if (command === 'logout') {
        this.logout()
      }
    },
    async logout() {
      try {
        const res = await this.$axios.post('auth/logout')
        if (res.success) {
          this.$message.success(res.message || '已退出登录')
          this.$router.replace('/login')
        } else {
          this.$message.error(res.message || '退出登录失败')
        }
      } catch (error) {
        this.$message.error(error.response?.data?.message || '退出登录失败')
      }
    }
  }
}
</script>

<style scoped>
.app-shell {
  min-height: 100vh;
  background: #f5f7fa;
}

.app-header {
  display: flex;
  align-items: center;
  height: 64px;
  padding: 0 28px;
  background: #ffffff;
  border-bottom: 1px solid #e4e7ed;
}

.brand {
  flex: 0 0 auto;
  color: #303133;
  font-size: 20px;
  font-weight: 600;
  cursor: pointer;
}

.main-nav {
  flex: 1;
  justify-content: center;
  border-bottom: none;
}

.user-trigger {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #303133;
  cursor: pointer;
  outline: none;
}

.username {
  max-width: 160px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.app-main {
  padding: 0;
}
</style>
