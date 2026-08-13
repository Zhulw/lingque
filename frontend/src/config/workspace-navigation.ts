import type { LocationQuery } from 'vue-router'

export type WorkspaceRole =
  | 'PLATFORM_ADMIN'
  | 'TENANT_ADMIN'
  | 'TENANT_MEMBER'
  | 'UNKNOWN'

export type WorkspaceSectionId =
  | 'recommendation'
  | 'opportunities'
  | 'actions'
  | 'results'
  | 'home'
  | 'acquisition'
  | 'assets'
  | 'visibility'
  | 'content'
  | 'monitoring'

export type WorkspaceIconKey =
  | 'home'
  | 'identity'
  | 'assets'
  | 'sources'
  | 'distribution'
  | 'analytics'
  | 'profile'
  | 'knowledge'
  | 'positioning'
  | 'conversion'
  | 'imageAssets'
  | 'videoScript'
  | 'videoAssets'
  | 'evidence'
  | 'media'
  | 'visibility'
  | 'keywords'
  | 'competitor'
  | 'optimizer'
  | 'globe'
  | 'article'
  | 'publish'
  | 'automation'
  | 'site'
  | 'schema'
  | 'records'
  | 'crawler'
  | 'alert'
  | 'health'
  | 'shopping'
  | 'members'
  | 'wallet'
  | 'settings'

export interface WorkspaceNavigationChild {
  label: string
  path: string
  icon: WorkspaceIconKey
  badgeKey?: 'pendingPublish'
  roles?: WorkspaceRole[]
}

export interface WorkspaceNavigationSection {
  id: WorkspaceSectionId
  label: string
  description: string
  path: string
  icon: WorkspaceIconKey
  children: WorkspaceNavigationChild[]
  exactPaths?: string[]
  pathPrefixes?: string[]
}

export const legacyWorkspaceNavigation: WorkspaceNavigationSection[] = [
  {
    id: 'home',
    label: '工作台',
    description: '任务、指标与异常总览',
    path: '/workspace/dashboard',
    icon: 'home',
    children: [
      {
        label: '概览仪表盘',
        path: '/workspace/dashboard',
        icon: 'home'
      },
      {
        label: '客户成果中心',
        path: '/workspace/customer-success',
        icon: 'conversion'
      },
      {
        label: '自动增长飞轮',
        path: '/workspace/flywheel',
        icon: 'optimizer'
      },
      {
        label: '团队协作',
        path: '/workspace/collaboration',
        icon: 'members'
      },
      {
        label: '新手学院',
        path: '/workspace/tutorial',
        icon: 'knowledge'
      }
    ],
    exactPaths: [
      '/workspace/dashboard',
      '/dashboard',
      '/workspace/quick-start',
      '/quick-start',
      '/workspace/customer-success',
      '/customer-success',
      '/workspace/growth-center',
      '/growth-center',
      '/workspace/flywheel',
      '/flywheel',
      '/workspace/collaboration',
      '/collaboration',
      '/workspace/tutorial',
      '/tutorial'
    ]
  },
  {
    id: 'acquisition',
    label: '智能获客',
    description: '发现、触达与客户接待',
    path: '/workspace/acquisition',
    icon: 'conversion',
    children: [
      { label: 'AI 员工与私域', path: '/workspace/private-domain', icon: 'members' },
      { label: '关键词获客', path: '/workspace/acquisition?type=keyword', icon: 'keywords' },
      { label: '同城获客', path: '/workspace/acquisition?type=local', icon: 'positioning' },
      { label: '行业获客', path: '/workspace/acquisition?type=industry', icon: 'conversion' },
      { label: '白名单监控', path: '/workspace/acquisition?type=watchlist', icon: 'visibility' },
      { label: '互动执行', path: '/workspace/acquisition?type=interaction', icon: 'members' }
    ],
    exactPaths: ['/workspace/acquisition', '/acquisition', '/workspace/private-domain', '/private-domain']
  },
  {
    id: 'assets',
    label: '企业资产',
    description: '沉淀企业知识与业务输入',
    path: '/workspace/brand?section=knowledge',
    icon: 'assets',
    children: [
      {
        label: '企业知识库',
        path: '/workspace/brand?section=knowledge',
        icon: 'knowledge'
      },
      {
        label: '关键词与问题库',
        path: '/workspace/keywords',
        icon: 'keywords'
      },
      {
        label: '可信证据库',
        path: '/workspace/eeat',
        icon: 'evidence'
      }
    ],
    exactPaths: [
      '/workspace/brand',
      '/brand',
      '/workspace/keywords',
      '/keywords',
      '/workspace/eeat',
      '/eeat'
    ]
  },
  {
    id: 'visibility',
    label: 'AI 可见度',
    description: '诊断、竞品与优化建议',
    path: '/workspace/monitoring',
    icon: 'sources',
    children: [
      {
        label: '诊断总览',
        path: '/workspace/monitoring',
        icon: 'visibility'
      },
      {
        label: '检测任务',
        path: '/workspace/monitoring/runs',
        icon: 'analytics'
      },
      {
        label: '竞品分析',
        path: '/workspace/competitor',
        icon: 'competitor'
      },
      {
        label: '优化建议',
        path: '/workspace/optimizer',
        icon: 'optimizer'
      }
    ],
    exactPaths: [
      '/workspace/monitoring',
      '/monitoring',
      '/workspace/competitor',
      '/competitor',
      '/workspace/optimizer',
      '/optimizer',
      '/workspace/cross-border',
      '/cross-border'
    ],
    pathPrefixes: ['/workspace/monitoring/runs', '/monitoring/runs']
  },
  {
    id: 'content',
    label: '内容运营',
    description: '创作、发布与渠道管理',
    path: '/workspace/articles',
    icon: 'distribution',
    children: [
      {
        label: '内容创作',
        path: '/workspace/articles',
        icon: 'article'
      },
      {
        label: '发布中心',
        path: '/workspace/publish',
        icon: 'publish'
      },
      {
        label: '渠道管理',
        path: '/workspace/media',
        icon: 'media'
      },
      {
        label: '自动发布',
        path: '/workspace/automations',
        icon: 'automation'
      }
    ],
    exactPaths: [
      '/workspace/articles',
      '/articles',
      '/workspace/publish',
      '/publish',
      '/workspace/automations',
      '/automations',
      '/workspace/site',
      '/site',
      '/workspace/schema',
      '/schema',
      '/workspace/media',
      '/media'
    ]
  },
  {
    id: 'monitoring',
    label: '效果监测',
    description: '收录、回测与异常预警',
    path: '/workspace/crawler',
    icon: 'analytics',
    children: [
      {
        label: 'AI 收录检测',
        path: '/workspace/crawler',
        icon: 'crawler'
      },
      {
        label: '内容回测',
        path: '/workspace/records',
        icon: 'records',
        badgeKey: 'pendingPublish'
      },
      {
        label: '实时预警',
        path: '/workspace/alert',
        icon: 'alert'
      },
      {
        label: '内容健康',
        path: '/workspace/content-health',
        icon: 'health'
      },
      {
        label: 'AI 流量归因',
        path: '/workspace/referral-analytics',
        icon: 'conversion'
      }
    ],
    exactPaths: [
      '/workspace/crawler',
      '/crawler',
      '/workspace/records',
      '/records',
      '/workspace/alert',
      '/alert',
      '/workspace/content-health',
      '/content-health',
      '/workspace/shopping',
      '/shopping',
      '/workspace/bot-traffic',
      '/bot-traffic',
      '/workspace/referral-analytics',
      '/referral-analytics'
    ],
    pathPrefixes: ['/workspace/recheck']
  }
]

export const workspaceNavigation: WorkspaceNavigationSection[] = [
  {
    id: 'recommendation',
    label: 'AI 推荐力',
    description: '看见品牌在 AI 答案中的真实位置',
    path: '/workspace/recommendation',
    icon: 'visibility',
    children: [
      { label: '推荐力总览', path: '/workspace/recommendation', icon: 'visibility' },
      { label: '品牌真相协议', path: '/workspace/brand-truth', icon: 'evidence' },
      { label: '多模型诊断', path: '/workspace/monitoring', icon: 'analytics' },
      { label: '企业事实库', path: '/workspace/brand?section=knowledge', icon: 'knowledge' },
      { label: '可信证据库', path: '/workspace/eeat', icon: 'evidence' },
      { label: '新手学院', path: '/workspace/tutorial', icon: 'knowledge' }
    ],
    exactPaths: [
      '/workspace/dashboard', '/dashboard', '/workspace/recommendation', '/recommendation',
      '/workspace/brand-truth', '/brand-truth',
      '/workspace/monitoring', '/monitoring', '/workspace/brand', '/brand',
      '/workspace/eeat', '/eeat', '/workspace/quick-start', '/quick-start',
      '/workspace/tutorial', '/tutorial'
    ],
    pathPrefixes: ['/workspace/monitoring/runs', '/monitoring/runs']
  },
  {
    id: 'opportunities',
    label: '答案机会',
    description: '找到客户正在问、竞品正在赢的问题',
    path: '/workspace/opportunities',
    icon: 'keywords',
    children: [
      { label: '答案机会雷达', path: '/workspace/opportunities', icon: 'keywords' },
      { label: '问题与 Prompt 库', path: '/workspace/keywords', icon: 'positioning' },
      { label: '竞品推荐差距', path: '/workspace/competitor', icon: 'competitor' },
      { label: '优化建议', path: '/workspace/optimizer', icon: 'optimizer' },
      { label: '跨境 AI 机会', path: '/workspace/cross-border', icon: 'globe' }
    ],
    exactPaths: [
      '/workspace/opportunities', '/opportunities', '/workspace/keywords', '/keywords',
      '/workspace/competitor', '/competitor', '/workspace/optimizer', '/optimizer',
      '/workspace/cross-border', '/cross-border'
    ]
  },
  {
    id: 'actions',
    label: '增长任务',
    description: '把诊断转成可执行、可验收的工作',
    path: '/workspace/action-center',
    icon: 'optimizer',
    children: [
      { label: '任务指挥中心', path: '/workspace/action-center', icon: 'optimizer' },
      { label: '自动增长飞轮', path: '/workspace/flywheel', icon: 'automation' },
      { label: '内容创作', path: '/workspace/articles', icon: 'article' },
      { label: '发布与 Agent 交付', path: '/workspace/publish', icon: 'publish' },
      { label: '渠道与自动化', path: '/workspace/automations', icon: 'distribution' },
      { label: '线索承接', path: '/workspace/acquisition', icon: 'conversion' },
      { label: 'AI 员工与私域', path: '/workspace/private-domain', icon: 'members' },
      { label: '团队协作', path: '/workspace/collaboration', icon: 'members' }
    ],
    exactPaths: [
      '/workspace/action-center', '/action-center', '/workspace/growth-center', '/growth-center',
      '/workspace/flywheel', '/flywheel', '/workspace/articles', '/articles',
      '/workspace/publish', '/publish', '/workspace/media', '/media',
      '/workspace/automations', '/automations', '/workspace/site', '/site',
      '/workspace/schema', '/schema', '/workspace/acquisition', '/acquisition',
      '/workspace/private-domain', '/private-domain', '/workspace/collaboration', '/collaboration'
    ]
  },
  {
    id: 'results',
    label: '结果中心',
    description: '证明引用、访问、线索与成交价值',
    path: '/workspace/results',
    icon: 'analytics',
    children: [
      { label: '增长结果总览', path: '/workspace/results', icon: 'analytics' },
      { label: 'AI 流量归因', path: '/workspace/referral-analytics', icon: 'conversion' },
      { label: '内容回测', path: '/workspace/records', icon: 'records', badgeKey: 'pendingPublish' },
      { label: 'AI 收录检测', path: '/workspace/crawler', icon: 'crawler' },
      { label: '实时预警', path: '/workspace/alert', icon: 'alert' },
      { label: '客户成功服务', path: '/workspace/results#support', icon: 'members' }
    ],
    exactPaths: [
      '/workspace/results', '/results', '/workspace/customer-success', '/customer-success',
      '/workspace/referral-analytics', '/referral-analytics', '/workspace/records', '/records',
      '/workspace/crawler', '/crawler', '/workspace/alert', '/alert',
      '/workspace/content-health', '/content-health', '/workspace/bot-traffic', '/bot-traffic',
      '/workspace/shopping', '/shopping'
    ],
    pathPrefixes: ['/workspace/recheck', '/workspace/crawler/report']
  }
]

export const workspaceSettingsNavigation: WorkspaceNavigationChild[] = [
  {
    label: '企业认证',
    path: '/workspace/identity',
    icon: 'identity'
  },
  {
    label: '成员权限',
    path: '/workspace/members',
    icon: 'members',
    roles: ['TENANT_ADMIN']
  },
  {
    label: '套餐与额度',
    path: '/workspace/wallet',
    icon: 'wallet',
    roles: ['TENANT_ADMIN']
  },
  {
    label: '个人设置',
    path: '/workspace/settings',
    icon: 'settings',
    roles: ['TENANT_ADMIN', 'TENANT_MEMBER']
  },
  {
    label: '审计日志',
    path: '/workspace/audit-logs',
    icon: 'records',
    roles: ['TENANT_ADMIN']
  },
  {
    label: '企业登录 SSO',
    path: '/workspace/sso',
    icon: 'identity',
    roles: ['TENANT_ADMIN']
  },
  {
    label: '集成中心',
    path: '/workspace/integrations',
    icon: 'automation',
    roles: ['TENANT_ADMIN']
  },
  {
    label: '系统健康',
    path: '/workspace/health-center',
    icon: 'health',
    roles: ['TENANT_ADMIN', 'TENANT_MEMBER']
  }
]

export const workspaceIconPaths: Record<WorkspaceIconKey, string[]> = {
  home: ['M3 11.5 12 4l9 7.5', 'M5.5 10.5V20h13v-9.5', 'M9.5 20v-6h5v6'],
  identity: [
    'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8Z',
    'M4.5 21a7.5 7.5 0 0 1 15 0'
  ],
  assets: [
    'M6 3h9l4 4v14H6V3Z',
    'M15 3v5h4',
    'M9 13h7',
    'M9 17h5'
  ],
  sources: [
    'M12 3v5',
    'M12 16v5',
    'M3 12h5',
    'M16 12h5',
    'M6.2 6.2l3.5 3.5',
    'm14.3 14.3 3.5 3.5',
    'm17.8 6.2-3.5 3.5',
    'm9.7 14.3-3.5 3.5'
  ],
  distribution: ['M3 11.5 21 4l-7.5 16-2.4-6.6L3 11.5Z', 'M11.1 13.4 21 4'],
  analytics: [
    'M4 20V10',
    'M10 20V4',
    'M16 20v-7',
    'M22 20H2'
  ],
  profile: ['M4 5h16v14H4V5Z', 'M8 9h4', 'M8 13h8', 'M8 16h6'],
  knowledge: ['M5 4h11a3 3 0 0 1 3 3v13H8a3 3 0 0 1-3-3V4Z', 'M8 4v16'],
  positioning: ['M12 3v18', 'M5 7h14', 'M7 12h10', 'M9 17h6'],
  conversion: ['M4 5h16v14H4V5Z', 'M8 9h8', 'm9 14 2 2 4-5'],
  imageAssets: ['M4 5h16v14H4V5Z', 'm7 15 3-3 2 2 3-4 3 5', 'M8 9h.01'],
  videoScript: ['M6 3h9l4 4v14H6V3Z', 'M15 3v5h4', 'M9 12h6', 'M9 16h4'],
  videoAssets: ['M4 6h12v12H4V6Z', 'm16 5 4-2v12l-4-2', 'm9 10 3 2-3 2v-4Z'],
  evidence: ['M12 3 4 7v5c0 5 3.4 8.2 8 9 4.6-.8 8-4 8-9V7l-8-4Z', 'm9 12 2 2 4-5'],
  media: ['M4 5h16v14H4V5Z', 'm7 15 3-3 2 2 3-4 3 5', 'M8 9h.01'],
  visibility: ['M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6S2 12 2 12Z', 'M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z'],
  keywords: ['M20 10 14 4H6a2 2 0 0 0-2 2v8l6 6 10-10Z', 'M8.5 8.5h.01'],
  competitor: ['M8 18 4 20l2-4', 'm16 18 4 2-2-4', 'M6 4l12 12', 'M18 4 6 16'],
  optimizer: ['M12 3v3', 'M12 18v3', 'M3 12h3', 'M18 12h3', 'M7 7l2 2', 'm15 15 2 2', 'm17 7-2 2', 'm9 15-2 2', 'M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6Z'],
  globe: ['M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20Z', 'M2 12h20', 'M12 2c2.5 2.7 3.8 6 3.8 10S14.5 19.3 12 22c-2.5-2.7-3.8-6-3.8-10S9.5 4.7 12 2Z'],
  article: ['M6 3h9l4 4v14H6V3Z', 'M15 3v5h4', 'M9 13h7', 'M9 17h5'],
  publish: ['M3 11.5 21 4l-7.5 16-2.4-6.6L3 11.5Z', 'M11.1 13.4 21 4'],
  automation: ['M12 3v3', 'M12 18v3', 'M3 12h3', 'M18 12h3', 'M7 7l2 2', 'm10 10 2 2', 'm0-10-2 2', 'm-8 8-2 2', 'M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6Z'],
  site: ['M3 6h18v14H3V6Z', 'M3 10h18', 'M7 3v3', 'M17 3v3'],
  schema: ['m8 6-6 6 6 6', 'm8-12 6 6-6 6'],
  records: ['M5 5h14', 'M5 12h14', 'M5 19h14', 'M3 5h.01', 'M3 12h.01', 'M3 19h.01'],
  crawler: ['M4 4h16v16H4V4Z', 'M8 8h8', 'M8 12h5', 'M8 16h7'],
  alert: ['M10.3 21a2 2 0 0 0 3.4 0', 'M4 17h16c-1.4-1.5-2-3.2-2-8a6 6 0 0 0-12 0c0 4.8-.7 6.5-2 8Z'],
  health: ['M3 12h4l2-5 4 10 2-5h6'],
  shopping: ['M4 7h16l-2 13H6L4 7Z', 'M8 7a4 4 0 0 1 8 0'],
  members: ['M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8Z', 'M2 21a7 7 0 0 1 14 0', 'M17 11a3 3 0 1 0 0-6', 'M18 15a5 5 0 0 1 4 5'],
  wallet: ['M4 7h16v12H4V7Z', 'M4 10h16', 'M15 15h3'],
  settings: ['M12 15.5a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7Z', 'M19.4 15a1.7 1.7 0 0 0 .3 1.9l.1.1-2.2 3.8-.1-.1a1.7 1.7 0 0 0-1.8-.7 1.7 1.7 0 0 0-1.2 1.4v.1h-5v-.1A1.7 1.7 0 0 0 8.3 20a1.7 1.7 0 0 0-1.8.7l-.1.1L4.2 17l.1-.1A1.7 1.7 0 0 0 4.6 15a1.7 1.7 0 0 0-1.5-.7H3v-4.6h.1A1.7 1.7 0 0 0 4.6 9a1.7 1.7 0 0 0-.3-1.9L4.2 7l2.2-3.8.1.1A1.7 1.7 0 0 0 8.3 4a1.7 1.7 0 0 0 1.2-1.4v-.1h5v.1A1.7 1.7 0 0 0 15.7 4a1.7 1.7 0 0 0 1.8-.7l.1-.1L19.8 7l-.1.1A1.7 1.7 0 0 0 19.4 9a1.7 1.7 0 0 0 1.5.7h.1v4.6h-.1a1.7 1.7 0 0 0-1.5.7Z']
}

export function normalizeWorkspaceRole(role?: string): WorkspaceRole {
  const value = String(role || '').trim().toUpperCase().replace(/-/g, '_')

  if (value === 'PLATFORM_ADMIN') return 'PLATFORM_ADMIN'
  if (value === 'TENANT_ADMIN' || value === 'CLIENT' || value === 'ADMIN') return 'TENANT_ADMIN'
  if (value === 'TENANT_MEMBER' || value === 'MEMBER') return 'TENANT_MEMBER'

  return 'UNKNOWN'
}

export function canAccessNavigationItem(
  roles: WorkspaceRole[] | undefined,
  currentRole: WorkspaceRole
) {
  return !roles?.length || roles.includes(currentRole)
}

function isAssetBrandView(path: string, _query: LocationQuery) {
  if (path !== '/workspace/brand' && path !== '/brand') return false
  return true
}

export function getActiveWorkspaceSection(
  path: string,
  query: LocationQuery = {}
): WorkspaceNavigationSection {
  if (isAssetBrandView(path, query)) {
    return workspaceNavigation.find((item) => item.id === 'recommendation')!
  }

  for (const section of workspaceNavigation) {
    if (section.exactPaths?.includes(path)) return section
    if (section.pathPrefixes?.some((prefix) => path === prefix || path.startsWith(`${prefix}/`))) {
      return section
    }
  }

  return workspaceNavigation[0]
}

export function getWorkspaceSectionById(id?: string) {
  return workspaceNavigation.find((item) => item.id === id)
}

export function isWorkspaceTargetActive(
  target: string,
  currentPath: string,
  currentQuery: LocationQuery = {}
) {
  const [targetPath, targetSearch = ''] = target.split('?')

  if (currentPath !== targetPath) {
    return currentPath.startsWith(`${targetPath}/`)
  }

  if (!targetSearch) return true

  const targetParams = new URLSearchParams(targetSearch)
  for (const [key, value] of targetParams.entries()) {
    if (String(currentQuery[key] || '') !== value) return false
  }

  return true
}
