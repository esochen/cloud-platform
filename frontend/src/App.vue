<script setup>
import { RouterView } from 'vue-router'
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()

// 页面加载时检查路由并重定向
onMounted(() => {
  if (window.location.pathname === '/') {
    router.replace('/login') // 强制跳转到登录页
  }
})
</script>

<template>
  <router-view></router-view>
</template>

<style>
/* 全局样式 */
body {
  margin: 0;
  font-family: Arial, sans-serif;
  background-color: #f5f5f5; /* 示例背景色 */
}
</style>
