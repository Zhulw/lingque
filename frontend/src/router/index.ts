import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { clearAuthStorage, getToken, getUserInfo } from '@/api/request'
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
    meta: { requiresAuth: true, title: '文章回测报告', workspaceSection: 'analytics' }
  },
  {
    path: '/workspace',
    component: MainLayout,
    meta: {
      requiresAuth: true,
      roles: ['TENANT_ADMIN', 'TENANT_MEMBER']
    },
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
        meta: { title: 'GEO 运营工作台', workspaceSection: 'home' }
      },
      {
        path: 'flywheel',
        alias: '/flywheel',
        name: 'FlywheelDashboard',
        component: () => import('@/views/flywheel/FlywheelDashboard.vue'),
        meta: { title: 'GEO 飞轮闭环', workspaceSection: 'home' }
      },
      {
        path: 'monitoring',
        alias: '/monitoring',
        name: 'MonitoringDashboard',
        component: () => import('@/views/monitoring/MonitoringDashboard.vue'),
        meta: { title: 'AI 可见度诊断', workspaceSection: 'sources' }
      },
      {
        path: 'monitoring/runs',
        alias: '/monitoring/runs',
        name: 'MonitoringRuns',
        component: () => import('@/views/monitoring/MonitoringRuns.vue'),
        meta: { title: '检测任务', workspaceSection: 'analytics' }
      },
      {
        path: 'monitoring/runs/:id',
        alias: '/monitoring/runs/:id',
        name: 'MonitoringRunDetail',
        component: () => import('@/views/monitoring/MonitoringRunDetail.vue'),
        meta: { title: '检测报告', workspaceSection: 'analytics' }
      },
      {
        path: 'optimizer',
        alias: '/optimizer',
        name: 'Optimizer',
        component: () => import('@/views/optimizer/Optimizer.vue'),
        meta: { title: '自动优化策略', workspaceSection: 'sources' }
      },
      {
        path: 'crawler',
        alias: '/crawler',
        name: 'Crawler',
        component: () => import('@/views/crawler/Crawler.vue'),
        meta: { title: 'AI 收录抓取', workspaceSection: 'analytics' }
      },
      {
        path: 'eeat',
        alias: '/eeat',
        name: 'Eeat',
        component: () => import('@/views/eeat/Eeat.vue'),
        meta: { title: '证据与资质', workspaceSection: 'assets' }
      },
      {
        path: 'identity',
        alias: '/identity',
        name: 'EnterpriseCertification',
        component: () => import('@/views/identity/EnterpriseCertification.vue'),
        meta: { title: '企业实名认证', workspaceSection: 'identity' }
      },
      {
        path: 'brand',
        alias: '/brand',
        name: 'Brand',
        component: () => import('@/views/brand/Brand.vue'),
        meta: { title: '企业知识库', workspaceSection: 'assets' }
      },
      {
        path: 'keywords',
        alias: '/keywords',
        name: 'Keywords',
        component: () => import('@/views/keywords/Keywords.vue'),
        meta: { title: '关键词与问题', workspaceSection: 'assets' }
      },
      {
        path: 'articles',
        alias: '/articles',
        name: 'Articles',
        component: () => import('@/views/articles/Articles.vue'),
        meta: { title: '内容生成', workspaceSection: 'distribution' }
      },
      {
        path: 'media',
        alias: '/media',
        name: 'Media',
        component: () => import('@/views/media/Media.vue'),
        meta: { title: '媒体资源', workspaceSection: 'distribution' }
      },
      {
        path: 'publish',
        alias: '/publish',
        name: 'Publish',
        component: () => import('@/views/publish/Publish.vue'),
        meta: { title: '发布任务', workspaceSection: 'distribution' }
      },
      {
        path: 'automations',
        alias: '/automations',
        name: 'Automations',
        component: () => import('@/views/automations/Automations.vue'),
        meta: { title: '自动发布', workspaceSection: 'distribution' }
      },
      {
        path: 'records',
        alias: '/records',
        name: 'Records',
        component: () => import('@/views/records/Records.vue'),
        meta: { title: '发布记录', workspaceSection: 'distribution' }
      },
      {
        path: 'wallet',
        alias: '/wallet',
        name: 'Wallet',
        component: () => import('@/views/wallet/Wallet.vue'),
        meta: { title: '套餐与额度', roles: ['TENANT_ADMIN'], workspaceSection: 'settings' }
      },
      {
        path: 'site',
        alias: '/site',
        name: 'Site',
        component: () => import('@/views/site/Site.vue'),
        meta: { title: '品牌知识站', workspaceSection: 'distribution' }
      },
      {
        path: 'competitor',
        alias: '/competitor',
        name: 'Competitor',
        component: () => import('@/views/competitor/Competitor.vue'),
        meta: { title: '竞品与内容缺口', workspaceSection: 'sources' }
      },
      {
        path: 'alert',
        alias: '/alert',
        name: 'Alert',
        component: () => import('@/views/alert/Alert.vue'),
        meta: { title: 'AI 实时预警', workspaceSection: 'analytics' }
      },
      {
        path: 'content-health',
        alias: '/content-health',
        name: 'ContentHealth',
        component: () => import('@/views/content-health/ContentHealth.vue'),
        meta: { title: '内容健康评分', workspaceSection: 'analytics' }
      },
      {
        path: 'schema',
        alias: '/schema',
        name: 'Schema',
        component: () => import('@/views/schema/Schema.vue'),
        meta: { title: 'Schema 工具', workspaceSection: 'distribution' }
      },
      {
        path: 'cross-border',
        alias: '/cross-border',
        name: 'CrossBorder',
        component: () => import('@/views/cross-border/CrossBorder.vue'),
        meta: { title: '跨境 GEO', workspaceSection: 'sources' }
      },
      {
        path: 'shopping',
        alias: '/shopping',
        name: 'Shopping',
        component: () => import('@/views/shopping/ShoppingTracking.vue'),
        meta: { title: 'AI 购物搜索追踪', workspaceSection: 'analytics' }
      },
      {
        path: 'members',
        alias: '/members',
        name: 'Members',
        component: () => import('@/views/members/Members.vue'),
        meta: { title: '成员权限', roles: ['TENANT_ADMIN'], workspaceSection: 'settings' }
      },
      {
        path: 'settings',
        alias: '/settings',
        name: 'Settings',
        component: () => import('@/views/settings/Settings.vue'),
        meta: { title: '系统设置', roles: ['TENANT_ADMIN'], workspaceSection: 'settings' }
      }
    ]
  },
  {
    path: '/platform',
    component: () => import('@/layouts/PlatformLayout.vue'),
    meta: {
      requiresAuth: true,
      roles: ['PLATFORM_ADMIN']
    },
    children: [
      {
        path: '',
        redirect: '/platform/certifications'
      },
      {
        path: 'dashboard',
        redirect: '/platform/certifications'
      },
      {
        path: 'certifications',
        name: 'PlatformCertifications',
        component: () => import('@/views/platform/PlatformCertifications.vue'),
        meta: {
          title: '资料审核',
          platformSection: 'certifications'
        }
      },
      {
        path: 'users',
        name: 'PlatformUsers',
        component: () => import('@/views/platform/PlatformUsers.vue'),
        meta: {
          title: '普通用户管理',
          platformSection: 'users'
        }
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

function getRoleHome(role: UserRole) {
  return role === 'PLATFORM_ADMIN'
    ? '/platform/certifications'
    : '/workspace/dashboard'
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
    to.path.startsWith('/platform') ||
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

  const currentRole = normalizeRole((user as any)?.role)

  if (hasLoginState && currentRole === 'UNKNOWN') {
    clearAuthStorage()
    next('/login')
    return
  }

  if (to.path === '/login' && hasLoginState) {
    next(getRoleHome(currentRole))
    return
  }

  const requiredRoles = getRequiredRoles(to)
  if (hasLoginState && requiredRoles.length > 0) {
    if (!requiredRoles.includes(currentRole)) {
      next(getRoleHome(currentRole))
      return
    }
  }

  next()
})

export default router
