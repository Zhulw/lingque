import { ref } from 'vue'
import {
  createVisibilityRun,
  getVisibilityRuns,
  startVisibilityRun,
  type VisibilityRun
} from '@/api/visibility'
import { notifyError, notifySuccess } from '@/utils/feedback'
import { timeRangeStart, type TimeRangeKey } from './useMonitoringDashboard'

type CreateRunPayload = Parameters<typeof createVisibilityRun>[0]

export function useVisibilityRuns() {
  const runs = ref<VisibilityRun[]>([])
  const loading = ref(false)
  const creating = ref(false)
  const startingIds = ref<string[]>([])
  const filterStatus = ref('')
  const errorMessage = ref('')

  // 任务列表筛选：时间范围 / 品牌 / 引擎
  const timeRange = ref<TimeRangeKey>('all')
  const brandName = ref('')
  const provider = ref('')

  async function loadRuns() {
    loading.value = true

    try {
      const page = await getVisibilityRuns({
        pageNo: 1,
        pageSize: 20,
        status: filterStatus.value || undefined,
        brandName: brandName.value.trim() || undefined,
        provider: provider.value || undefined,
        startTime: timeRangeStart(timeRange.value)
      })

      runs.value = page.records || []
    } finally {
      loading.value = false
    }
  }

  function resetFilters() {
    timeRange.value = 'all'
    brandName.value = ''
    provider.value = ''
    filterStatus.value = ''
    loadRuns()
  }

  async function createRun(payload: CreateRunPayload) {
    errorMessage.value = ''

    if (!payload.name || !payload.brandName || payload.prompts.length === 0 || payload.providers.length === 0) {
      errorMessage.value = '请填写任务名称、品牌名称、检测模型和检测问题'
      return null
    }

    creating.value = true

    try {
      const run = await createVisibilityRun(payload)
      await loadRuns()
      return run
    } catch (error) {
      errorMessage.value = error instanceof Error ? error.message : '创建任务失败'
      return null
    } finally {
      creating.value = false
    }
  }

  async function startRun(id: string) {
    if (startingIds.value.includes(id)) return

    startingIds.value.push(id)

    try {
      await startVisibilityRun(id)
      await new Promise((resolve) => window.setTimeout(resolve, 800))
      await loadRuns()
      notifySuccess('检测任务已启动')
    } catch (error) {
      notifyError(error, '启动检测任务失败')
    } finally {
      startingIds.value = startingIds.value.filter((item) => item !== id)
    }
  }

  return {
    runs,
    loading,
    creating,
    startingIds,
    filterStatus,
    errorMessage,
    timeRange,
    brandName,
    provider,
    loadRuns,
    resetFilters,
    createRun,
    startRun
  }
}
