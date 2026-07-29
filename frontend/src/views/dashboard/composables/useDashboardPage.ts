import { computed, ref } from 'vue'
import {
  getDashboardOverview,
  getDefaultDashboardOverview,
  type DashboardOverview
} from '@/api/dashboard'
import { getCurrentMonthDay } from '../utils'

function formatPercent(value: number | null) {
  if (value === null) return '--'
  return `${Number(value.toFixed(1))}%`
}

function formatCount(value: number | null, unit: string) {
  if (value === null) return '--'
  return `${Math.round(value).toLocaleString('zh-CN')} ${unit}`
}

export function useDashboardPage() {
  const loading = ref(false)
  const loadError = ref(false)
  const overview = ref<DashboardOverview>(getDefaultDashboardOverview())
  const currentDate = computed(getCurrentMonthDay)

  const metricCards = computed(() => {
    const metrics = overview.value.metrics
    const growth = metrics.growthRate
    const growthText = growth === null
      ? '暂无周期对比'
      : `${growth > 0 ? '+' : ''}${Number(growth.toFixed(1))}% 较上周期`

    return [
      {
        label: 'AI 提及率',
        value: formatPercent(metrics.mentionRate),
        meta: growthText,
        metaTone: growth !== null && growth < 0 ? 'danger' : 'success',
        icon: 'mention',
        route: '/workspace/monitoring'
      },
      {
        label: 'AI 推荐率',
        value: formatPercent(metrics.recommendRate),
        meta: overview.value.hasMonitoringData ? '最近一次监测' : '等待首次诊断',
        metaTone: 'primary',
        icon: 'recommend',
        route: '/workspace/monitoring'
      },
      {
        label: '品牌提及次数',
        value: formatCount(metrics.brandMentionCount, '次'),
        meta: overview.value.hasMonitoringData ? '最近一次监测' : '暂无监测记录',
        metaTone: 'neutral',
        icon: 'brand',
        route: '/workspace/monitoring'
      },
      {
        label: '活跃预警',
        value: `${metrics.activeAlertCount.toLocaleString('zh-CN')} 条`,
        meta: metrics.activeAlertCount > 0 ? '需要及时处理' : '当前无异常',
        metaTone: metrics.activeAlertCount > 0 ? 'danger' : 'success',
        icon: 'alert',
        route: '/workspace/alert'
      }
    ]
  })

  const workflowSteps = computed(() => {
    const metrics = overview.value.metrics

    return [
      {
        phase: '企业资产',
        title: '企业知识库',
        value: '进入知识库',
        note: '沉淀品牌事实与企业资料',
        icon: 'assets',
        route: '/workspace/brand?section=knowledge'
      },
      {
        phase: 'AI 可见度',
        title: '诊断基线',
        value: overview.value.hasMonitoringData
          ? `${overview.value.monitoringTotal} 次诊断`
          : '待首次诊断',
        note: '明确品牌提及与推荐表现',
        icon: 'sources',
        route: '/workspace/monitoring'
      },
      {
        phase: '内容运营',
        title: '渠道管理',
        value: `${metrics.mediaCount} 个渠道`,
        note: '配置内容发布渠道',
        icon: 'sources',
        route: '/workspace/media'
      },
      {
        phase: '内容运营',
        title: '发布中心',
        value: `${metrics.completedTaskCount}/${metrics.taskCount} 已完成`,
        note: '内容分发进度',
        icon: 'publish',
        route: '/workspace/publish'
      },
      {
        phase: '效果监测',
        title: '收录与回测',
        value: metrics.contentHealthAvgScore > 0
          ? `${Math.round(metrics.contentHealthAvgScore)} 分`
          : '等待内容数据',
        note: '验证发布后的实际效果',
        icon: 'monitor',
        route: '/workspace/records'
      }
    ]
  })

  const nextActions = computed(() => {
    const metrics = overview.value.metrics
    const actions: Array<{
      title: string
      desc: string
      level: 'primary' | 'success' | 'warning' | 'danger'
      route: string
    }> = []

    if (metrics.activeAlertCount > 0) {
      actions.push({
        title: '处理活跃预警',
        desc: `当前有 ${metrics.activeAlertCount} 条预警尚未关闭。`,
        level: 'danger',
        route: '/workspace/alert'
      })
    }

    if (!overview.value.hasMonitoringData) {
      actions.push({
        title: '完成首次 AI 诊断',
        desc: '建立提及率与推荐率的初始基线。',
        level: 'primary',
        route: '/workspace/monitoring'
      })
    }

    if (metrics.keywordCount === 0) {
      actions.push({
        title: '建立关键词与问题库',
        desc: '补充真实用户问题，为诊断和创文提供输入。',
        level: 'warning',
        route: '/workspace/keywords'
      })
    }

    if (metrics.mediaCount === 0) {
      actions.push({
        title: '配置发布渠道',
        desc: '接入可发布渠道，形成全域分发基础。',
        level: 'warning',
        route: '/workspace/media'
      })
    }

    if (metrics.articleCount === 0) {
      actions.push({
        title: '生成首篇 GEO 内容',
        desc: '基于品牌知识和问题库创建可信内容。',
        level: 'primary',
        route: '/workspace/articles'
      })
    }

    if (metrics.contentHealthAvgScore > 0 && metrics.contentHealthAvgScore < 70) {
      actions.push({
        title: '优化内容健康度',
        desc: `当前内容健康均分为 ${Math.round(metrics.contentHealthAvgScore)}。`,
        level: 'warning',
        route: '/workspace/content-health'
      })
    }

    return actions.slice(0, 4)
  })

  const trendDates = computed(() => overview.value.trends.dates)
  const mentionRates = computed(() => overview.value.trends.mentionRates)
  const recommendRates = computed(() => overview.value.trends.recommendRates)

  async function loadDashboard() {
    loading.value = true
    loadError.value = false

    try {
      overview.value = await getDashboardOverview()
    } catch (error) {
      console.warn('Dashboard overview unavailable:', error)
      overview.value = getDefaultDashboardOverview()
      loadError.value = true
    } finally {
      loading.value = false
    }
  }

  return {
    loading,
    loadError,
    currentDate,
    metricCards,
    workflowSteps,
    nextActions,
    platforms: computed(() => overview.value.platforms),
    latestPublications: computed(() => overview.value.latestPublications),
    trendDates,
    mentionRates,
    recommendRates,
    loadDashboard
  }
}
