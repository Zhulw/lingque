import { computed, ref } from 'vue'
import { getDashboardOverview, getDefaultDashboardOverview, type DashboardOverview } from '@/api/dashboard'
import { getGrowthCommandCenter, type GrowthCommandCenter } from '@/api/growth'
import { getCurrentMonthDay } from '../utils'

function formatPercent(value: number | null | undefined) {
  if (value === null || value === undefined) return '--'
  return `${Number(value.toFixed(1))}%`
}

export function useDashboardPage() {
  const loading = ref(false)
  const loadError = ref(false)
  const overview = ref<DashboardOverview>(getDefaultDashboardOverview())
  const growth = ref<GrowthCommandCenter | null>(null)
  const currentDate = computed(getCurrentMonthDay)

  const metricCards = computed(() => {
    const metrics = overview.value.metrics
    const growthData = growth.value

    return [
      {
        label: 'AI 推荐率',
        value: formatPercent(metrics.recommendRate),
        meta: overview.value.hasMonitoringData ? '最近一次多模型检测' : '等待首次检测',
        metaTone: 'primary',
        icon: 'recommend',
        route: '/workspace/monitoring'
      },
      {
        label: '品牌提及率',
        value: formatPercent(metrics.mentionRate),
        meta: overview.value.hasMonitoringData ? 'AI 答案中出现品牌名的频率' : '等待首次检测',
        metaTone: 'success',
        icon: 'mention',
        route: '/workspace/monitoring'
      },
      {
        label: '关键词覆盖',
        value: `${growthData?.promptOpportunities?.length || 0} 个`,
        meta: growthData?.promptOpportunities?.length
          ? '客户在 AI 中实际搜索的问题'
          : '运行关键词监测后生成',
        metaTone: 'warning',
        icon: 'keywords',
        route: '/workspace/keywords'
      },
      {
        label: 'AI 带来转化',
        value: `${growthData?.attribution.conversions || 0} 次`,
        meta: growthData?.attribution.referralTrackingReady
          ? `${growthData?.attribution.aiSessions || 0} 个 AI 来源会话`
          : '接入归因后开始统计',
        metaTone: growthData?.attribution.referralTrackingReady ? 'success' : 'neutral',
        icon: 'conversion',
        route: '/workspace/referral-analytics'
      }
    ]
  })

  const nextActions = computed(() => {
    if (growth.value?.actions.length) {
      return growth.value.actions.slice(0, 4).map(item => ({
        title: item.title,
        desc: `${item.reason} · 预期价值：${item.impact}`,
        level: item.priority === 'high' ? 'danger' : item.priority === 'medium' ? 'warning' : 'primary',
        route: item.actionUrl
      }))
    }
    return [{
      title: '运行首次 AI 引擎监测',
      desc: '用真实客户问题在多模型（DeepSeek、Kimi、ChatGPT、通义千问）上跑一遍，生成可见度基线。',
      level: 'primary',
      route: '/workspace/monitoring/runs'
    }]
  })

  const trendDates = computed(() => overview.value.trends.dates)
  const mentionRates = computed(() => overview.value.trends.mentionRates)
  const recommendRates = computed(() => overview.value.trends.recommendRates)

  async function loadDashboard() {
    loading.value = true
    loadError.value = false
    try {
      const [dashboardResult, growthResult] = await Promise.allSettled([
        getDashboardOverview(), getGrowthCommandCenter(30)
      ])
      if (dashboardResult.status === 'fulfilled') overview.value = dashboardResult.value
      else { overview.value = getDefaultDashboardOverview(); loadError.value = true }
      if (growthResult.status === 'fulfilled') growth.value = growthResult.value
      else loadError.value = true
    } finally {
      loading.value = false
    }
  }

  return {
    loading,
    loadError,
    currentDate,
    metricCards,
    nextActions,
    latestPublications: computed(() => overview.value.latestPublications),
    trendDates,
    mentionRates,
    recommendRates,
    loadDashboard
  }
}
