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
    path: '/workspace/recheck/:runId',
    name: 'RecheckReport',
    component: () => import('@/views/recheck-report/RecheckReport.vue'),
    meta: { requiresAuth: true, title: '文章回测报告', workspaceSection: 'monitoring' }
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
        meta: { title: '灵雀 AI 答案增长工作台', workspaceSection: 'recommendation' }
      },
      {
        path: 'recommendation',
        alias: '/recommendation',
        name: 'RecommendationPowerCenter',
        component: () => import('@/views/brand-growth/RecommendationPowerCenter.vue'),
        meta: { title: '灵雀推荐力', workspaceSection: 'recommendation' }
      },
      {
        path: 'brand-truth',
        alias: '/brand-truth',
        name: 'BrandTruthCenter',
        component: () => import('@/views/brand-truth/BrandTruthCenter.vue'),
        meta: { title: '品牌真相协议', workspaceSection: 'recommendation' }
      },
      {
        path: 'opportunities',
        alias: '/opportunities',
        name: 'AnswerOpportunityCenter',
        component: () => import('@/views/brand-growth/AnswerOpportunityCenter.vue'),
        meta: { title: '答案机会雷达', workspaceSection: 'opportunities' }
      },
      {
        path: 'quick-start',
        alias: '/quick-start',
        name: 'QuickStart',
        component: () => import('@/views/quick-start/QuickStart.vue'),
        meta: { title: '3分钟智能入驻', workspaceSection: 'home' }
      },
      {
        path: 'results',
        alias: ['/results', '/workspace/customer-success', '/customer-success'],
        name: 'CustomerSuccess',
        component: () => import('@/views/customer-success/CustomerSuccess.vue'),
        meta: { title: '结果中心', workspaceSection: 'results' }
      },
      {
        path: 'acquisition',
        alias: '/acquisition',
        name: 'AcquisitionCenter',
        component: () => import('@/views/acquisition/AcquisitionCenter.vue'),
        meta: { title: '智能获客中心', workspaceSection: 'acquisition' }
      },
      {
        path: 'private-domain',
        alias: '/private-domain',
        name: 'PrivateDomainCenter',
        component: () => import('@/views/private-domain/PrivateDomainCenter.vue'),
        meta: { title: 'AI 员工与私域增长', workspaceSection: 'acquisition' }
      },
      {
        path: 'action-center',
        alias: ['/action-center', '/workspace/growth-center', '/growth-center'],
        name: 'GrowthCenter',
        component: () => import('@/views/growth/GrowthCenter.vue'),
        meta: { title: '增长任务中心', workspaceSection: 'actions' }
      },
      {
        path: 'flywheel',
        alias: '/flywheel',
        name: 'FlywheelDashboard',
        component: () => import('@/views/flywheel/FlywheelDashboard.vue'),
        meta: { title: 'GEO 飞轮闭环', workspaceSection: 'home' }
      },
      {
        path: 'collaboration',
        alias: '/collaboration',
        name: 'Collaboration',
        component: () => import('@/views/collaboration/Collaboration.vue'),
        meta: { title: '团队协作', workspaceSection: 'home' }
      },
      {
        path: 'tutorial',
        alias: '/tutorial',
        name: 'Tutorial',
        component: () => import('@/views/tutorial/Tutorial.vue'),
        meta: { title: '新手学院', workspaceSection: 'home' }
      },
      {
        path: 'monitoring',
        alias: '/monitoring',
        name: 'MonitoringDashboard',
        component: () => import('@/views/monitoring/MonitoringDashboard.vue'),
        meta: { title: '诊断总览', workspaceSection: 'visibility' }
      },
      {
        path: 'monitoring/runs',
        alias: '/monitoring/runs',
        name: 'MonitoringRuns',
        component: () => import('@/views/monitoring/MonitoringRuns.vue'),
        meta: { title: '检测任务', workspaceSection: 'visibility' }
      },
      {
        path: 'monitoring/runs/:id',
        alias: '/monitoring/runs/:id',
        name: 'MonitoringRunDetail',
        component: () => import('@/views/monitoring/MonitoringRunDetail.vue'),
        meta: { title: '检测报告', workspaceSection: 'visibility' }
      },
      {
        path: 'optimizer',
        alias: '/optimizer',
        name: 'Optimizer',
        component: () => import('@/views/optimizer/Optimizer.vue'),
        meta: { title: '优化建议', workspaceSection: 'visibility' }
      },
      {
        path: 'crawler',
        alias: '/crawler',
        name: 'Crawler',
        component: () => import('@/views/crawler/Crawler.vue'),
        meta: { title: 'AI 收录检测', workspaceSection: 'monitoring' }
      },
      {
        path: 'crawler/report/:taskId',
        name: 'CrawlerReport',
        component: () => import('@/views/crawler/components/CrawlerReportDetail.vue'),
        meta: { title: 'AI 收录检测报告', workspaceSection: 'monitoring' }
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
        meta: { title: '企业认证', workspaceSection: 'settings' }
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
        meta: { title: '关键词与问题库', workspaceSection: 'assets' }
      },
      {
        path: 'articles',
        alias: '/articles',
        name: 'Articles',
        component: () => import('@/views/articles/Articles.vue'),
        meta: { title: '内容创作', workspaceSection: 'content' }
      },
      {
        path: 'media',
        alias: '/media',
        name: 'Media',
        component: () => import('@/views/media/Media.vue'),
        meta: { title: '渠道管理', workspaceSection: 'content' }
      },
      {
        path: 'publish',
        alias: '/publish',
        name: 'Publish',
        component: () => import('@/views/publish/Publish.vue'),
        meta: { title: '发布中心', workspaceSection: 'content' }
      },
      {
        path: 'automations',
        alias: '/automations',
        name: 'Automations',
        component: () => import('@/views/automations/Automations.vue'),
        meta: { title: '自动发布', workspaceSection: 'content' }
      },
      {
        path: 'records',
        alias: '/records',
        name: 'Records',
        component: () => import('@/views/records/Records.vue'),
        meta: { title: '内容回测', workspaceSection: 'monitoring' }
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
        meta: { title: '品牌知识站', workspaceSection: 'content' }
      },
      {
        path: 'competitor',
        alias: '/competitor',
        name: 'Competitor',
        component: () => import('@/views/competitor/Competitor.vue'),
        meta: { title: '竞品分析', workspaceSection: 'visibility' }
      },
      {
        path: 'alert',
        alias: '/alert',
        name: 'Alert',
        component: () => import('@/views/alert/Alert.vue'),
        meta: { title: '实时预警', workspaceSection: 'monitoring' }
      },
      {
        path: 'content-health',
        alias: '/content-health',
        name: 'ContentHealth',
        component: () => import('@/views/content-health/ContentHealth.vue'),
        meta: { title: '内容健康', workspaceSection: 'monitoring' }
      },
      {
        path: 'schema',
        alias: '/schema',
        name: 'Schema',
        component: () => import('@/views/schema/Schema.vue'),
        meta: { title: 'Schema 工具', workspaceSection: 'content' }
      },
      {
        path: 'cross-border',
        alias: '/cross-border',
        name: 'CrossBorder',
        component: () => import('@/views/cross-border/CrossBorder.vue'),
        meta: { title: '跨境 GEO', workspaceSection: 'visibility' }
      },
      {
        path: 'shopping',
        alias: '/shopping',
        name: 'Shopping',
        component: () => import('@/views/shopping/ShoppingTracking.vue'),
        meta: { title: 'AI 购物搜索追踪', workspaceSection: 'monitoring' }
      },
      {
        path: 'bot-traffic',
        alias: '/bot-traffic',
        name: 'BotTraffic',
        component: () => import('@/views/bot-traffic/BotTraffic.vue'),
        meta: { title: 'Bot 流量识别', workspaceSection: 'monitoring' }
      },
      {
        path: 'referral-analytics',
        alias: '/referral-analytics',
        name: 'ReferralAnalytics',
        component: () => import('@/views/referral/ReferralAnalytics.vue'),
        meta: { title: 'AI 引用引流', workspaceSection: 'monitoring' }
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
        path: 'acquisition-platforms',
        name: 'PlatformAcquisitionSettings',
        component: () => import('@/views/platform/PlatformAcquisitionSettings.vue'),
        meta: {
          title: '获客平台设置',
          platformSection: 'acquisition-platforms'
        }
      },
      {
        path: 'customer-support',
        name: 'PlatformCustomerSupport',
        component: () => import('@/views/platform/PlatformCustomerSupport.vue'),
        meta: {
          title: '客户服务工作台',
          platformSection: 'customer-support'
        }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: () => {
      // 已登录用户访问无效路径时兜底到工作台，未登录回公开落地页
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
  document.title = title ? `${title} · 灵雀` : '灵雀 AI 答案增长'
})

export default router
