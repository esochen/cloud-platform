<template>
  <div class="knowledge-container">
    <el-tabs v-model="activeTab">
      <!-- 我创建的知识库 -->
      <el-tab-pane label="我创建的" name="created">
        <div class="action-bar">
          <el-button type="primary" @click="showCreateDialog">新建知识库</el-button>
        </div>
        <el-table :data="createdList" border class="knowledge-table">
          <el-table-column prop="name" label="名称" width="200"></el-table-column>
          <el-table-column prop="description" label="描述" min-width="240"></el-table-column>
          <el-table-column prop="accessLevel" label="访问权限" width="120">
            <template #default="{ row }">
              <el-tag :type="row.accessLevel === 'public' ? 'success' : 'info'">
                {{ row.accessLevel === 'public' ? '公开' : '私有' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="创建时间" width="180">
            <template #default="{ row }">
              {{ formatCreatedAt(row.createdAt) }}
            </template>
          </el-table-column>
          <el-table-column label="操作" width="330" fixed="right">
            <template #default="{ row }">
              <div class="operation-buttons">
                <el-button size="small" type="primary" @click="enterKnowledge(row.id)">进入</el-button>
                <el-button size="small" @click="editKnowledge(row)">编辑</el-button>
                <el-button size="small" @click="showAdminDialog(row)">管理</el-button>
                <el-button size="small" type="danger" @click="deleteKnowledge(row.id)">删除</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 我管理的知识库 -->
      <el-tab-pane label="我管理的" name="managed">
        <el-table :data="managedList" border class="knowledge-table">
          <el-table-column prop="name" label="名称" width="200"></el-table-column>
          <el-table-column prop="description" label="描述" min-width="240"></el-table-column>
          <el-table-column prop="accessLevel" label="访问权限" width="120">
            <template #default="{ row }">
              <el-tag :type="row.accessLevel === 'public' ? 'success' : 'info'">
                {{ row.accessLevel === 'public' ? '公开' : '私有' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="createdAt" label="创建时间" width="180">
            <template #default="{ row }">
              {{ formatCreatedAt(row.createdAt) }}
            </template>
          </el-table-column>
          <el-table-column label="操作" width="180" fixed="right">
            <template #default="{ row }">
              <div class="operation-buttons">
                <el-button size="small" type="primary" @click="enterKnowledge(row.id)">进入</el-button>
                <el-button size="small" @click="editKnowledge(row)">编辑</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <!-- 创建/编辑知识库对话框 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="50%">
      <el-form :model="form" :rules="rules" ref="knowledgeForm">
        <el-form-item label="知识库名称" prop="name" label-width="120px">
          <el-input v-model="form.name" placeholder="请输入知识库名称"></el-input>
        </el-form-item>
        <el-form-item label="描述" prop="description" label-width="120px">
          <el-input type="textarea" v-model="form.description" :rows="3"></el-input>
        </el-form-item>
        <el-form-item label="访问权限" prop="accessLevel" label-width="120px">
          <el-radio-group v-model="form.accessLevel">
            <el-radio label="public">公开</el-radio>
            <el-radio label="private">私有</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm">确认</el-button>
      </template>
    </el-dialog>

    <!-- 管理员管理对话框 -->
    <el-dialog
        v-model="adminDialogVisible"
        :title="`${currentKbName || '知识库'} · 管理员管理`"
        width="680px">
      <el-form class="admin-invite-form" @submit.prevent>
        <el-form-item label="邀请用户">
          <div class="admin-invite-row">
            <el-input
                v-model="adminInput"
                placeholder="输入用户名或邮箱"
                clearable
                @keyup.enter="inviteAdmin"></el-input>
            <el-button type="primary" :loading="inviteLoading" @click="inviteAdmin">
              邀请管理员
            </el-button>
          </div>
        </el-form-item>
      </el-form>
      <el-table v-loading="adminLoading" :data="adminList" border empty-text="暂无管理员">
        <el-table-column label="头像" width="72" align="center">
          <template #default="{ row }">
            <el-avatar :size="36" :src="resolveAvatar(row.avatar)">
              {{ row.username?.slice(0, 1)?.toUpperCase() || 'U' }}
            </el-avatar>
          </template>
        </el-table-column>
        <el-table-column prop="username" label="用户名" min-width="130"></el-table-column>
        <el-table-column prop="email" label="邮箱" min-width="200"></el-table-column>
        <el-table-column label="身份" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.creator" type="success">创建者</el-tag>
            <el-tag v-else type="info">管理员</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="90" align="center">
          <template #default="{ row }">
            <el-button
                v-if="!row.creator"
                size="small"
                type="danger"
                @click="removeAdmin(row)">移除</el-button>
            <span v-else>—</span>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<script>
import { resolveUploadUrl } from '@/utils/upload'

export default {
  data() {
    return {
      activeTab: 'created',
      createdList: [],
      managedList: [],
      dialogVisible: false,
      adminDialogVisible: false,
      dialogTitle: '新建知识库',
      adminInput: '',
      adminLoading: false,
      inviteLoading: false,
      currentKbId: null,
      currentKbName: '',
      form: {
        id: null,
        name: '',
        description: '',
        accessLevel: 'public'
      },
      rules: {
        name: [{ required: true, message: '请输入知识库名称', trigger: 'blur' }],
        accessLevel: [{ required: true, message: '请选择访问权限', trigger: 'change' }]
      },
      adminList: []
    }
  },
  created() {
    this.loadCreatedList()
    this.loadManagedList()
  },
  methods: {
    formatCreatedAt(value) {
      if (value === null || value === undefined || value === '') {
        return '—'
      }

      const numericValue = Number(value)
      const date = new Date(Number.isFinite(numericValue) ? numericValue : value)
      if (Number.isNaN(date.getTime())) {
        return '—'
      }

      const pad = part => String(part).padStart(2, '0')
      return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
    },
    async loadCreatedList() {
      try {
        const res = await this.$axios.get('knowledgebase/my')
        if (res.success) {
          this.createdList = res.data
        } else {
          this.$message.error(res.message || '加载失败')
        }
      } catch (error) {
        this.$message.error(error.response?.data?.message || '加载失败')
      }
    },
    async loadManagedList() {
      try {
        const res = await this.$axios.get('home/managed-kbs')
        if (res.success) {
          this.managedList = res.data
        } else {
          this.$message.error(res.message || '加载失败')
        }
      } catch (error) {
        this.$message.error(error.response?.data?.message || '加载失败')
      }
    },
    showCreateDialog() {
      this.dialogTitle = '新建知识库'
      this.form = {
        id: null,
        name: '',
        description: '',
        accessLevel: 'public'
      }
      this.dialogVisible = true
      this.$nextTick(() => this.$refs.knowledgeForm?.clearValidate())
    },
    editKnowledge(row) {
      this.dialogTitle = '编辑知识库'
      this.form = {
        id: row.id,
        name: row.name,
        description: row.description,
        accessLevel: row.accessLevel
      }
      this.dialogVisible = true
    },
    async showAdminDialog(row) {
      this.currentKbId = row.id
      this.currentKbName = row.name
      this.adminInput = ''
      this.adminList = []
      this.adminDialogVisible = true
      await this.loadAdminList()
    },
    resolveAvatar(avatar) {
      return resolveUploadUrl(avatar)
    },
    async loadAdminList() {
      if (!this.currentKbId) return
      this.adminLoading = true
      try {
        const res = await this.$axios.get('knowledgebase/admins', {
          params: { knowledgeBaseId: this.currentKbId }
        })
        if (res.success) {
          this.adminList = res.data || []
        } else {
          this.$message.error(res.message || '加载管理员列表失败')
        }
      } catch (error) {
        this.$message.error(error.response?.data?.message || '加载管理员列表失败')
      } finally {
        this.adminLoading = false
      }
    },
    enterKnowledge(knowledgeBaseId) {
      this.$router.push({
        path: '/article/list',
        query: { kbId: knowledgeBaseId }
      })
    },
    async submitForm() {
      this.$refs.knowledgeForm.validate(async valid => {
        if (valid) {
          try {
            let res
            if (this.form.id) {
              // 更新
              res = await this.$axios.post('knowledgebase/update', this.form)
              if (res.success) {
                this.$message.success(res.message)
                await this.loadCreatedList()
                this.dialogVisible = false
              } else {
                this.$message.error(res.message || '操作失败')
              }
            } else {
              // 创建
              res = await this.$axios.post('kb/create', this.form, {
                headers: {
                  'Content-Type': 'application/x-www-form-urlencoded'
                },
                transformRequest: [function(data) {
                  let ret = ''
                  for (let it in data) {
                    ret += encodeURIComponent(it) + '=' + encodeURIComponent(data[it]) + '&'
                  }
                  return ret
                }]
              })
              if (res.success) {
                this.$message.success(res.message)
                await this.loadCreatedList()
                this.dialogVisible = false
              } else {
                this.$message.error(res.message || '操作失败')
              }
            }
          } catch (error) {
            this.$message.error(error.response?.data?.message || '操作失败')
          }
        }
      })
    },
    async deleteKnowledge(id) {
      try {
        await this.$confirm('确定删除该知识库吗？', '提示', {
          type: 'warning'
        })
        const res = await this.$axios.post('knowledgebase/delete', { id })
        if (res.success) {
          this.$message.success(res.message)
          this.loadCreatedList()
        } else {
          this.$message.error(res.message || '删除失败')
        }
      } catch (error) {
        if (error !== 'cancel') {
          this.$message.error(error.response?.data?.message || '删除失败')
        }
      }
    },
    async inviteAdmin() {
      const identifier = this.adminInput.trim()
      if (!identifier) {
        this.$message.warning('请输入用户名或邮箱')
        return
      }
      this.inviteLoading = true
      try {
        const res = await this.$axios.post('knowledgebase/inviteAdmin', {
          knowledgeBaseId: this.currentKbId,
          identifier
        })
        if (res.success) {
          this.$message.success(res.message || '邀请成功')
          this.adminInput = ''
          await this.loadAdminList()
          await this.loadManagedList()
        } else {
          this.$message.error(res.message || '邀请失败')
        }
      } catch (error) {
        this.$message.error(error.response?.data?.message || '邀请失败')
      } finally {
        this.inviteLoading = false
      }
    },
    async removeAdmin(admin) {
      try {
        await this.$confirm(
          `确定移除管理员“${admin.username}”吗？`,
          '移除管理员',
          { type: 'warning', confirmButtonText: '确认移除', cancelButtonText: '取消' }
        )
        const res = await this.$axios.post('knowledgebase/removeAdmin', {
          knowledgeBaseId: this.currentKbId,
          userId: admin.userId
        })
        if (res.success) {
          this.$message.success(res.message || '移除成功')
          await this.loadAdminList()
          await this.loadManagedList()
        } else {
          this.$message.error(res.message || '移除失败')
        }
      } catch (error) {
        if (error !== 'cancel') {
          this.$message.error(error.response?.data?.message || '移除失败')
        }
      }
    }
  }
}
</script>

<style scoped>
.knowledge-container {
  padding: 20px;
}
.action-bar {
  margin-bottom: 20px;
}
.knowledge-table {
  width: 100%;
}
.operation-buttons {
  display: flex;
  align-items: center;
  gap: 8px;
  white-space: nowrap;
}
.operation-buttons :deep(.el-button + .el-button) {
  margin-left: 0;
}
.admin-invite-form {
  margin-bottom: 8px;
}
.admin-invite-row {
  display: flex;
  width: 100%;
  gap: 10px;
}
.admin-invite-row :deep(.el-input) {
  flex: 1;
}
</style>
