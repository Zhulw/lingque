import { ref } from 'vue'
import { getVisibilityRunReport, type VisibilityRunReport } from '@/api/visibility'

export function useVisibilityRunDetail() {
  const report = ref<VisibilityRunReport | null>(null)
  const loading = ref(false)

  async function loadReport(id: string) {
    loading.value = true

    try {
      report.value = await getVisibilityRunReport(id)
    } finally {
      loading.value = false
    }
  }

  return {
    report,
    loading,
    loadReport
  }
}