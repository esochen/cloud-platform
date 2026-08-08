<template>
  <div class="register-container">
    <el-card class="register-box">
      <h2>用户注册</h2>
      <el-form :model="form" :rules="rules" ref="registerForm">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名"></el-input>
        </el-form-item>
        <el-form-item prop="email">
          <el-input v-model="form.email" placeholder="邮箱"></el-input>
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码"></el-input>
        </el-form-item>
        <el-form-item prop="code" class="code-item">
          <el-input v-model="form.code" placeholder="验证码" style="width:60%"></el-input>
          <el-button
              :disabled="codeDisabled"
              @click="sendCode"
              style="width:38%; margin-left:2%">
            {{ codeText }}
          </el-button>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleRegister" style="width:100%">注册</el-button>
        </el-form-item>
      </el-form>
      <div class="links">
        <router-link to="/login">已有账号？立即登录</router-link>
      </div>
    </el-card>
  </div>
</template>

<script>
export default {
  data() {
    return {
      form: {
        username: '',
        email: '',
        password: '',
        code: ''
      },
      rules: {
        username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
        email: [
          { required: true, message: '请输入邮箱', trigger: 'blur' },
          { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
        ],
        password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
        code: [{ required: true, message: '请输入验证码', trigger: 'blur' }]
      },
      codeDisabled: false,
      codeText: '获取验证码',
      countdown: 60
    }
  },
  methods: {
    async sendCode() {
      if (!this.form.email) {
        this.$message.warning('请先输入邮箱')
        return
      }

      try {
        const res = await this.$axios.post('auth/sendEmailCode', {
          email: this.form.email
        })

        if (res.success) {
          this.$message.success(res.message)
          this.startCountdown()
        } else {
          this.$message.error(res.message || '发送失败，请重试')
        }
      } catch (error) {
        this.$message.error(error.response?.data?.message || '验证码发送失败')
      }
    },
    startCountdown() {
      this.codeDisabled = true
      const timer = setInterval(() => {
        this.codeText = `${this.countdown}秒后重新获取`
        this.countdown--
        if (this.countdown < 0) {
          clearInterval(timer)
          this.codeText = '获取验证码'
          this.countdown = 60
          this.codeDisabled = false
        }
      }, 1000)
    },
    handleRegister() {
      this.$refs.registerForm.validate(async valid => {
        if (valid) {
          try {
            const res = await this.$axios.post('auth/register', this.form, {
              headers: {
                'Content-Type': 'application/json'
              }
            })
            if (res.success) {
              this.$message.success(res.message)
              this.$router.push('/login')
            } else {
              this.$message.error(res.message || '注册失败')
            }
          } catch (error) {
            this.$message.error(error.response?.data?.message || '注册异常')
          }
        }
      })
    }
  }
}
</script>

<style scoped>
.register-container {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  background: #f5f7fa;
}
.register-box {
  width: 450px;
  padding: 30px;
}
.code-item {
  display: flex;
}
.links {
  text-align: right;
  margin-top: 10px;
}
</style>
