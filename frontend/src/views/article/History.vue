<template>
  <div class="history-container">
    <el-card>
      <template #header>
        <div class="history-header">
          <div>
            <h2>最近浏览</h2>
            <p>我最近浏览过的文章</p>
          </div>
          <el-button
            type="danger"
            size="small"
            :disabled="historyList.length === 0"
            @click="deleteAllHistory"
          >
            清空全部
          </el-button>
        </div>
      </template>

      <el-table
        v-loading="loading"
        :data="historyList"
        empty-text="暂无浏览记录"
        border
      >
        <el-table-column label="文章标题" min-width="320">
          <template #default="{ row }">
            <router-link class="article-link" :to="`/article/detail/${row.articleId}`">
              {{ row.title }}
            </router-link>
          </template>
        </el-table-column>
        <el-table-column label="最近浏览时间" width="190">
          <template #default="{ row }">
            {{ formatViewTime(row.viewTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" align="center">
          <template #default="{ row }">
            <el-button type="danger" link size="small" @click="deleteHistory(row.id)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="pagination.total > 0" class="pagination-container">
        <el-pagination
          v-model:current-page="pagination.page"
          v-model:page-size="pagination.pageSize"
          :page-sizes="[10, 20, 30, 50]"
          layout="total, sizes, prev, pager, next"
          :total="pagination.total"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </el-card>
  </div>
</template>

<script>
export default {
  data() {
    return {
      loading: false,
      historyList: [],
      pagination: {
        page: 1,
        pageSize: 10,
        total: 0
      }
    }
  },
  created() {
    this.loadHistory()
  },
  methods: {
    async loadHistory() {
      this.loading = true
      try {
        const res = await this.$axios.get('viewHistory/list', {
          params: {
            page: this.pagination.page,
            pageSize: this.pagination.pageSize
          }
        })
        if (res.success) {
          this.historyList = res.data?.records || []
          this.pagination.total = res.data?.total || 0
          if (this.historyList.length === 0 && this.pagination.page > 1) {
            this.pagination.page -= 1
            await this.loadHistory()
          }
        } else {
          this.$message.error(res.message || '加载浏览历史失败')
        }
      } catch (error) {
        this.$message.error(error.response?.data?.message || '加载浏览历史失败')
      } finally {
        this.loading = false
      }
    },
    formatViewTime(value) {
      if (!value) return '—'
      const date = new Date(value)
      if (Number.isNaN(date.getTime())) return '—'
      return new Intl.DateTimeFormat('zh-CN', {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
        second: '2-digit',
        hour12: false
      }).format(date).replaceAll('/', '-')
    },
    handleSizeChange() {
      this.pagination.page = 1
      this.loadHistory()
    },
    handleCurrentChange() {
      this.loadHistory()
    },
    async deleteHistory(id) {
      try {
        await this.$confirm('确定删除这条浏览记录吗？', '删除确认', {
          confirmButtonText: '删除',
          cancelButtonText: '取消',
          type: 'warning'
        })
        const res = await this.$axios.post('viewHistory/delete', { id })
        if (res.success) {
          this.$message.success(res.message || '删除成功')
          await this.loadHistory()
        } else {
          this.$message.error(res.message || '删除失败')
        }
      } catch (error) {
        if (error !== 'cancel') {
          this.$message.error(error.response?.data?.message || '删除失败')
        }
      }
    },
    async deleteAllHistory() {
      try {
        await this.$confirm('确定清空自己的全部浏览记录吗？', '清空确认', {
          confirmButtonText: '清空',
          cancelButtonText: '取消',
          type: 'warning'
        })
        const res = await this.$axios.post('viewHistory/deleteAll')
        if (res.success) {
          this.$message.success(res.message || '浏览记录已清空')
          this.pagination.page = 1
          await this.loadHistory()
        } else {
          this.$message.error(res.message || '清空失败')
        }
      } catch (error) {
        if (error !== 'cancel') {
          this.$message.error(error.response?.data?.message || '清空失败')
        }
      }
    }
  }
}
</script>

<style scoped>
.history-container {
  padding: 20px;
}

.history-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
}

.history-header h2 {
  margin: 0;
  font-size: 20px;
}

.history-header p {
  margin: 6px 0 0;
  color: #909399;
  font-size: 13px;
}

.article-link {
  color: #409eff;
  text-decoration: none;
}

.article-link:hover {
  text-decoration: underline;
}

.pagination-container {
  display: flex;
  justify-content: center;
  margin-top: 20px;
}
</style>
