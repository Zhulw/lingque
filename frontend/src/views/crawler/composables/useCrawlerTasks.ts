import { computed, ref } from 'vue'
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

const POLLING_INTERVAL_MS = 3_000

export function useCrawlerTasks() {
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

  let eventSource: EventSource | null = null
  let pollingTimer: number | undefined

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

  function closeEventSource() {
    if (eventSource) {
      eventSource.close()
      eventSource = null
    }
  }

  function clearPolling() {
    if (pollingTimer) {
      window.clearInterval(pollingTimer)
      pollingTimer = undefined
    }
  }

  function stopTracking() {
    closeEventSource()
    clearPolling()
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
    clearPolling()
    pollingTimer = window.setInterval(async () => {
      const updated = await refreshTask(taskId)
      if (updated && (updated.status === 'COMPLETED' || updated.status === 'FAILED')) {
        clearPolling()
        await loadResults(taskId)
      }
    }, POLLING_INTERVAL_MS)
  }

  function trackProgress(taskId: number) {
    stopTracking()
    trackedTaskId.value = taskId
    progress.value = 0
    progressStage.value = 'pending'
    progressMessage.value = '任务已提交，正在初始化...'

    if (typeof EventSource === 'undefined') {
      startPollingFallback(taskId)
      return
    }

    try {
      eventSource = new EventSource(getCrawlerProgressSseUrl(taskId))

      eventSource.addEventListener('progress', (e: MessageEvent) => {
        try {
          const data: CrawlerProgressEvent = JSON.parse(e.data)
          const pct = Math.max(0, Math.min(100, data.percent ?? 0))
          progress.value = pct
          progressStage.value = data.stage || ''
          progressMessage.value = data.message || ''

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
            closeEventSource()
            clearPolling()
            trackedTaskId.value = null
            refreshTask(taskId).then(() => loadResults(taskId))
          }
        } catch {
          // ignore malformed events
        }
      })

      eventSource.onerror = () => {
        closeEventSource()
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

      // 页面加载时自动追踪运行中的任务
      const runningTask = result.records.find((t) => t.status === 'RUNNING' || t.status === 'PENDING')
      if (runningTask) {
        selectedTask.value = runningTask
        trackProgress(runningTask.id)
      }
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
