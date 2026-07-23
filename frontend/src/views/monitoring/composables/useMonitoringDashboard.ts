import { computed, ref } from 'vue'
import { getVisibilityRuns, providerOptions, type VisibilityRun } from '@/api/visibility'
import { scoreText } from '../utils'

export function useMonitoringDashboard() {
  const runs = ref<VisibilityRun[]>([])
  const total = ref(0)
  const loading = ref(false)
  const providers = providerOptions

  const latestRun = computed(() => runs.value[0] || null)
  const latestScore = computed(() => scoreText(latestRun.value?.visibilityScore))

  async function loadRuns() {
    loading.value = true

    try {
      const page = await getVisibilityRuns({
        pageNo: 1,
        pageSize: 8
      })

      runs.value = page.records || []
      total.value = Number(page.total || 0)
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
    loadRuns
  }
}