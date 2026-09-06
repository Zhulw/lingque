import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { clearAuthStorage, getToken, getUserInfo } from '@/api/request'
import Landing from '@/views/landing/Landing.vue'
import Login from '@/views/login/Login.vue'
import MainLayout from '@/layouts/MainLayout.vue'
import Dashboard from '@/views/dashboard/Dashboard.vue'
import { getRedirectPath } from '@/views/login/utils'

const routes: RouteRecordRaw[] = [
  {
    path: '/',
    name: 'Landing',
    component: Landing,
    meta: { requiresAuth: false, title: 'AI 答案增长系统' }
  },
  {
    path: '/login',
    name: 'Login',
    component: Login,
    meta: { requiresAuth: false, title: '账号登录' }
  },
  {
    path: '/sso/callback',
    name: 'SsoCallback',
    component: () => import('@/views/sso/SsoCallback.vue'),
    meta: { requiresAuth: false, title: 'SSO 登录' }
  },
  {
    path: '/article/:id',
    name: 'PublicArticle',
    component: () => import('@/views/public-article/PublicArticle.vue'),
    meta: { requiresAuth: false, title: '文章详情' }
  },
  {
    path: '/mobile/auth/douyin',
    name: 'MobileDouyinAuth',
    component: () => import('@/views/publish/MobileDouyinAuth.vue'),
    meta: { requiresAuth: false, title: '抖音创作者扫码授权' }
  },
  {
    path: '/workspace/recheck/:runId',
    name: 'RecheckReport',
    component: () => import('@/views/recheck-report/RecheckReport.vue'),
    meta: { requiresAuth: true, title: '内容回测报告', workspaceSection: 'attribution' }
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
        path: 'flywheel',
        alias: '/flywheel',
        name: 'FlywheelDashboard',
        component: () => import('@/views/flywheel/FlywheelDashboard.vue'),
        meta: { title: '7 步飞轮引擎', workspaceSection: 'flywheel' }
      },
      {
        path: 'dashboard',
        alias: '/dashboard',
        name: 'Dashboard',
        component: Dashboard,
        meta: { title: 'AI 可见度驾驶舱', workspaceSection: 'visibility' }
      },
      {
        path: 'monitoring',
        alias: '/monitoring',
        name: 'MonitoringDashboard',
        component: () => import('@/views/monitoring/MonitoringDashboard.vue'),
        meta: { title: '多引擎全景诊断', workspaceSection: 'visibility' }
      },
      {
        path: 'monitoring/runs',
        alias: '/monitoring/runs',
        name: 'MonitoringRuns',
        component: () => import('@/views/monitoring/MonitoringRuns.vue'),
        meta: { title: '诊断记录', workspaceSection: 'visibility' }
      },
      {
        path: 'monitoring/runs/:id',
        alias: '/monitoring/runs/:id',
        name: 'MonitoringRunDetail',
        component: () => import('@/views/monitoring/MonitoringRunDetail.vue'),
        meta: { title: '诊断详情', workspaceSection: 'visibility' }
      },
      {
        path: 'crawler',
        alias: '/crawler',
        name: 'Crawler',
        component: () => import('@/views/monitoring/Crawler.vue'),
        meta: { title: 'AI 收录与信源溯源', workspaceSection: 'visibility' }
      },
      {
        path: 'crawler/report/:taskId?',
        alias: ['/crawler/report/:taskId?', '/workspace/crawler/report', '/crawler/report'],
        name: 'CrawlerReportDetail',
        component: () => import('@/views/monitoring/components/crawler/CrawlerReportDetail.vue'),
        meta: { title: 'AI 收录详情报告', workspaceSection: 'visibility' }
      },
      {
        path: 'alert',
        alias: '/alert',
        name: 'Alert',
        component: () => import('@/views/alert/Alert.vue'),
        meta: { title: '实时预警', workspaceSection: 'visibility' }
      },
      {
        path: 'keywords',
        alias: '/keywords',
        name: 'Keywords',
        component: () => import('@/views/keywords/Keywords.vue'),
        meta: { title: '关键词', workspaceSection: 'insights' }
      },
      {
        path: 'keywords/groups/:id',
        alias: '/keywords/groups/:id',
        name: 'KeywordGroupDetail',
        component: () => import('@/views/keywords/KeywordGroupDetail.vue'),
        meta: { title: '关键词组配置', workspaceSection: 'insights' }
      },
      {
        path: 'conversion-targets',
        alias: '/conversion-targets',
        name: 'ConversionTargets',
        component: () => import('@/views/conversion-targets/ConversionTargets.vue'),
        meta: { title: '转化目标', workspaceSection: 'insights' }
      },
      {
        path: 'competitor',
        alias: '/competitor',
        name: 'Competitor',
        component: () => import('@/views/competitor/Competitor.vue'),
        meta: { title: '竞品差距与夺词', workspaceSection: 'insights' }
      },
      {
        path: 'optimizer',
        alias: '/optimizer',
        name: 'Optimizer',
        component: () => import('@/views/optimizer/Optimizer.vue'),
        meta: { title: '智能优化建议', workspaceSection: 'studio' }
      },
      {
        path: 'articles',
        alias: '/articles',
        name: 'Articles',
        component: () => import('@/views/articles/Articles.vue'),
        meta: { title: 'GEO 结构化创作', workspaceSection: 'studio' }
      },
      {
        path: 'publish',
        alias: '/publish',
        name: 'Publish',
        component: () => import('@/views/publish/Publish.vue'),
        meta: { title: '全渠道发布中心', workspaceSection: 'studio' }
      },
      {
        path: 'publish/platforms',
        alias: '/publish/platforms',
        name: 'OmnichannelPlatforms',
        component: () => import('@/views/publish/OmnichannelPlatforms.vue'),
        meta: { title: '图文发布平台', workspaceSection: 'studio' }
      },
      {
        path: 'automations',
        alias: '/automations',
        name: 'Automations',
        component: () => import('@/views/automations/Automations.vue'),
        meta: { title: '自动发布流水线', workspaceSection: 'studio' }
      },
      {
        path: 'records',
        alias: ['/records', '/workspace/recheck', '/recheck'],
        name: 'Records',
        component: () => import('@/views/monitoring/Records.vue'),
        meta: { title: '文章发布与效果回测', workspaceSection: 'attribution' }
      },
      {
        path: 'outcome-report',
        alias: ['/outcome-report', '/workspace/referral-analytics', '/referral-analytics', '/workspace/customer-success', '/customer-success', '/results'],
        name: 'OutcomeReport',
        component: () => import('@/views/outcome-report/OutcomeReport.vue'),
        meta: { title: 'AI 引用成果归因', workspaceSection: 'attribution' }
      },
      {
        path: 'brand',
        alias: '/brand',
        name: 'Brand',
        component: () => import('@/views/brand/Brand.vue'),
        meta: { title: '企业知识库', workspaceSection: 'assets' }
      },
      {
        path: 'brand/knowledge/:id',
        alias: '/brand/knowledge/:id',
        name: 'BrandKnowledgeDetail',
        component: () => import('@/views/brand/BrandKnowledgeDetail.vue'),
        meta: { title: '知识详情', workspaceSection: 'assets' }
      },
      {
        path: 'assets',
        alias: '/assets',
        name: 'Assets',
        component: () => import('@/views/assets/Assets.vue'),
        meta: { title: '素材库', workspaceSection: 'assets' }
      },
      {
        path: 'media',
        alias: '/media',
        redirect: { name: 'Assets' }
      },
      {
        path: 'identity',
        alias: '/identity',
        name: 'EnterpriseCertification',
        component: () => import('@/views/identity/EnterpriseCertification.vue'),
        meta: { title: '企业认证', workspaceSection: 'settings' }
      },
      {
        path: 'wallet',
        alias: '/wallet',
        name: 'Wallet',
        component: () => import('@/views/wallet/Wallet.vue'),
        meta: { title: '套餐与额度', roles: ['TENANT_ADMIN'], workspaceSection: 'settings' }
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
        meta: { title: '个人设置', roles: ['TENANT_ADMIN', 'TENANT_MEMBER'], workspaceSection: 'settings' }
      },
      {
        path: 'health-center',
        alias: '/health-center',
        name: 'HealthCenter',
        component: () => import('@/views/health-center/HealthCenter.vue'),
        meta: { title: '系统健康', roles: ['TENANT_ADMIN', 'TENANT_MEMBER'], workspaceSection: 'settings' }
      },
      {
        path: 'audit-logs',
        alias: '/audit-logs',
        name: 'AuditLogs',
        component: () => import('@/views/audit-logs/AuditLogs.vue'),
        meta: { title: '审计日志', roles: ['TENANT_ADMIN'], workspaceSection: 'settings' }
      },
      {
        path: 'sso',
        alias: '/sso',
        name: 'SsoConfig',
        component: () => import('@/views/sso/SsoConfig.vue'),
        meta: { title: '企业登录 SSO', roles: ['TENANT_ADMIN'], workspaceSection: 'settings' }
      },
      {
        path: 'integrations',
        alias: '/integrations',
        name: 'Integrations',
        component: () => import('@/views/integrations/Integrations.vue'),
        meta: { title: '集成中心', roles: ['TENANT_ADMIN'], workspaceSection: 'settings' }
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
        redirect: '/platform/dashboard'
      },

      {
        path: 'dashboard',
        name: 'PlatformDashboard',
        component: () => import('@/views/platform/PlatformDashboard.vue'),
        meta: {
          title: '平台总览',
          platformSection: 'dashboard'
        }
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
      },
      {
        path: 'content',
        name: 'PlatformContent',
        component: () => import('@/views/platform/PlatformArticles.vue'),
        meta: {
          title: '用户内容管理',
          platformSection: 'content'
        }
      },
      {
        path: 'plans',
        name: 'PlatformPlans',
        component: () => import('@/views/platform/PlatformPlans.vue'),
        meta: {
          title: '套餐与配额管理',
          platformSection: 'plans'
        }
      },
      {
        path: 'ai-engines',
        name: 'PlatformAiEngines',
        component: () => import('@/views/platform/PlatformAiEngines.vue'),
        meta: {
          title: 'AI 引擎管理',
          platformSection: 'ai-engines'
        }
      },
      {
        path: 'omnichannel',
        name: 'PlatformOmnichannel',
        component: () => import('@/views/platform/PlatformOmnichannel.vue'),
        meta: {
          title: '多平台发布设置',
          platformSection: 'omnichannel'
        }
      },
      {
        path: 'customer-support',
        name: 'PlatformCustomerSupport',
        component: () => import('@/views/platform/PlatformCustomerSupport.vue'),
        meta: {
          title: '客户服务',
          platformSection: 'customer-support'
        }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: () => {
      return getToken() ? '/workspace/dashboard' : '/'
    }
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
    ? '/platform/dashboard'
    : '/workspace/dashboard'
}

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, _from) => {
  const token = getToken()
  const user = getUserInfo()
  const hasLoginState = !!token && !!user

  const requiresAuth =
    to.matched.some((record) => record.meta.requiresAuth === true) ||
    to.path.startsWith('/workspace') ||
    to.path.startsWith('/platform') ||
    to.path === '/dashboard'

  if (requiresAuth && !hasLoginState) {
    return {
      path: '/login',
      query: {
        redirect: to.fullPath
      }
    }
  }

  const currentRole = normalizeRole((user as any)?.role)

  if (hasLoginState && currentRole === 'UNKNOWN') {
    clearAuthStorage()
    return '/login'
  }

  if (to.path === '/login' && hasLoginState) {
    return getRedirectPath(to.query.redirect, currentRole)
  }

  const requiredRoles = getRequiredRoles(to)
  if (hasLoginState && requiredRoles.length > 0) {
    if (!requiredRoles.includes(currentRole)) {
      return getRoleHome(currentRole)
    }
  }

  return true
})

router.afterEach((to) => {
  const title = (to.meta?.title as string) || 'AI 答案增长系统'
  document.title = title ? `${title} · 灵雀 GEO` : '灵雀 GEO · AI 答案增长'
})

export default router
