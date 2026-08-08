<template>
  <div class="article-edit-container">
    <el-card>
      <el-form :model="form" :rules="rules" ref="articleForm">
        <el-form-item label="知识库" prop="knowledgeBaseId" v-if="!kbId">
          <el-select v-model="form.knowledgeBaseId" placeholder="请选择知识库">
            <el-option
                v-for="kb in knowledgeBases"
                :key="kb.id"
                :label="kb.name"
                :value="kb.id">
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="文章标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入标题"></el-input>
        </el-form-item>
        <el-form-item label="文章内容" prop="content">
          <div class="editor-toolbar">
            <el-button-group>
              <el-button size="mini" @click="insertImage">插入图片</el-button>
              <el-upload
                  :action="uploadUrl"
                  :with-credentials="true"
                  :show-file-list="false"
                  :on-success="handleImageSuccess">
                <el-button size="mini">上传图片</el-button>
              </el-upload>
            </el-button-group>
          </div>
          <el-input
              type="textarea"
              v-model="form.content"
              :rows="15"
              placeholder="请输入内容（支持Markdown语法）"></el-input>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="submitForm">保存</el-button>
          <el-button @click="cancel">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script>
import { API_BASE_URL } from '@/utils/request'
import { toUploadStorageKey } from '@/utils/upload'

export default {
  props: {
    articleId: {
      type: Number,
      default: null
    },
    kbId: {
      type: Number,
      default: null
    }
  },
  data() {
    return {
      form: {
        id: null,
        title: '',
        content: '',
        knowledgeBaseId: this.kbId || null
      },
      rules: {
        title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
        content: [{ required: true, message: '请输入内容', trigger: 'blur' }],
        knowledgeBaseId: [{ required: true, message: '请选择知识库', trigger: 'change' }]
      },
      knowledgeBases: [],
      uploadUrl: `${API_BASE_URL}/upload/image`
    }
  },
  created() {
    this.loadKnowledgeBases()
    if (this.articleId) {
      this.loadArticle()
    }
  },
  methods: {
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
    async loadArticle() {
      try {
        const res = await this.$axios.get('article/get', {
          params: { id: this.articleId }
        })
        if (res.success) {
          this.form = {
            id: res.data.id,
            title: res.data.title,
            content: res.data.content,
            knowledgeBaseId: res.data.knowledgeBaseId
          }
        } else {
          this.$message.error(res.message || '加载文章失败')
        }
      } catch (error) {
        this.$message.error(error.response?.data?.message || '加载文章失败')
      }
    },
    submitForm() {
      this.$refs.articleForm.validate(async valid => {
        if (valid) {
          try {
            let res
            if (this.form.id) {
              // 更新文章
              res = await this.$axios.post('article/update', this.form)
            } else {
              // 创建文章
              res = await this.$axios.post('article/create', this.form)
            }

            if (res.success) {
              this.$message.success(res.message)
              this.$router.push({
                path: '/article/list',
                query: { kbId: this.form.knowledgeBaseId }
              })
            } else {
              this.$message.error(res.message || '操作失败')
            }
          } catch (error) {
            this.$message.error(error.response?.data?.message || '操作失败')
          }
        }
      })
    },
    cancel() {
      this.$router.go(-1)
    },
    insertImage() {
      const url = prompt('请输入图片URL:')
      if (url) {
        this.form.content += `\n![图片描述](${toUploadStorageKey(url)})\n`
      }
    },
    handleImageSuccess(res) {
      if (res.success) {
        const storageKey = res.data?.storageKey || toUploadStorageKey(res.data)
        if (!storageKey?.startsWith('upload://')) {
          this.$message.error('上传响应缺少有效的图片文件键')
          return
        }
        this.form.content += `\n![图片描述](${storageKey})\n`
        this.$message.success('图片上传成功')
      } else {
        this.$message.error(res.message || '图片上传失败')
      }
    }
  }
}
</script>

<style scoped>
.article-edit-container {
  padding: 20px;
}
.editor-toolbar {
  margin-bottom: 10px;
}
</style>
