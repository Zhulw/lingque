import { ref } from 'vue'
import { getVisibilityRunReport, type VisibilityRunReport } from '@/api/visibility'

export function useVisibilityRunDetail() {
  const report = ref<VisibilityRunReport | null>(null)
  const loading = ref(false)
  const error = ref('')

  async function loadReport(id: string) {
    loading.value = true
    error.value = ''

    try {
      report.value = await getVisibilityRunReport(id)
    } catch (e: any) {
      report.value = null
      error.value = e?.message || '报告加载失败'
    } finally {
      loading.value = false
    }
  }

  return {
    report,
    loading,
    error,
    loadReport
  }
}
