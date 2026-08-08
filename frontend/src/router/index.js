import { createRouter, createWebHistory } from 'vue-router' // Vue 3 专用导入方式
import Login from '@/views/auth/Login.vue'
import Register from '@/views/auth/Register.vue'
import Profile from '@/views/user/Profile.vue'
import Layout from '@/components/Layout.vue' // 确保文件路径正确
import request from '@/utils/request'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL), // Vue 3 使用 createWebHistory
  routes: [
    {
      path: '/login',
      name: 'Login',
      component: Login
    },
    {
      path: '/register',
      name: 'Register',
      component: Register
    },
    {
      path: '/',
      component: Layout,
      meta: { requiresAuth: true },
      children: [
        {
          path: '',
          redirect: '/knowledge'
        },
        {
          path: 'knowledge',
          name: 'Knowledge',
          component: () => import('@/views/knowledge/List.vue')
        },
        {
          path: 'profile',
          name: 'Profile',
          component: Profile
        },
        {
          path: 'history',
          alias: '/article/history',
          name: 'History',
          component: () => import('@/views/article/History.vue')
        },
        {
          path: 'favorites',
          name: 'Favorites',
          component: () => import('@/views/article/Favorites.vue')
        },
        {
          path: 'article/list',
          name: 'ArticleList',
          component: () => import('@/views/article/List.vue')
        },
        {
          path: 'article/edit',
          name: 'ArticleEdit',
          component: () => import('@/views/article/Edit.vue'),
          props: route => ({
            articleId: route.query.id ? Number(route.query.id) : null,
            kbId: route.query.kbId ? Number(route.query.kbId) : null
          })
        }
      ]
    },
    {
      path: '/article/detail/:id',
      name: 'ArticleDetail',
      component: () => import('@/views/article/Detail.vue')
    },
    {
      path: '/:pathMatch(.*)*', // Vue 3 的通配符路由写法
      redirect: '/login'
    }
  ]
})

router.beforeEach(async (to) => {
  const requiresAuth = to.matched.some(record => record.meta.requiresAuth)
  if (!requiresAuth) {
    return true
  }

  try {
    const res = await request.get('auth/current')
    if (res.success) {
      return true
    }
  } catch {
    // 网络错误或 401 均按未登录处理，避免进入受保护页面
  }

  return {
    path: '/login',
    query: { redirect: to.fullPath }
  }
})

export default router
