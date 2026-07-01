import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { getToken } from '@/api/request'

const routes: RouteRecordRaw[] = [
  {
    path: '/workspace/recheck/:runId',
    name: 'RecheckReport',
    component: () => import('@/views/RecheckReport.vue'),
    meta: { requiresAuth: true, title: '文章回测报告' }
  },
  {
    path: '/article/:id',
    name: 'PublicArticle',
    component: () => import('@/views/PublicArticle.vue'),
    meta: { requiresAuth: false, title: '文章详情' }
  },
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
        redirect: '/workspace/dashboard'
      },
      {
        path: '/workspace',
        redirect: '/workspace/dashboard'
      },
      {
        path: '/workspace/dashboard',
        alias: '/dashboard',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { title: '全局驾驶舱' }
      },

      {
        path: '/workspace/monitoring',
        alias: '/monitoring',
        name: 'MonitoringDashboard',
        component: () => import('@/views/monitoring/MonitoringDashboard.vue'),
        meta: { title: 'AI 可见度' }
      },
      {
        path: '/workspace/monitoring/runs',
        alias: '/monitoring/runs',
        name: 'MonitoringRuns',
        component: () => import('@/views/monitoring/MonitoringRuns.vue'),
        meta: { title: '检测任务' }
      },
      {
        path: '/workspace/monitoring/runs/:id',
        alias: '/monitoring/runs/:id',
        name: 'MonitoringRunDetail',
        component: () => import('@/views/monitoring/MonitoringRunDetail.vue'),
        meta: { title: '检测报告' }
      },

      {
        path: '/workspace/optimizer',
        alias: '/optimizer',
        name: 'Optimizer',
        component: () => import('@/views/Placeholder.vue'),
        meta: { title: '自动优化引擎' }
      },
      {
        path: '/workspace/crawler',
        alias: '/crawler',
        name: 'Crawler',
        component: () => import('@/views/Placeholder.vue'),
        meta: { title: 'AI 收录抓取' }
      },
      {
        path: '/workspace/eeat',
        alias: '/eeat',
        name: 'Eeat',
        component: () => import('@/views/Placeholder.vue'),
        meta: { title: 'E-E-A-T 评分' }
      },

      {
        path: '/workspace/brand',
        alias: '/brand',
        name: 'Brand',
        component: () => import('@/views/Brand.vue'),
        meta: { title: '品牌知识库' }
      },
      {
        path: '/workspace/keywords',
        alias: '/keywords',
        name: 'Keywords',
        component: () => import('@/views/Keywords.vue'),
        meta: { title: '关键词与问题' }
      },
      {
        path: '/workspace/articles',
        alias: '/articles',
        name: 'Articles',
        component: () => import('@/views/Articles.vue'),
        meta: { title: '内容工坊' }
      },

      {
        path: '/workspace/media',
        alias: '/media',
        name: 'Media',
        component: () => import('@/views/Media.vue'),
        meta: { title: '媒体资源库' }
      },
      {
        path: '/workspace/publish',
        alias: '/publish',
        name: 'Publish',
        component: () => import('@/views/Publish.vue'),
        meta: { title: '发布文章' }
      },
      {
        path: '/workspace/automations',
        alias: '/automations',
        name: 'Automations',
        component: () => import('@/views/Automations.vue'),
        meta: { title: '自动发布' }
      },
      {
        path: '/workspace/records',
        alias: '/records',
        name: 'Records',
        component: () => import('@/views/Records.vue'),
        meta: { title: '发布记录' }
      },

      {
        path: '/workspace/wallet',
        alias: '/wallet',
        name: 'Wallet',
        component: () => import('@/views/Wallet.vue'),
        meta: { title: '余额与订单' }
      },
      {
        path: '/workspace/site',
        alias: '/site',
        name: 'Site',
        component: () => import('@/views/Site.vue'),
        meta: { title: '品牌知识站' }
      },
      {
        path: '/workspace/members',
        alias: '/members',
        name: 'Members',
        component: () => import('@/views/Members.vue'),
        meta: { title: '成员权限' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/workspace/dashboard'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, _from, next) => {
  const token = getToken()
  const requiresAuth = to.meta.requiresAuth !== false

  if (requiresAuth && !token) {
    next('/login')
  } else if (to.path === '/login' && token) {
    next('/workspace/dashboard')
  } else {
    next()
  }
})

export default router
