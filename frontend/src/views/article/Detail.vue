<template>
  <div class="article-detail-container">
    <el-card>
      <div class="article-header">
        <h2>{{ article.title }}</h2>
        <div class="meta">
          <span>发布于 {{ formatDate(article.createdAt) }}</span>
          <span>最后更新 {{ formatDate(article.updatedAt) }}</span>
          <el-button
              type="text"
              icon="el-icon-edit"
              @click="editArticle"
              v-if="canEdit">
            编辑
          </el-button>
        </div>
      </div>

      <div
          class="article-content markdown-body"
          v-html="compiledContent"
          @error.capture="handleContentImageError"></div>

      <div class="action-bar">
        <el-button
            :type="isLiked ? 'danger' : 'primary'"
            @click="toggleLike">
          {{ isLiked ? '取消点赞' : '点赞' }} ({{ likeCount }})
        </el-button>
        <el-button
            :type="isFavorited ? 'warning' : 'default'"
            @click="toggleFavorite">
          {{ isFavorited ? '取消收藏' : '收藏' }}
        </el-button>
      </div>
    </el-card>

    <el-card class="comment-section">
      <template #header>
        <span>评论 ({{ comments.length }})</span>
      </template>

      <div class="comment-form">
        <el-input
            type="textarea"
            :rows="3"
            v-model="commentContent"
            placeholder="写下你的评论..."></el-input>
        <div class="comment-action">
          <el-button
              type="primary"
              size="small"
              @click="submitComment">
            发表评论
          </el-button>
        </div>
      </div>

      <div class="comment-list">
        <div v-for="comment in comments" :key="comment.id" class="comment-item">
          <div class="comment-main">
            <el-avatar :size="40" :src="resolveAvatar(comment.avatar)"></el-avatar>
            <div class="comment-content">
              <div class="comment-author">{{ comment.authorName }}</div>
              <div class="comment-text">{{ comment.content }}</div>
              <div class="comment-meta">
                <span>{{ formatDate(comment.createdAt) }}</span>
                <el-button
                    type="text"
                    size="mini"
                    @click="replyComment(comment)">
                  回复
                </el-button>
                <el-button
                    type="text"
                    size="mini"
                    @click="deleteComment(comment.id)"
                    v-if="canDeleteComment(comment)">
                  删除
                </el-button>
              </div>
            </div>
          </div>

          <div v-for="reply in comment.children" :key="reply.id" class="comment-reply">
            <el-avatar :size="32" :src="resolveAvatar(reply.avatar)"></el-avatar>
            <div class="comment-content">
              <div class="comment-author">{{ reply.authorName }}</div>
              <div class="comment-text">{{ reply.content }}</div>
              <div class="comment-meta">
                <span>{{ formatDate(reply.createdAt) }}</span>
                <el-button
                    type="text"
                    size="mini"
                    @click="deleteComment(reply.id)"
                    v-if="canDeleteComment(reply)">
                  删除
                </el-button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script>
import { renderMarkdown } from '@/utils/markdown'
import { resolveUploadUrl } from '@/utils/upload'

export default {
  data() {
    return {
      article: {
        id: null,
        title: '',
        content: '',
        createdAt: '',
        updatedAt: '',
        authorId: null,
        knowledgeBaseId: null
      },
      comments: [],
      commentContent: '',
      replyTo: null,
      isLiked: false,
      likeCount: 0,
      isFavorited: false,
      defaultAvatar: 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png',
      currentUser: null
    }
  },
  computed: {
    compiledContent() {
      return renderMarkdown(this.article.content)
    },
    canEdit() {
      return this.currentUser &&
          (this.currentUser.id === this.article.authorId || this.currentUser.role === 'admin')
    }
  },
  created() {
    this.loadArticle()
    this.loadComments()
    this.refreshLikeData()
    this.loadFavoriteStatus({ silent: true })
    this.loadCurrentUser()
  },
  methods: {
    formatDate(value) {
      if (!value) return ''
      return new Date(value).toLocaleString()
    },
    resolveAvatar(value) {
      return resolveUploadUrl(value) || this.defaultAvatar
    },
    async loadArticle() {
      try {
        const res = await this.$axios.get('article/get', {
          params: { id: this.$route.params.id }
        })
        if (res.success) {
          this.article = res.data
        } else {
          this.$message.error(res.message || '加载文章失败')
          this.$router.go(-1)
        }
      } catch (error) {
        this.$message.error(error.response?.data?.message || '加载文章失败')
        this.$router.go(-1)
      }
    },
    async loadCurrentUser() {
      try {
        const res = await this.$axios.get('auth/current')
        this.currentUser = res.success ? res.data : null
      } catch (error) {
        this.currentUser = null
      }
    },
    async loadComments() {
      try {
        const res = await this.$axios.get('comment', {
          params: {
            action: 'tree',
            articleId: this.$route.params.id
          }
        })
        if (res.success) {
          this.comments = res.data
        } else {
          this.$message.error(res.message || '加载评论失败')
        }
      } catch (error) {
        this.$message.error(error.response?.data?.message || '加载评论失败')
      }
    },
    async loadLikeCount({ silent = false } = {}) {
      try {
        const res = await this.$axios.get('article/like/count', {
          params: {
            articleId: this.$route.params.id
          }
        })
        if (res.success) {
          this.likeCount = res.data
          return true
        } else {
          if (!silent) {
            this.$message.error(res.message || '获取点赞数失败')
          }
          return false
        }
      } catch (error) {
        if (!silent) {
          this.$message.error(error.response?.data?.message || '获取点赞数失败')
        }
        return false
      }
    },
    async loadCurrentLikeStatus({ silent = false } = {}) {
      try {
        const res = await this.$axios.get('article/like/status', {
          params: {
            articleId: this.$route.params.id
          }
        })
        if (res.success) {
          this.isLiked = Boolean(res.data)
          return true
        }
        if (!silent) {
          this.$message.error(res.message || '获取点赞状态失败')
        }
        return false
      } catch (error) {
        if (error.response?.status === 401) {
          this.isLiked = false
          return false
        }
        if (!silent) {
          this.$message.error(error.response?.data?.message || '获取点赞状态失败')
        }
        return false
      }
    },
    async refreshLikeData({ silent = false } = {}) {
      await Promise.all([
        this.loadLikeCount({ silent }),
        this.loadCurrentLikeStatus({ silent })
      ])
    },
    async toggleLike() {
      try {
        let res
        const wasLiked = this.isLiked
        if (wasLiked) {
          res = await this.$axios.post('article/unlike', {
            articleId: this.$route.params.id
          })
        } else {
          res = await this.$axios.post('article/like', {
            articleId: this.$route.params.id
          })
        }
        if (!res.success) {
          this.$message.warning(res.message || (wasLiked ? '取消点赞失败' : '该文章已点赞'))
          await this.refreshLikeData({ silent: true })
          return
        }
        this.isLiked = !wasLiked
        await this.refreshLikeData({ silent: true })
        this.$message.success(res.message || (this.isLiked ? '点赞成功' : '已取消点赞'))
      } catch (error) {
        if (error.response?.status === 401) {
          this.$message.warning('请先登录后再点赞')
          this.$router.push({
            path: '/login',
            query: { redirect: this.$route.fullPath }
          })
          return
        }
        this.$message.error(error.response?.data?.message || '操作失败')
      }
    },
    async loadFavoriteStatus({ silent = false } = {}) {
      try {
        const res = await this.$axios.get('article/favorite/status', {
          params: { articleId: this.$route.params.id }
        })
        if (res.success) {
          this.isFavorited = Boolean(res.data)
          return true
        }
        if (!silent) {
          this.$message.error(res.message || '获取收藏状态失败')
        }
      } catch (error) {
        if (error.response?.status === 401) {
          this.isFavorited = false
          return false
        }
        if (!silent) {
          this.$message.error(error.response?.data?.message || '获取收藏状态失败')
        }
      }
      return false
    },
    async toggleFavorite() {
      const wasFavorited = this.isFavorited
      try {
        const endpoint = wasFavorited ? 'article/unfavorite' : 'article/favorite'
        const res = await this.$axios.post(endpoint, {
          articleId: this.$route.params.id
        })
        if (res.success) {
          this.isFavorited = !wasFavorited
          this.$message.success(res.message || (this.isFavorited ? '收藏成功' : '已取消收藏'))
        } else {
          this.$message.warning(res.message || '收藏操作失败')
          await this.loadFavoriteStatus({ silent: true })
        }
      } catch (error) {
        if (error.response?.status === 401) {
          this.$message.warning('请先登录后再收藏')
          this.$router.push({
            path: '/login',
            query: { redirect: this.$route.fullPath }
          })
          return
        }
        this.$message.error(error.response?.data?.message || '收藏操作失败')
        await this.loadFavoriteStatus({ silent: true })
      }
    },
    handleContentImageError(event) {
      const image = event.target
      if (!image || image.tagName !== 'IMG' || image.dataset.invalidImageHandled) {
        return
      }

      image.dataset.invalidImageHandled = 'true'
      const notice = document.createElement('span')
      notice.className = 'invalid-image-notice'
      notice.textContent = '图片已失效，请重新上传'
      image.replaceWith(notice)
    },
    async submitComment() {
      if (!this.commentContent.trim()) {
        this.$message.warning('评论内容不能为空')
        return
      }

      try {
        const params = {
          articleId: this.$route.params.id,
          content: this.commentContent
        }

        if (this.replyTo) {
          params.parentId = this.replyTo.id
        }

        const res = await this.$axios.post('comment', params)
        if (res.success) {
          this.$message.success(res.message || '评论成功')
          this.commentContent = ''
          this.replyTo = null
          this.loadComments()
        } else {
          this.$message.error(res.message || '发表评论失败')
        }
      } catch (error) {
        this.$message.error(error.response?.data?.message || '发表评论失败')
      }
    },
    replyComment(comment) {
      this.replyTo = comment
      this.commentContent = `@${comment.authorName} `
      this.$nextTick(() => {
        document.querySelector('.comment-form textarea').focus()
      })
    },
    async deleteComment(commentId) {
      try {
        await this.$confirm('确定删除该评论吗？', '提示', {
          type: 'warning'
        })
        const res = await this.$axios.delete('comment', {
          params: { commentId }
        })
        if (res.success) {
          this.$message.success(res.message || '删除成功')
          this.loadComments()
        } else {
          this.$message.error(res.message || '删除失败')
        }
      } catch (error) {
        if (error !== 'cancel') {
          this.$message.error(error.response?.data?.message || '删除失败')
        }
      }
    },
    canDeleteComment(comment) {
      return this.currentUser &&
          (this.currentUser.id === comment.authorId || this.currentUser.role === 'admin')
    },
    editArticle() {
      this.$router.push(`/article/edit?id=${this.article.id}`)
    }
  }
}
</script>

<style scoped>
.article-detail-container {
  padding: 20px;
  max-width: 1000px;
  margin: 0 auto;
}
.article-header {
  margin-bottom: 20px;
}
.article-header h2 {
  margin: 0 0 10px 0;
}
.meta {
  color: #999;
  font-size: 14px;
}
.meta span {
  margin-right: 15px;
}
.article-content {
  line-height: 1.8;
}
.article-content :deep(.invalid-image-notice) {
  display: inline-block;
  padding: 10px 14px;
  color: #c45656;
  background: #fef0f0;
  border: 1px solid #fde2e2;
  border-radius: 4px;
}
.action-bar {
  display: flex;
  justify-content: center;
  gap: 12px;
  margin-top: 30px;
}
.comment-section {
  margin-top: 30px;
}
.comment-form {
  margin-bottom: 20px;
}
.comment-action {
  margin-top: 10px;
  text-align: right;
}
.comment-item {
  margin-bottom: 20px;
}
.comment-main {
  display: flex;
}
.comment-reply {
  display: flex;
  margin: 10px 0 10px 50px;
}
.comment-content {
  margin-left: 10px;
  flex: 1;
}
.comment-author {
  font-weight: bold;
  margin-bottom: 5px;
}
.comment-text {
  margin-bottom: 5px;
}
.comment-meta {
  color: #999;
  font-size: 12px;
}
.comment-meta button {
  padding: 0;
  margin-left: 10px;
}
.markdown-body >>> pre {
  background-color: #f6f8fa;
  padding: 16px;
  border-radius: 3px;
}
.markdown-body >>> code {
  background-color: rgba(27,31,35,.05);
  padding: .2em .4em;
  border-radius: 3px;
}
</style>
