import { ref } from 'vue'
import {
  getArticleRecheckRun,
  getArticleRecheckResults,
  type ArticleRecheckResult,
  type ArticleRecheckRun
} from '@/api/content'

export function useRecheckReport(runId: string) {
  const run = ref<ArticleRecheckRun | null>(null)
  const results = ref<ArticleRecheckResult[]>([])
  const loading = ref(false)
  let timer: number | undefined

  async function loadReport() {
    if (!runId) return

    loading.value = true
    try {
      run.value = await getArticleRecheckRun(runId)
      results.value = await getArticleRecheckResults(runId)
    } finally {
      loading.value = false
    }
  }

  function startPolling() {
    loadReport()
    timer = window.setInterval(() => {
      if (run.value?.status === 'running') {
        loadReport()
      }
    }, 8000)
  }

  function stopPolling() {
    if (timer) {
      window.clearInterval(timer)
    }
  }

  return {
    run,
    results,
    loading,
    loadReport,
    startPolling,
    stopPolling
  }
}
