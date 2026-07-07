import { computed, ref } from 'vue'
import {
  createCrawlerTask,
  getCrawlerResults,
  getCrawlerTasks,
  type CrawlerResult,
  type CrawlerTask,
  type CrawlerTaskCreateRequest
} from '@/api/crawler'

export function useCrawlerTasks() {
  const tasks = ref<CrawlerTask[]>([])
  const loading = ref(true)
  const errorMessage = ref('')
  const creating = ref(false)
  const createError = ref('')
  const selectedTask = ref<CrawlerTask | null>(null)
  const results = ref<CrawlerResult[]>([])
  const resultsLoading = ref(false)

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

  async function loadTasks() {
    loading.value = true

    try {
      const result = await getCrawlerTasks(1, 50)
      tasks.value = result.records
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
      await loadResults(task.id)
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

  return {
    tasks,
    loading,
    errorMessage,
    creating,
    createError,
    selectedTask,
    results,
    resultsLoading,
    totalIndexed,
    totalNotIndexed,
    avgCoverage,
    loadTasks,
    createTask,
    viewTask,
    closeTask
  }
}
