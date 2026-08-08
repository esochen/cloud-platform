<template>
  <div class="favorites-container">
    <el-card>
      <template #header>
        <div class="page-header">
          <div>
            <h2>我的收藏</h2>
            <p>我收藏且当前仍有权阅读的文章</p>
          </div>
        </div>
      </template>

      <el-table
        v-loading="loading"
        :data="favorites"
        empty-text="暂无收藏文章"
        border
      >
        <el-table-column label="文章标题" min-width="300">
          <template #default="{ row }">
            <router-link class="article-link" :to="`/article/detail/${row.articleId}`">
              {{ row.title }}
            </router-link>
          </template>
        </el-table-column>
        <el-table-column prop="knowledgeBaseName" label="知识库" min-width="180" />
        <el-table-column label="收藏时间" width="190">
          <template #default="{ row }">
            {{ formatTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" align="center">
          <template #default="{ row }">
            <el-button type="danger" link size="small" @click="unfavorite(row)">
              取消收藏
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
          @current-change="loadFavorites"
        />
      </div>
    </el-card>
  </div>
</template>

<script>
export default {
  name: 'Favorites',
  data() {
    return {
      loading: false,
      favorites: [],
      pagination: {
        page: 1,
        pageSize: 10,
        total: 0
      }
    }
  },
  created() {
    this.loadFavorites()
  },
  methods: {
    async loadFavorites() {
      this.loading = true
      try {
        const res = await this.$axios.get('article/favorites', {
          params: {
            page: this.pagination.page,
            pageSize: this.pagination.pageSize
          }
        })
        if (res.success) {
          this.favorites = res.data?.records || []
          this.pagination.total = res.data?.total || 0
          if (this.favorites.length === 0 && this.pagination.page > 1) {
            this.pagination.page -= 1
            await this.loadFavorites()
          }
        } else {
          this.$message.error(res.message || '加载收藏列表失败')
        }
      } catch (error) {
        this.$message.error(error.response?.data?.message || '加载收藏列表失败')
      } finally {
        this.loading = false
      }
    },
    handleSizeChange() {
      this.pagination.page = 1
      this.loadFavorites()
    },
    formatTime(value) {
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
    async unfavorite(row) {
      try {
        await this.$confirm(`确定取消收藏“${row.title}”吗？`, '取消收藏', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        })
        const res = await this.$axios.post('article/unfavorite', {
          articleId: row.articleId
        })
        if (res.success) {
          this.$message.success(res.message || '已取消收藏')
          await this.loadFavorites()
        } else {
          this.$message.error(res.message || '取消收藏失败')
        }
      } catch (error) {
        if (error !== 'cancel') {
          this.$message.error(error.response?.data?.message || '取消收藏失败')
        }
      }
    }
  }
}
</script>

<style scoped>
.favorites-container {
  padding: 20px;
}

.page-header h2 {
  margin: 0;
  font-size: 20px;
}

.page-header p {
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
