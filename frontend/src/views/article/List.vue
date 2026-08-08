<template>
  <div class="article-list-container">
    <div class="filter-container">
      <el-select
          v-model="filter.kbId"
          placeholder="全部知识库"
          clearable
          @change="handleFilter">
        <el-option
            v-for="kb in knowledgeBases"
            :key="kb.id"
            :label="kb.name"
            :value="kb.id">
        </el-option>
      </el-select>
      <el-input
          v-model="filter.keyword"
          placeholder="搜索文章"
          style="width: 300px; margin-left: 10px"
          @keyup.enter="handleFilter">
        <template #append>
          <el-button icon="el-icon-search" @click="handleFilter"></el-button>
        </template>
      </el-input>
      <el-button
          type="primary"
          style="margin-left: 10px"
          @click="createArticle">
        新建文章
      </el-button>
    </div>

    <el-table :data="list" border>
      <el-table-column prop="title" label="标题" width="200"></el-table-column>
      <el-table-column prop="knowledgeBaseName" label="所属知识库" width="180"></el-table-column>
      <el-table-column label="内容摘要" width="300">
        <template #default="{ row }">
          {{ contentPreview(row.content) }}
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" width="180"></el-table-column>
      <el-table-column label="操作" width="260">
        <template #default="{ row }">
          <el-button size="small" type="primary" @click="viewArticle(row.id)">查看</el-button>
          <el-button size="mini" @click="editArticle(row.id)">编辑</el-button>
          <el-button size="mini" type="danger" @click="deleteArticle(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination-container">
      <el-pagination
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
          :current-page="pagination.page"
          :page-sizes="[10, 20, 30, 50]"
          :page-size="pagination.pageSize"
          layout="total, sizes, prev, pager, next, jumper"
          :total="pagination.total">
      </el-pagination>
    </div>
  </div>
</template>

<script>
export default {
  data() {
    const routeKnowledgeBaseId = this.$route.query.kbId
    return {
      list: [],
      knowledgeBases: [],
      filter: {
        kbId: routeKnowledgeBaseId ? Number(routeKnowledgeBaseId) : null,
        keyword: ''
      },
      pagination: {
        page: 1,
        pageSize: 10,
        total: 0
      }
    }
  },
  created() {
    this.loadKnowledgeBases()
    this.loadList()
  },
  methods: {
    contentPreview(value) {
      if (!value) return ''
      const text = value.replace(/[#*`\[\]]/g, '')
      return text.length > 50 ? text.substring(0, 50) + '...' : text
    },
    async loadKnowledgeBases() {
      try {
        const res = await this.$axios.get('knowledgebase/my')
        if (res.success) {
          this.knowledgeBases = res.data
        } else {
          this.$message.error(res.message || '加载知识库失败')
        }
      } catch (error) {
        this.$message.error(error.response?.data?.message || '加载知识库失败')
      }
    },
    async loadList() {
      try {
        const params = {
          page: this.pagination.page,
          pageSize: this.pagination.pageSize,
          ...this.filter
        }

        const res = await this.$axios.get('article/search', { params })
        if (res.success) {
          this.list = res.data.items.map(item => {
            const kb = this.knowledgeBases.find(k => k.id === item.knowledgeBaseId) || {}
            return {
              ...item,
              knowledgeBaseName: kb.name || '未知知识库'
            }
          })
          this.pagination.total = res.data.total
        } else {
          this.$message.error(res.message || '加载文章列表失败')
        }
      } catch (error) {
        this.$message.error(error.response?.data?.message || '加载文章列表失败')
      }
    },
    handleFilter() {
      this.pagination.page = 1
      this.loadList()
    },
    handleSizeChange(val) {
      this.pagination.pageSize = val
      this.loadList()
    },
    handleCurrentChange(val) {
      this.pagination.page = val
      this.loadList()
    },
    createArticle() {
      const kbId = this.filter.kbId
      this.$router.push({
        path: '/article/edit',
        query: kbId ? { kbId } : {}
      })
    },
    editArticle(id) {
      this.$router.push(`/article/edit?id=${id}`)
    },
    viewArticle(id) {
      this.$router.push(`/article/detail/${id}`)
    },
    async deleteArticle(id) {
      try {
        await this.$confirm('确定删除该文章吗？', '提示', {
          type: 'warning'
        })
        const res = await this.$axios.post('article/delete', { id })
        if (res.success) {
          this.$message.success(res.message)
          this.loadList()
        } else {
          this.$message.error(res.message || '删除失败')
        }
      } catch (error) {
        if (error !== 'cancel') {
          this.$message.error(error.response?.data?.message || '删除失败')
        }
      }
    }
  }
}
</script>

<style scoped>
.article-list-container {
  padding: 20px;
}
.filter-container {
  margin-bottom: 20px;
}
.pagination-container {
  margin-top: 20px;
  text-align: center;
}
</style>
