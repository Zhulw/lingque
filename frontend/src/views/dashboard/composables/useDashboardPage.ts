import { computed, ref } from 'vue'
import { useAuthStore } from '@/stores/auth'
import {
  getDashboardOverview,
  getDefaultDashboardOverview,
  type DashboardOverview
} from '@/api/dashboard'
import { buildPolylinePoints, getCurrentMonthDay, toNumber } from '../utils'

export function useDashboardPage() {
  const authStore = useAuthStore()
  const loading = ref(false)
  const overview = ref<DashboardOverview>(getDefaultDashboardOverview())

  const data = computed(() => overview.value as any)
  const userName = computed(() => authStore.displayName || '灵雀团队')
  const currentDate = computed(getCurrentMonthDay)

  const metricCards = computed(() => {
    const metrics = data.value.metrics || {}

    return [
      {
        label: 'AI 可见度总分',
        value: `${toNumber(metrics.visibilityRate, 72)}%`,
        desc: '综合品牌提及、推荐倾向与语义占位',
        status: metrics.visibilityChange || '持续监测',
        statusClass: 'success',
        icon: '◈',
        route: '/workspace/monitoring'
      },
      {
        label: '品牌知识资产',
        value: `${toNumber(metrics.knowledgeItemCount, 7)} 条`,
        desc: '企业事实、产品服务、FAQ、资质证明',
        status: '待持续补充',
        statusClass: 'warning',
        icon: '▦',
        route: '/workspace/brand'
      },
      {
        label: '关键词与问题库',
        value: `${toNumber(metrics.questionItemCount, 9)} 个`,
        desc: '核心词、用户问题、主题簇与搜索意图',
        status: '影响选题',
        statusClass: 'success',
        icon: '⌁',
        route: '/workspace/keywords'
      },
      {
        label: '已发布内容',
        value: `${toNumber(metrics.monthlyPublishedCount, 0)} 篇`,
        desc: '站内内容资产与发布记录',
        status: metrics.monthlyPublishedChange || '本月数据',
        statusClass: 'neutral',
        icon: '✦',
        route: '/workspace/records'
      },
      {
        label: '品牌被提及',
        value: `${toNumber(metrics.brandMentionCount, 0)} 次`,
        desc: 'AI 回答中出现明确品牌实体的次数',
        status: metrics.brandMentionChange || '基线数据',
        statusClass: 'success',
        icon: '◎',
        route: '/workspace/monitoring'
      },
      {
        label: '回测任务',
        value: `${toNumber(metrics.recheckRunCount, 2)} 次`,
        desc: '发布后用问题库模拟用户提问并评估效果',
        status: '闭环关键',
        statusClass: 'warning',
        icon: '↻',
        route: '/workspace/records'
      }
    ]
  })

  const workflowSteps = computed(() => [
    {
      title: '企业知识库',
      desc: '沉淀品牌事实，限制 AI 创文边界',
      value: `${toNumber(data.value.metrics?.knowledgeItemCount, 7)} 条知识`,
      route: '/workspace/brand'
    },
    {
      title: 'AI 可见度诊断',
      desc: '检测品牌是否被提到、说准、推荐',
      value: `${toNumber(data.value.metrics?.visibilityRate, 72)}% 可见度`,
      route: '/workspace/monitoring'
    },
    {
      title: '内容生成',
      desc: '基于知识库和问题库生成 GEO 内容',
      value: '知识增强创文',
      route: '/workspace/articles'
    },
    {
      title: '站内发布',
      desc: '把文章变成可访问的内容资产',
      value: `${toNumber(data.value.metrics?.monthlyPublishedCount, 0)} 篇发布`,
      route: '/workspace/records'
    },
    {
      title: '回测诊断',
      desc: '验证发布后 AI 回答是否改善',
      value: `${toNumber(data.value.metrics?.recheckRunCount, 2)} 次回测`,
      route: '/workspace/records'
    }
  ])

  const nextActions = computed(() => [
    {
      title: '补充品牌知识库',
      desc: '建议补充产品优势、客户案例、FAQ 和资质证明，减少 AI 幻觉。',
      level: 'warning',
      route: '/workspace/brand'
    },
    {
      title: '扩展问题库覆盖',
      desc: '围绕核心关键词沉淀真实用户问题，用于诊断、创文和回测。',
      level: 'success',
      route: '/workspace/keywords'
    },
    {
      title: '生成并发布 GEO 内容',
      desc: '优先围绕低覆盖问题生成定义型、FAQ 型和场景型文章。',
      level: 'primary',
      route: '/workspace/articles'
    },
    {
      title: '对已发布文章发起回测',
      desc: '用问题级明细判断品牌提及、准确性和推荐倾向是否改善。',
      level: 'danger',
      route: '/workspace/records'
    }
  ])

  const platforms = computed(() => {
    const list = data.value.platforms
    if (Array.isArray(list) && list.length > 0) {
      return list
    }

    return [
      { name: 'DeepSeek', icon: 'D', score: 72, change: '' },
      { name: '通义千问', icon: 'Q', score: 64, change: '' },
      { name: '豆包', icon: '豆', score: 58, change: '' },
      { name: 'Kimi', icon: 'K', score: 52, change: '' }
    ]
  })

  const latestPublications = computed(() => {
    const list = data.value.latestPublications
    if (Array.isArray(list) && list.length > 0) {
      return list
    }

    return [
      {
        id: -1,
        title: '暂无最新发布记录',
        platform: '站内发布',
        time: '待发布',
        status: '待开始',
        statusClass: 'neutral'
      }
    ]
  })

  const trendDates = computed(() => {
    const dates = data.value.trends?.dates
    if (Array.isArray(dates) && dates.length > 0) return dates
    return ['D-6', 'D-5', 'D-4', 'D-3', 'D-2', 'D-1', 'Today']
  })

  const mentionPoints = computed(() =>
    buildPolylinePoints(data.value.trends?.mentionRates || [28, 36, 42, 48, 56, 61, 72])
  )

  const recommendPoints = computed(() =>
    buildPolylinePoints(data.value.trends?.recommendRates || [18, 24, 28, 36, 42, 48, 56])
  )

  async function loadDashboard() {
    loading.value = true

    try {
      overview.value = await getDashboardOverview()
    } catch (error) {
      console.warn('Dashboard overview fallback:', error)
      overview.value = getDefaultDashboardOverview()
    } finally {
      loading.value = false
    }
  }

  return {
    loading,
    userName,
    currentDate,
    metricCards,
    workflowSteps,
    nextActions,
    platforms,
    latestPublications,
    trendDates,
    mentionPoints,
    recommendPoints,
    loadDashboard
  }
}
