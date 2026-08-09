import { computed, ref } from 'vue'
import { getVisibilityRuns, getVisibilityTrend, type VisibilityRun, type VisibilityTrend } from '@/api/visibility'
import { listAiProviders, type AiProviderConfig } from '@/api/ai-providers'
import { scoreText } from '../utils'

export function useMonitoringDashboard() {
  const runs = ref<VisibilityRun[]>([])
  const total = ref(0)
  const loading = ref(false)
  const providers = ref<AiProviderConfig[]>([])
  const errorMessage = ref('')
  const trend = ref<VisibilityTrend>({ points: [], domainDelta: 0 })

  const latestRun = computed(() => runs.value.find((run) => run.visibilityScore != null) || runs.value[0] || null)
  const latestScore = computed(() => scoreText(latestRun.value?.visibilityScore))

  async function loadDashboard() {
    loading.value = true
    errorMessage.value = ''

    try {
      const [runsResult, providersResult, trendResult] = await Promise.allSettled([
        getVisibilityRuns({ pageNo: 1, pageSize: 8 }),
        listAiProviders(),
        getVisibilityTrend(12)
      ])

      if (runsResult.status === 'fulfilled') {
        runs.value = runsResult.value.records || []
        total.value = Number(runsResult.value.total || 0)
      } else {
        errorMessage.value = '可见度检测数据加载失败，请稍后重试'
      }

      if (providersResult.status === 'fulfilled') {
        providers.value = providersResult.value || []
      } else {
        errorMessage.value ||= 'AI 引擎状态加载失败，请稍后重试'
      }

      if (trendResult.status === 'fulfilled') {
        trend.value = trendResult.value
      } else {
        errorMessage.value ||= '趋势数据加载失败，请稍后重试'
      }
    } finally {
      loading.value = false
    }
  }

  return {
    runs,
    total,
    loading,
    providers,
    latestRun,
    latestScore,
    errorMessage,
    trend,
    loadDashboard
  }
}
