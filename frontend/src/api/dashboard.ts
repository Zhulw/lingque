import request, { type ApiResponse } from './request'

export interface DashboardMetricData {
  visibilityRate: number
  brandMentionCount: number
  monthlyPublishedCount: number
  mediaSpend: number
  visibilityChange: string
  brandMentionChange: string
  monthlyPublishedChange: string
  mediaSpendBudgetRate: string
  competitorCount: number
  activeAlertCount: number
  contentHealthAvgScore: number
  crossBorderLocaleCount: number
}

export interface DashboardTrendData {
  dates: string[]
  mentionRates: number[]
  recommendRates: number[]
}

export interface DashboardPlatformItem {
  name: string
  icon: string
  score: number
  change: string
}

export interface DashboardPublicationItem {
  id: number
  title: string
  orderNo: string
  category: string
  platform: string
  time: string
  status: '发布成功' | '媒体审核中' | '需要修改' | '待发布'
  statusClass: 'success' | 'gold' | 'danger' | 'neutral'
  canOpen: boolean
}

export interface DashboardRiskItem {
  id: number
  title: string
  desc: string
  level: 'danger' | 'warning' | 'normal'
  route: string
}

export interface DashboardOverview {
  metrics: DashboardMetricData
  trends: DashboardTrendData
  platforms: DashboardPlatformItem[]
  latestPublications: DashboardPublicationItem[]
  riskItems: DashboardRiskItem[]
}

export interface CreateContentPlanRequest {
  name: string
  keyword: string
  description?: string
}

export interface DashboardStats {
  articleCount: number
  mediaCount: number
  keywordCount: number
  taskCount: number
  completedTaskCount: number
  mentionRate: number
  recommendRate: number
  growthRate: number
}

const mockOverview: DashboardOverview = {
  metrics: {
    visibilityRate: 72.8,
    brandMentionCount: 1284,
    monthlyPublishedCount: 486,
    mediaSpend: 8642,
    visibilityChange: '+12.4%',
    brandMentionChange: '+18.6%',
    monthlyPublishedChange: '+9.2%',
    mediaSpendBudgetRate: '预算 62%',
    competitorCount: 3,
    activeAlertCount: 1,
    contentHealthAvgScore: 72,
    crossBorderLocaleCount: 2
  },
  trends: {
    dates: ['05/19', '05/26', '06/02', '06/09', '06/16'],
    mentionRates: [42, 48, 47, 56, 64, 63, 71, 76, 78, 84, 83],
    recommendRates: [34, 39, 38, 44, 49, 48, 55, 58, 63, 67, 68]
  },
  platforms: [
    { name: '豆包', icon: '豆', score: 82, change: '+8.2%' },
    { name: 'DeepSeek', icon: 'D', score: 76, change: '+5.4%' },
    { name: 'Kimi', icon: 'K', score: 71, change: '+12.1%' },
    { name: '通义千问', icon: '通', score: 68, change: '+3.8%' },
    { name: '腾讯混元', icon: '腾', score: 61, change: '+7.0%' },
    { name: '文心一言', icon: '文', score: 58, change: '+2.6%' }
  ],
  latestPublications: [
    {
      id: 1,
      title: '2026 企业 GEO 优化实战指南：从品牌知识到 AI 推荐',
      orderNo: 'LQ-260617-091',
      category: '第三方媒体',
      platform: '前沿资讯站',
      time: '06-17 09:45',
      status: '发布成功',
      statusClass: 'success',
      canOpen: true
    },
    {
      id: 2,
      title: '生成式搜索时代，品牌如何建立可信信源体系',
      orderNo: 'LQ-260617-088',
      category: '付费官媒',
      platform: '浙江品牌在线',
      time: '06-17 09:00',
      status: '媒体审核中',
      statusClass: 'gold',
      canOpen: false
    },
    {
      id: 3,
      title: '杭州 GEO 服务商能力评估：六个关键维度',
      orderNo: 'LQ-260616-076',
      category: '商业媒体',
      platform: '未来商业评论',
      time: '06-16 16:20',
      status: '需要修改',
      statusClass: 'danger',
      canOpen: false
    },
    {
      id: 4,
      title: '灵雀 GEO 全域内容运营方法论',
      orderNo: 'LQ-260616-069',
      category: '自媒体平台',
      platform: '灵雀品牌公众号',
      time: '06-16 14:00',
      status: '发布成功',
      statusClass: 'success',
      canOpen: true
    }
  ],
  riskItems: [
    {
      id: 1,
      title: '2 篇文章待复核',
      desc: '存在缺少引用或敏感用语',
      level: 'danger',
      route: '/workspace/articles'
    },
    {
      id: 2,
      title: '余额低于预警值',
      desc: '当前可用 ¥12,680',
      level: 'warning',
      route: '/workspace/wallet'
    },
    {
      id: 3,
      title: '1 个账号即将到期',
      desc: '头条号授权剩余 8 天',
      level: 'normal',
      route: '/workspace/media'
    }
  ]
}

function cloneOverview(data: DashboardOverview): DashboardOverview {
  return JSON.parse(JSON.stringify(data))
}

export function getDefaultDashboardOverview(): DashboardOverview {
  return cloneOverview(mockOverview)
}

export async function getDashboardOverview(): Promise<DashboardOverview> {
  try {
    const res = await request.get<ApiResponse<Record<string, number>>>('/dashboard/stats')
    const s = res.data.data
    return {
      metrics: {
        visibilityRate: s.recommendRate ? Number(s.recommendRate) : 72.8,
        brandMentionCount: s.totalMentions ? Number(s.totalMentions) : 0,
        monthlyPublishedCount: s.articleCount ?? 0,
        mediaSpend: 0,
        visibilityChange: s.growthRate ? `${Number(s.growthRate) > 0 ? '+' : ''}${s.growthRate}%` : '',
        brandMentionChange: '',
        monthlyPublishedChange: '',
        mediaSpendBudgetRate: '',
        competitorCount: s.competitorCount ?? 0,
        activeAlertCount: s.activeAlertCount ?? 0,
        contentHealthAvgScore: s.contentHealthAvgScore ?? 0,
        crossBorderLocaleCount: s.crossBorderLocaleCount ?? 0
      },
      trends: { ...mockOverview.trends },
      platforms: [...mockOverview.platforms],
      latestPublications: [...mockOverview.latestPublications],
      riskItems: [...mockOverview.riskItems]
    }
  } catch {
    return cloneOverview(mockOverview)
  }
}

export async function createDashboardContentPlan(_payload: CreateContentPlanRequest): Promise<{ id: number }> {
  // 现在先模拟创建成功。
  // 后续接后端时改成 request.post('/content-plans', payload)。
  return { id: Date.now() }
}

// 兼容旧 Dashboard.vue 可能使用过的 getDashboardStats。
export async function getDashboardStats(): Promise<DashboardStats> {
  return {
    articleCount: mockOverview.latestPublications.length,
    mediaCount: 12,
    keywordCount: 48,
    taskCount: mockOverview.latestPublications.length,
    completedTaskCount: mockOverview.latestPublications.filter((item) => item.status === '发布成功').length,
    mentionRate: mockOverview.metrics.visibilityRate,
    recommendRate: mockOverview.trends.recommendRates[mockOverview.trends.recommendRates.length - 1],
    growthRate: 12.4
  }
}
