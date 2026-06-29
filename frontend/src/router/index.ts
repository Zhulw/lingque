import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { getToken } from '@/api/request'

// 路由配置
const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    meta: { requiresAuth: true },
    children: [
      {
        path: '',
        redirect: '/dashboard'
      },
      {
        path: '/dashboard',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { title: '全局驾驶舱' }
      },
      {
        path: '/wallet',
        name: 'Wallet',
        component: () => import('@/views/Wallet.vue'),
        meta: { title: '余额与订单' }
      },
      {
        path: '/articles',
        name: 'Articles',
        component: () => import('@/views/Articles.vue'),
        meta: { title: '内容工坊' }
      },
      {
        path: '/brand',
        name: 'Brand',
        component: () => import('@/views/Brand.vue'),
        meta: { title: '品牌知识库' }
      },
      {
        path: '/keywords',
        name: 'Keywords',
        component: () => import('@/views/Keywords.vue'),
        meta: { title: '关键词与问题' }
      },
      {
        path: '/media',
        name: 'Media',
        component: () => import('@/views/Media.vue'),
        meta: { title: '媒体资源库' }
      },
      {
        path: '/monitoring',
        name: 'Monitoring',
        component: () => import('@/views/Monitoring.vue'),
        meta: { title: 'AI 可见度' }
      },
      {
        path: '/publish',
        name: 'Publish',
        component: () => import('@/views/Publish.vue'),
        meta: { title: '发布文章' }
      },
      {
        path: '/automations',
        name: 'Automations',
        component: () => import('@/views/Automations.vue'),
        meta: { title: '自动发布' }
      },
      {
        path: '/records',
        name: 'Records',
        component: () => import('@/views/Records.vue'),
        meta: { title: '发布记录' }
      },
      {
        path: '/site',
        name: 'Site',
        component: () => import('@/views/Site.vue'),
        meta: { title: '品牌知识站' }
      },
      {
        path: '/members',
        name: 'Members',
        component: () => import('@/views/Members.vue'),
        meta: { title: '成员权限' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/dashboard'
  }
]

// 创建路由实例
const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫 - 检查登录状态
router.beforeEach((to, _from, next) => {
  const token = getToken()
  const requiresAuth = to.meta.requiresAuth !== false

  if (requiresAuth && !token) {
    // 需要登录但未登录，跳转到登录页
    next('/login')
  } else if (to.path === '/login' && token) {
    // 已登录但访问登录页，跳转到首页
    next('/dashboard')
  } else {
    next()
  }
})

export default router