import { computed, ref } from 'vue'
import {
  convertSuggestionToTask,
  createOptimizerTask,
  getOptimizerTasks,
  updateSuggestionStatus,
  type OptimizerSuggestion,
  type OptimizerTask,
  type OptimizerTaskCreateRequest
} from '@/api/optimizer'

export function useOptimizerTasks() {
  const tasks = ref<OptimizerTask[]>([])
  const loading = ref(true)
  const errorMessage = ref('')
  const creating = ref(false)
  const createError = ref('')
  const selectedTask = ref<OptimizerTask | null>(null)

  const avgScore = computed(() => {
    const valid = tasks.value.filter((task) => task.overallScore)
    if (valid.length === 0) return '-'

    const sum = valid.reduce((acc, task) => acc + (task.overallScore || 0), 0)
    return (sum / valid.length).toFixed(1)
  })

  const totalHighPriority = computed(() =>
    tasks.value.reduce((acc, task) => acc + (task.highPriorityCount || 0), 0)
  )

  const totalAdopted = computed(() =>
    tasks.value.reduce(
      (acc, task) => acc + (task.suggestions?.filter((suggestion) => suggestion.status === 'ADOPTED').length || 0),
      0
    )
  )

  async function loadTasks() {
    loading.value = true
    errorMessage.value = ''

    try {
      const result = await getOptimizerTasks(1, 50)
      tasks.value = result.records
    } catch (error) {
      tasks.value = []
      errorMessage.value = error instanceof Error ? error.message : '优化任务加载失败'
    } finally {
      loading.value = false
    }
  }

  async function createTask(payload: OptimizerTaskCreateRequest) {
    createError.value = ''

    if (!payload.name.trim()) {
      createError.value = '请输入任务名称'
      return null
    }

    if (!payload.brandName.trim()) {
      createError.value = '请输入品牌名称'
      return null
    }

    creating.value = true

    try {
      const task = await createOptimizerTask(payload)
      tasks.value.unshift(task)
      selectedTask.value = task
      return task
    } catch (error) {
      createError.value = error instanceof Error ? error.message : '创建失败'
      return null
    } finally {
      creating.value = false
    }
  }

  async function adoptSuggestion(suggestion: OptimizerSuggestion) {
    try {
      await updateSuggestionStatus(suggestion.id, 'ADOPTED')
      suggestion.status = 'ADOPTED'
    } catch (error) {
      console.error(error)
    }
  }

  async function ignoreSuggestion(suggestion: OptimizerSuggestion) {
    try {
      await updateSuggestionStatus(suggestion.id, 'IGNORED')
      suggestion.status = 'IGNORED'
    } catch (error) {
      console.error(error)
    }
  }

  /** 优化建议一键转为协作任务 */
  async function convertToTask(suggestion: OptimizerSuggestion): Promise<{ taskId: number }> {
    return await convertSuggestionToTask(suggestion.id)
  }

  function viewTask(task: OptimizerTask) {
    selectedTask.value = task
  }

  function closeTask() {
    selectedTask.value = null
  }

  return {
    tasks,
    loading,
    errorMessage,
    creating,
    createError,
    selectedTask,
    avgScore,
    totalHighPriority,
    totalAdopted,
    loadTasks,
    createTask,
    adoptSuggestion,
    ignoreSuggestion,
    convertToTask,
    viewTask,
    closeTask
  }
}
