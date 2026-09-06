import type { LocationQuery } from 'vue-router'

export type WorkspaceRole =
  | 'PLATFORM_ADMIN'
  | 'TENANT_ADMIN'
  | 'TENANT_MEMBER'
  | 'UNKNOWN'

export type WorkspaceSectionId =
  | 'flywheel'
  | 'visibility'
  | 'insights'
  | 'studio'
  | 'attribution'
  | 'assets'
  | 'settings'

export type WorkspaceIconKey =
  | 'home'
  | 'visibility'
  | 'keywords'
  | 'competitor'
  | 'optimizer'
  | 'globe'
  | 'article'
  | 'publish'
  | 'automation'
  | 'crawler'
  | 'records'
  | 'alert'
  | 'evidence'
  | 'knowledge'
  | 'identity'
  | 'members'
  | 'wallet'
  | 'settings'
  | 'imageAssets'
  | 'positioning'
  | 'conversion'
  | 'videoScript'
  | 'videoAssets'

export interface WorkspaceNavigationChild {
  label: string
  path: string
  icon: WorkspaceIconKey
  description?: string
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

/**
 * 灵雀 GEO 工作台导航（4 大核心业务增长闭环 + 品牌资产 + 企业设置）
 *
 * 1. AI 引擎全景监测：驾驶舱、多模型横向诊断、收录与信源溯源、实时掉位预警
 * 2. Prompt 词库与竞品：客户真实提问词库、意图聚类、竞品差距与夺词分析
 * 3. GEO 内容工坊：智能优化建议、结构化 GEO 创作、全渠道一键分发、自动流水线
 * 4. 效果回测与归因：发布前后排名跃升时序曲线、AI 引用成果与转化 ROI
 * 5. 品牌知识与权威资产：品牌事实库、E-E-A-T 证据库、多媒体资产
 */
export const workspaceNavigation: WorkspaceNavigationSection[] = [
  {
    id: 'flywheel',
    label: '7 步飞轮引擎',
    description: '全链路自动化飞轮控制台与 Autopilot 自动巡检',
    path: '/workspace/flywheel',
    icon: 'automation',
    children: [],
    exactPaths: ['/workspace/flywheel', '/flywheel']
  },
  {
    id: 'visibility',
    label: 'AI 引擎全景监测',
    description: '多模型横向诊断、AI 可见度大盘与信源溯源',
    path: '/workspace/dashboard',
    icon: 'visibility',
    children: [
      {
        label: '可见度驾驶舱',
        path: '/workspace/dashboard',
        icon: 'home',
        description: 'GEO 综合得分(GVS)、7大主流 AI 引擎总览'
      },
      {
        label: '多引擎全景诊断',
        path: '/workspace/monitoring',
        icon: 'visibility',
        description: 'DeepSeek、Kimi、豆包、通义千问等横向诊断'
      },
      {
        label: 'AI 收录与信源溯源',
        path: '/workspace/crawler',
        icon: 'crawler',
        description: 'AI 答案抓取、信源引用与情感偏向'
      },
      {
        label: '实时预警与任务',
        path: '/workspace/alert',
        icon: 'alert',
        description: '掉位告警、负面提及与自动检测流水线'
      }
    ],
    exactPaths: [
      '/workspace/dashboard',
      '/workspace',
      '/',
      '/dashboard',
      '/workspace/monitoring',
      '/monitoring',
      '/workspace/crawler',
      '/crawler',
      '/workspace/alert',
      '/alert',
      '/workspace/monitoring/runs',
      '/monitoring/runs'
    ],
    pathPrefixes: ['/workspace/monitoring/runs/', '/monitoring/runs/']
  },
  {
    id: 'insights',
    label: '关键词与目标',
    description: '管理搜索关键词、用户问题与转化目标',
    path: '/workspace/keywords',
    icon: 'keywords',
    children: [
      {
        label: '关键词',
        path: '/workspace/keywords',
        icon: 'keywords',
        description: '配置五类组合词，维护内容生成与监测使用的正式词条'
      },
      {
        label: '转化目标',
        path: '/workspace/conversion-targets',
        icon: 'conversion',
        description: '配置品牌展示目标与内容行动入口'
      }
    ],
    exactPaths: [
      '/workspace/keywords',
      '/keywords',
      '/workspace/conversion-targets',
      '/conversion-targets'
    ],
    pathPrefixes: ['/workspace/keywords/groups/', '/keywords/groups/']
  },
  {
    id: 'studio',
    label: 'GEO 内容工坊',
    description: 'GEO 优化方案、结构化文章创作与全渠道发布',
    path: '/workspace/optimizer',
    icon: 'optimizer',
    children: [
      {
        label: '智能优化建议',
        path: '/workspace/optimizer',
        icon: 'optimizer',
        description: '基于诊断结果与竞品信源的 GEO 优化方案'
      },
      {
        label: 'GEO 结构化创作',
        path: '/workspace/articles',
        icon: 'article',
        description: '生成符合 RAG 向量切片与 AI 引擎偏好的高质量文章'
      },
      {
        label: '全渠道发布中心',
        path: '/workspace/publish',
        icon: 'publish',
        description: '一键发布至站内、主流自媒体与高权重媒体'
      },
      {
        label: '图文发布平台',
        path: '/workspace/publish/platforms',
        icon: 'publish',
        description: '绑定你的抖音、小红书、快手个人号并管理发布方式'
      },
      {
        label: '自动发布流水线',
        path: '/workspace/automations',
        icon: 'automation',
        description: '定期诊断、自动生成与自动发布的托管工作流'
      }
    ],
    exactPaths: [
      '/workspace/optimizer',
      '/optimizer',
      '/workspace/articles',
      '/articles',
      '/workspace/publish',
      '/publish',
      '/workspace/publish/platforms',
      '/publish/platforms',
      '/workspace/automations',
      '/automations'
    ]
  },
  {
    id: 'attribution',
    label: '效果回测与归因',
    description: '文章回测、AI 引用与真实转化归因',
    path: '/workspace/records',
    icon: 'conversion',
    children: [
      {
        label: '文章发布与效果回测',
        path: '/workspace/records',
        icon: 'records',
        description: '查看发布记录并发起真实多模型文章回测',
        badgeKey: 'pendingPublish'
      },
      {
        label: 'AI 引用成果归因',
        path: '/workspace/referral-analytics',
        icon: 'conversion',
        description: 'AI 答案引流、信源穿透与转化 ROI 证明报告'
      },
    ],
    exactPaths: [
      '/workspace/records',
      '/records',
      '/workspace/recheck',
      '/recheck',
      '/workspace/referral-analytics',
      '/referral-analytics',
      '/workspace/outcome-report',
      '/outcome-report',
      '/workspace/crawler/report'
    ],
    pathPrefixes: ['/workspace/recheck/']
  },
  {
    id: 'assets',
    label: '企业知识库',
    description: '企业事实、原始资料与权威证据',
    path: '/workspace/brand',
    icon: 'knowledge',
    children: [
      {
        label: '企业知识库',
        path: '/workspace/brand',
        icon: 'knowledge',
        description: '企业介绍、产品参数、标杆案例与标准 FAQ'
      },
      {
        label: 'E-E-A-T 证据库',
        path: '/workspace/eeat',
        icon: 'evidence',
        description: '企业资质认证、行业奖项、专利与权威媒体报道'
      },
      {
        label: '媒体与素材库',
        path: '/workspace/media',
        icon: 'imageAssets',
        description: '图文素材、图表、白皮书与多媒体资产管理'
      }
    ],
    exactPaths: [
      '/workspace/brand',
      '/brand',
      '/workspace/eeat',
      '/eeat',
      '/workspace/media',
      '/media'
    ]
  }
]

export const workspaceSettingsNavigation: WorkspaceNavigationChild[] = [
  {
    label: '企业认证',
    path: '/workspace/identity',
    icon: 'identity',
    description: '企业资质认证，提升 AI 引擎信任度'
  },
  {
    label: '成员权限',
    path: '/workspace/members',
    icon: 'members',
    roles: ['TENANT_ADMIN'],
    description: '成员、角色与权限'
  },
  {
    label: '套餐与额度',
    path: '/workspace/wallet',
    icon: 'wallet',
    roles: ['TENANT_ADMIN'],
    description: '当前套餐、剩余额度与充值'
  },
  {
    label: '个人设置',
    path: '/workspace/settings',
    icon: 'settings',
    roles: ['TENANT_ADMIN', 'TENANT_MEMBER'],
    description: 'AI 引擎、通知、密码与偏好'
  },
  {
    label: '审计日志',
    path: '/workspace/audit-logs',
    icon: 'records',
    roles: ['TENANT_ADMIN'],
    description: '关键操作的可审计记录'
  },
  {
    label: '企业登录 SSO',
    path: '/workspace/sso',
    icon: 'identity',
    roles: ['TENANT_ADMIN'],
    description: '对接企业 SSO 登录'
  },
  {
    label: '集成中心',
    path: '/workspace/integrations',
    icon: 'automation',
    roles: ['TENANT_ADMIN'],
    description: '对接第三方系统（CMS、CRM 等）'
  },
  {
    label: '系统健康',
    path: '/workspace/health-center',
    icon: 'records',
    roles: ['TENANT_ADMIN', 'TENANT_MEMBER'],
    description: 'API、AI 引擎与数据库状态'
  }
]

export const workspaceIconPaths: Record<WorkspaceIconKey, string[]> = {
  home: ['M3 11.5 12 4l9 7.5', 'M5.5 10.5V20h13v-9.5', 'M9.5 20v-6h5v6'],
  identity: [
    'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8Z',
    'M4.5 21a7.5 7.5 0 0 1 15 0'
  ],
  knowledge: ['M5 4h11a3 3 0 0 1 3 3v13H8a3 3 0 0 1-3-3V4Z', 'M8 4v16'],
  evidence: [
    'M12 3 4 7v5c0 5 3.4 8.2 8 9 4.6-.8 8-4 8-9V7l-8-4Z',
    'm9 12 2 2 4-5'
  ],
  optimizer: [
    'M12 3v3',
    'M12 18v3',
    'M3 12h3',
    'M18 12h3',
    'M7 7l2 2',
    'm15 15 2 2',
    'm17 7-2 2',
    'm9 15-2 2',
    'M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6Z'
  ],
  visibility: [
    'M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6S2 12 2 12Z',
    'M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z'
  ],
  keywords: [
    'M20 10 14 4H6a2 2 0 0 0-2 2v8l6 6 10-10Z',
    'M8.5 8.5h.01'
  ],
  competitor: ['M8 18 4 20l2-4', 'm16 18 4 2-2-4', 'M6 4l12 12', 'M18 4 6 16'],
  globe: [
    'M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20Z',
    'M2 12h20',
    'M12 2c2.5 2.7 3.8 6 3.8 10S14.5 19.3 12 22c-2.5-2.7-3.8-6-3.8-10S9.5 4.7 12 2Z'
  ],
  article: ['M6 3h9l4 4v14H6V3Z', 'M15 3v5h4', 'M9 13h7', 'M9 17h5'],
  publish: [
    'M3 11.5 21 4l-7.5 16-2.4-6.6L3 11.5Z',
    'M11.1 13.4 21 4'
  ],
  automation: [
    'M12 3v3',
    'M12 18v3',
    'M3 12h3',
    'M18 12h3',
    'M7 7l2 2',
    'm10 10 2 2',
    'm0-10-2 2',
    'm-8 8-2 2',
    'M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6Z'
  ],
  crawler: ['M4 4h16v16H4V4Z', 'M8 8h8', 'M8 12h5', 'M8 16h7'],
  alert: [
    'M10.3 21a2 2 0 0 0 3.4 0',
    'M4 17h16c-1.4-1.5-2-3.2-2-8a6 6 0 0 0-12 0c0 4.8-.7 6.5-2 8Z'
  ],
  records: ['M5 5h14', 'M5 12h14', 'M5 19h14', 'M3 5h.01', 'M3 12h.01', 'M3 19h.01'],
  members: [
    'M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8Z',
    'M2 21a7 7 0 0 1 14 0',
    'M17 11a3 3 0 1 0 0-6',
    'M18 15a5 5 0 0 1 4 5'
  ],
  wallet: ['M4 7h16v12H4V7Z', 'M4 10h16', 'M15 15h3'],
  settings: [
    'M12 15.5a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7Z',
    'M19.4 15a1.7 1.7 0 0 0 .3 1.9l.1.1-2.2 3.8-.1-.1a1.7 1.7 0 0 0-1.8-.7 1.7 1.7 0 0 0-1.2 1.4v.1h-5v-.1A1.7 1.7 0 0 0 8.3 20a1.7 1.7 0 0 0-1.8.7l-.1.1L4.2 17l.1-.1A1.7 1.7 0 0 0 4.6 15a1.7 1.7 0 0 0-1.5-.7H3v-4.6h.1A1.7 1.7 0 0 0 4.6 9a1.7 1.7 0 0 0-.3-1.9L4.2 7l2.2-3.8.1.1A1.7 1.7 0 0 0 8.3 4a1.7 1.7 0 0 0 1.2-1.4v-.1h5v.1A1.7 1.7 0 0 0 15.7 4a1.7 1.7 0 0 0 1.8-.7l.1-.1L19.8 7l-.1.1A1.7 1.7 0 0 0 19.4 9a1.7 1.7 0 0 0 1.5.7h.1v4.6h-.1a1.7 1.7 0 0 0-1.5.7Z'
  ],
  imageAssets: [
    'M4 5h16v14H4z',
    'M4 16l5-5 4 4 3-3 4 4'
  ],
  positioning: [
    'M12 2 4 7v5c0 5 3.4 8.2 8 9 4.6-.8 8-4 8-9V7l-8-5Z'
  ],
  conversion: [
    'M3 12h6l3-9 4 18 3-9h2'
  ],
  videoScript: [
    'M4 4h16v12H4z',
    'M4 16l8 4 8-4',
    'M10 9l5 3-5 3z'
  ],
  videoAssets: [
    'M3 5h2v14H3z',
    'M7 5h10v14H7z',
    'M17 5l4 2v10l-4 2z'
  ]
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

export function getActiveWorkspaceSection(
  path: string,
  _query: LocationQuery = {}
): WorkspaceNavigationSection {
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
