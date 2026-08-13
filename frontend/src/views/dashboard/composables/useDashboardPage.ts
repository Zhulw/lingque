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

  const recommendationPower = computed(() => growth.value?.recommendationPower || null)

  const metricCards = computed(() => {
    const metrics = overview.value.metrics
    const power = recommendationPower.value
    return [
      {
        label: '灵雀推荐力',
        value: power?.available ? Number(power.score).toFixed(1) : '--',
        meta: power?.available ? `${power.sampleSize} 条真实回答 · ${power.formulaVersion}` : '完成首次检测后生成',
        metaTone: power?.available ? 'success' : 'neutral',
        icon: 'power',
        route: '/workspace/recommendation'
      },
      {
        label: 'AI 推荐率',
        value: formatPercent(metrics.recommendRate),
        meta: overview.value.hasMonitoringData ? '最近一次多模型检测' : '等待首次检测',
        metaTone: 'primary',
        icon: 'recommend',
        route: '/workspace/monitoring'
      },
      {
        label: '高价值答案机会',
        value: `${growth.value?.promptOpportunities?.filter(item => item.opportunityScore >= 65).length || 0} 个`,
        meta: growth.value?.promptOpportunities?.length ? '已按商业价值排序' : '等待Prompt监测数据',
        metaTone: 'warning',
        icon: 'opportunity',
        route: '/workspace/opportunities'
      },
      {
        label: 'AI 带来转化',
        value: `${growth.value?.attribution.conversions || 0} 次`,
        meta: growth.value?.attribution.referralTrackingReady
          ? `${growth.value?.attribution.aiSessions || 0} 个AI来源会话`
          : '接入归因后开始统计',
        metaTone: growth.value?.attribution.referralTrackingReady ? 'success' : 'neutral',
        icon: 'conversion',
        route: '/workspace/results'
      }
    ]
  })

  const workflowSteps = computed(() => [
    {
      phase: '看见', title: 'AI 推荐力',
      value: recommendationPower.value?.available ? `${Number(recommendationPower.value.score).toFixed(1)} 分` : '等待真实基线',
      note: '确认AI是否看见、引用和推荐品牌', icon: 'sources', route: '/workspace/recommendation'
    },
    {
      phase: '发现', title: '答案机会',
      value: `${growth.value?.promptOpportunities.length || 0} 个机会`,
      note: '找到客户正在问、竞品正在赢的问题', icon: 'assets', route: '/workspace/opportunities'
    },
    {
      phase: '行动', title: '增长任务',
      value: `${growth.value?.actions.length || 0} 项建议`,
      note: '把诊断转成可执行、可验收的任务', icon: 'publish', route: '/workspace/action-center'
    },
    {
      phase: '证明', title: '结果中心',
      value: `${growth.value?.attribution.aiSessions || 0} 个AI会话`,
      note: '连接引用、访问、咨询和成交', icon: 'monitor', route: '/workspace/results'
    }
  ])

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
      title: '建立第一次AI推荐基线',
      desc: '用真实客户问题运行多模型检测，生成灵雀推荐力和机会雷达。',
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
    loading, loadError, currentDate, metricCards, workflowSteps, nextActions,
    recommendationPower,
    platforms: computed(() => overview.value.platforms),
    latestPublications: computed(() => overview.value.latestPublications),
    trendDates, mentionRates, recommendRates, loadDashboard
  }
}
