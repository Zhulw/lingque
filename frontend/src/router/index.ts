import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { getToken, getUserInfo } from '@/api/request'
import Landing from '@/views/landing/Landing.vue'
import Login from '@/views/login/Login.vue'
import MainLayout from '@/layouts/MainLayout.vue'
import Dashboard from '@/views/dashboard/Dashboard.vue'

const routes: RouteRecordRaw[] = [
  {
    path: '/',
    name: 'Landing',
    component: Landing,
    meta: { requiresAuth: false, title: '灵雀 GEO' }
  },
  {
    path: '/login',
    name: 'Login',
    component: Login,
    meta: { requiresAuth: false, title: '账号登录' }
  },
  {
    path: '/article/:id',
    name: 'PublicArticle',
    component: () => import('@/views/public-article/PublicArticle.vue'),
    meta: { requiresAuth: false, title: '文章详情' }
  },
  {
    path: '/workspace/recheck/:runId',
    name: 'RecheckReport',
    component: () => import('@/views/recheck-report/RecheckReport.vue'),
    meta: { requiresAuth: true, title: '文章回测报告' }
  },
  {
    path: '/workspace',
    component: MainLayout,
    meta: { requiresAuth: true },
    children: [
      {
        path: '',
        redirect: '/workspace/dashboard'
      },
      {
        path: 'dashboard',
        alias: '/dashboard',
        name: 'Dashboard',
        component: Dashboard,
        meta: { title: 'GEO 驾驶舱' }
      },
      {
        path: 'monitoring',
        alias: '/monitoring',
        name: 'MonitoringDashboard',
        component: () => import('@/views/monitoring/MonitoringDashboard.vue'),
        meta: { title: 'AI 可见度' }
      },
      {
        path: 'monitoring/runs',
        alias: '/monitoring/runs',
        name: 'MonitoringRuns',
        component: () => import('@/views/monitoring/MonitoringRuns.vue'),
        meta: { title: '检测任务' }
      },
      {
        path: 'monitoring/runs/:id',
        alias: '/monitoring/runs/:id',
        name: 'MonitoringRunDetail',
        component: () => import('@/views/monitoring/MonitoringRunDetail.vue'),
        meta: { title: '检测报告' }
      },
      {
        path: 'optimizer',
        alias: '/optimizer',
        name: 'Optimizer',
        component: () => import('@/views/optimizer/Optimizer.vue'),
        meta: { title: '自动优化引擎' }
      },
      {
        path: 'crawler',
        alias: '/crawler',
        name: 'Crawler',
        component: () => import('@/views/crawler/Crawler.vue'),
        meta: { title: 'AI 收录抓取' }
      },
      {
        path: 'eeat',
        alias: '/eeat',
        name: 'Eeat',
        component: () => import('@/views/eeat/Eeat.vue'),
        meta: { title: 'E-E-A-T 评分' }
      },
      {
        path: 'brand',
        alias: '/brand',
        name: 'Brand',
        component: () => import('@/views/brand/Brand.vue'),
        meta: { title: '品牌知识库' }
      },
      {
        path: 'keywords',
        alias: '/keywords',
        name: 'Keywords',
        component: () => import('@/views/keywords/Keywords.vue'),
        meta: { title: '关键词与问题' }
      },
      {
        path: 'articles',
        alias: '/articles',
        name: 'Articles',
        component: () => import('@/views/articles/Articles.vue'),
        meta: { title: '内容工坊' }
      },
      {
        path: 'media',
        alias: '/media',
        name: 'Media',
        component: () => import('@/views/media/Media.vue'),
        meta: { title: '媒体资源库' }
      },
      {
        path: 'publish',
        alias: '/publish',
        name: 'Publish',
        component: () => import('@/views/publish/Publish.vue'),
        meta: { title: '发布文章' }
      },
      {
        path: 'automations',
        alias: '/automations',
        name: 'Automations',
        component: () => import('@/views/automations/Automations.vue'),
        meta: { title: '自动发布' }
      },
      {
        path: 'records',
        alias: '/records',
        name: 'Records',
        component: () => import('@/views/records/Records.vue'),
        meta: { title: '发布记录' }
      },
      {
        path: 'wallet',
        alias: '/wallet',
        name: 'Wallet',
        component: () => import('@/views/wallet/Wallet.vue'),
        meta: { title: '套餐与额度', roles: ['TENANT_ADMIN'] }
      },
      {
        path: 'site',
        alias: '/site',
        name: 'Site',
        component: () => import('@/views/site/Site.vue'),
        meta: { title: '品牌知识站' }
      },
      {
        path: 'competitor',
        alias: '/competitor',
        name: 'Competitor',
        component: () => import('@/views/competitor/Competitor.vue'),
        meta: { title: '竞品情报' }
      },
      {
        path: 'alert',
        alias: '/alert',
        name: 'Alert',
        component: () => import('@/views/alert/Alert.vue'),
        meta: { title: 'AI 实时预警' }
      },
      {
        path: 'content-health',
        alias: '/content-health',
        name: 'ContentHealth',
        component: () => import('@/views/content-health/ContentHealth.vue'),
        meta: { title: '内容健康评分' }
      },
      {
        path: 'schema',
        alias: '/schema',
        name: 'Schema',
        component: () => import('@/views/schema/Schema.vue'),
        meta: { title: 'Schema 工具' }
      },
      {
        path: 'cross-border',
        alias: '/cross-border',
        name: 'CrossBorder',
        component: () => import('@/views/cross-border/CrossBorder.vue'),
        meta: { title: '跨境 GEO' }
      },
      {
        path: 'shopping',
        alias: '/shopping',
        name: 'Shopping',
        component: () => import('@/views/shopping/ShoppingTracking.vue'),
        meta: { title: 'AI 购物搜索追踪' }
      },
      {
        path: 'members',
        alias: '/members',
        name: 'Members',
        component: () => import('@/views/members/Members.vue'),
        meta: { title: '成员权限', roles: ['TENANT_ADMIN'] }
      },
      {
        path: 'settings',
        alias: '/settings',
        name: 'Settings',
        component: () => import('@/views/settings/Settings.vue'),
        meta: { title: '系统设置', roles: ['TENANT_ADMIN'] }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/'
  }
]

type UserRole = 'PLATFORM_ADMIN' | 'TENANT_ADMIN' | 'TENANT_MEMBER' | 'UNKNOWN'

function normalizeRole(role?: string): UserRole {
  const value = String(role || '').trim().toUpperCase().replace(/-/g, '_')

  if (value === 'PLATFORM_ADMIN') return 'PLATFORM_ADMIN'
  if (value === 'TENANT_ADMIN' || value === 'CLIENT' || value === 'ADMIN') return 'TENANT_ADMIN'
  if (value === 'TENANT_MEMBER' || value === 'MEMBER') return 'TENANT_MEMBER'

  return 'UNKNOWN'
}

function getRequiredRoles(to: any): UserRole[] {
  return to.matched.flatMap((record: any) => {
    const roles = record.meta?.roles
    return Array.isArray(roles) ? roles : []
  })
}

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, _from, next) => {
  const token = getToken()
  const user = getUserInfo()
  const hasLoginState = !!token && !!user

  const requiresAuth =
    to.matched.some((record) => record.meta.requiresAuth === true) ||
    to.path.startsWith('/workspace') ||
    to.path === '/dashboard'

  if (requiresAuth && !hasLoginState) {
    next({
      path: '/login',
      query: {
        redirect: to.fullPath
      }
    })
    return
  }

  const requiredRoles = getRequiredRoles(to)
  if (hasLoginState && requiredRoles.length > 0) {
    const currentRole = normalizeRole((user as any)?.role)

    if (!requiredRoles.includes(currentRole)) {
      next('/workspace/dashboard')
      return
    }
  }

  next()
})

export default router
