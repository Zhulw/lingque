import { computed, ref, onBeforeUnmount } from 'vue'
import {
  createCrawlerTask,
  exportCrawlerResults,
  getCrawlerProgressSseUrl,
  getCrawlerResults,
  getCrawlerTask,
  getCrawlerTasks,
  type CrawlerProgressEvent,
  type CrawlerResult,
  type CrawlerTask,
  type CrawlerTaskCreateRequest
} from '@/api/crawler'
import { AuthorizedEventSource } from '@/utils/authorized-event-source'

const POLLING_INTERVAL_MS = 3_000

export function useCrawlerTasks() {
  onBeforeUnmount(() => {
    stopTracking()
  })
  const tasks = ref<CrawlerTask[]>([])
  const loading = ref(true)
  const errorMessage = ref('')
  const creating = ref(false)
  const createError = ref('')
  const selectedTask = ref<CrawlerTask | null>(null)
  const results = ref<CrawlerResult[]>([])
  const resultsLoading = ref(false)

  const progress = ref(0)
  const progressStage = ref('')
  const progressMessage = ref('')
  const trackedTaskId = ref<number | null>(null)

  const eventSources = new Map<number, AuthorizedEventSource>()
  const pollingTimers = new Map<number, number>()

  const totalIndexed = computed(() =>
    tasks.value.reduce((acc, task) => acc + (task.indexedCount || 0), 0)
  )

  const totalNotIndexed = computed(() =>
    tasks.value.reduce((acc, task) => acc + (task.notIndexedCount || 0), 0)
  )

  const avgCoverage = computed(() => {
    const valid = tasks.value.filter((task) => task.coverageRate != null)
    if (valid.length === 0) return '0.0'

    const sum = valid.reduce((acc, task) => acc + (task.coverageRate || 0), 0)
    return (sum / valid.length).toFixed(1)
  })

  function closeEventSource(taskId: number) {
    const es = eventSources.get(taskId)
    if (es) {
      es.close()
      eventSources.delete(taskId)
    }
  }

  function clearPolling(taskId: number) {
    const pt = pollingTimers.get(taskId)
    if (pt !== undefined) {
      window.clearInterval(pt)
      pollingTimers.delete(taskId)
    }
  }

  function stopTracking(taskId?: number) {
    if (typeof taskId === 'number') {
      closeEventSource(taskId)
      clearPolling(taskId)
    } else {
      const eKeys = Array.from(eventSources.keys())
      for (const id of eKeys) closeEventSource(id)
      const pKeys = Array.from(pollingTimers.keys())
      for (const id of pKeys) clearPolling(id)
    }
  }

  function stageLabel(stage: string): string {
    const labels: Record<string, string> = {
      start: '准备执行',
      running: '正在抓取',
      complete: '抓取完成',
      failed: '抓取失败',
      unknown: '等待中',
      pending: '等待开始'
    }
    return labels[stage] || stage
  }

  async function refreshTask(taskId: number) {
    try {
      const updated = await getCrawlerTask(taskId)
      const idx = tasks.value.findIndex((t) => t.id === taskId)
      if (idx >= 0) {
        tasks.value[idx] = updated
      }
      if (selectedTask.value?.id === taskId) {
        selectedTask.value = updated
      }
      return updated
    } catch {
      return null
    }
  }

  function startPollingFallback(taskId: number) {
    clearPolling(taskId)
    let pollCount = 0
    const timer = window.setInterval(async () => {
      pollCount++
      const updated = await refreshTask(taskId)
      if (!updated || updated.status === 'COMPLETED' || updated.status === 'FAILED' || pollCount >= 40) {
        clearPolling(taskId)
        if (updated && updated.status === 'COMPLETED') {
          await loadResults(taskId)
        }
      }
    }, POLLING_INTERVAL_MS)
    pollingTimers.set(taskId, timer)
  }

  function trackProgress(taskId: number, isMainFocus = true) {
    stopTracking(taskId)
    
    if (isMainFocus) {
      trackedTaskId.value = taskId
      progress.value = 0
      progressStage.value = 'pending'
      progressMessage.value = '任务已提交，正在初始化...'
    }

    if (typeof fetch === 'undefined') {
      startPollingFallback(taskId)
      return
    }

    try {
      const es = new AuthorizedEventSource(getCrawlerProgressSseUrl(taskId))
      eventSources.set(taskId, es)

      es.addEventListener('progress', (e: MessageEvent) => {
        try {
          const data: CrawlerProgressEvent = JSON.parse(e.data)
          const pct = Math.max(0, Math.min(100, data.percent ?? 0))
          
          if (trackedTaskId.value === taskId || isMainFocus) {
            progress.value = pct
            progressStage.value = data.stage || ''
            progressMessage.value = data.message || ''
          }

          // 同步更新任务列表中的进度，使表格内联进度条实时刷新
          const idx = tasks.value.findIndex((t) => t.id === taskId)
          if (idx >= 0) {
            tasks.value[idx] = {
              ...tasks.value[idx],
              progress: pct,
              progressStage: data.stage || '',
              status: data.status === 'success' ? 'COMPLETED'
                : data.status === 'failed' ? 'FAILED' : 'RUNNING'
            }
          }
          if (selectedTask.value?.id === taskId) {
            selectedTask.value = { ...selectedTask.value, progress: pct, progressStage: data.stage || '' }
          }

          if (data.status === 'success' || data.status === 'failed') {
            stopTracking(taskId)
            if (trackedTaskId.value === taskId) {
              trackedTaskId.value = null
              progress.value = data.status === 'success' ? 100 : 0
              progressStage.value = data.status === 'success' ? 'complete' : 'failed'
            }
            // 刷新任务状态，completed 的任务不再追踪
            refreshTask(taskId).then((updated) => {
              if (updated && updated.status === 'COMPLETED') {
                loadResults(taskId)
              }
            })
          }
        } catch {
          // ignore malformed events
        }
      })

      es.onerror = () => {
        closeEventSource(taskId)
        startPollingFallback(taskId)
      }
    } catch {
      startPollingFallback(taskId)
    }
  }

  async function loadTasks() {
    loading.value = true

    try {
      const result = await getCrawlerTasks(1, 50)
      tasks.value = result.records

      // 先清理所有旧的 SSE/轮询，避免重复监听
      stopTracking()

      // 只对真正运行中/等待中的任务开 SSE，已完成/失败的不需要监听
      const runningTasks = result.records.filter(
        (t) => t.status === 'RUNNING' || t.status === 'PENDING'
      )
      runningTasks.forEach((t, index) => {
        trackProgress(t.id, index === 0)
      })
    } catch {
      tasks.value = []
    } finally {
      loading.value = false
    }
  }

  async function createTask(payload: CrawlerTaskCreateRequest) {
    createError.value = ''

    if (!payload.name.trim()) {
      createError.value = '请输入任务名称'
      return null
    }

    if (!payload.brandName.trim()) {
      createError.value = '请输入品牌名称'
      return null
    }

    if (payload.questions.length === 0) {
      createError.value = '请输入至少一个检测问题'
      return null
    }

    creating.value = true

    try {
      const task = await createCrawlerTask(payload)
      tasks.value.unshift(task)
      selectedTask.value = task
      trackProgress(task.id)
      return task
    } catch (error) {
      createError.value = error instanceof Error ? error.message : '创建失败'
      return null
    } finally {
      creating.value = false
    }
  }

  async function viewTask(task: CrawlerTask) {
    selectedTask.value = task
    await loadResults(task.id)
  }

  function closeTask() {
    selectedTask.value = null
  }

  async function loadResults(taskId: number) {
    resultsLoading.value = true

    try {
      results.value = await getCrawlerResults(taskId)
    } catch {
      results.value = []
    } finally {
      resultsLoading.value = false
    }
  }

  async function exportResults(taskId: number) {
    try {
      return await exportCrawlerResults(taskId)
    } catch {
      return []
    }
  }

  return {
    tasks,
    loading,
    errorMessage,
    creating,
    createError,
    selectedTask,
    results,
    resultsLoading,
    progress,
    progressStage,
    progressMessage,
    trackedTaskId,
    stageLabel,
    totalIndexed,
    totalNotIndexed,
    avgCoverage,
    loadTasks,
    createTask,
    viewTask,
    closeTask,
    loadResults,
    exportResults,
    stopTracking
  }
}
