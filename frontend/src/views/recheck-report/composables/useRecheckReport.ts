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
  const error = ref('')
  let timer: number | undefined

  async function loadReport() {
    if (!runId) return

    loading.value = true
    try {
      run.value = await getArticleRecheckRun(runId)
      results.value = await getArticleRecheckResults(runId)
      error.value = ''
      // 任务已结束则停止轮询
      if (run.value && run.value.status !== 'running') {
        stopPolling()
      }
    } catch (e: any) {
      error.value = e?.message || '报告加载失败'
    } finally {
      loading.value = false
    }
  }

  function startPolling() {
    loadReport()
    // 固定间隔轮询：失败后仍继续下一次，避免瞬时错误导致永久停止
    timer = window.setInterval(() => {
      if (run.value?.status === 'running' || !run.value) {
        loadReport()
      }
    }, 8000)
  }

  function stopPolling() {
    if (timer) {
      window.clearInterval(timer)
      timer = undefined
    }
  }

  return {
    run,
    results,
    loading,
    error,
    loadReport,
    startPolling,
    stopPolling
  }
}
