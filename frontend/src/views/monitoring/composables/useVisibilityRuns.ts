import { ref } from 'vue'
import {
  createVisibilityRun,
  getVisibilityRuns,
  startVisibilityRun,
  type VisibilityRun
} from '@/api/visibility'

type CreateRunPayload = Parameters<typeof createVisibilityRun>[0]

export function useVisibilityRuns() {
  const runs = ref<VisibilityRun[]>([])
  const loading = ref(false)
  const creating = ref(false)
  const startingIds = ref<string[]>([])
  const filterStatus = ref('')
  const errorMessage = ref('')

  async function loadRuns() {
    loading.value = true

    try {
      const page = await getVisibilityRuns({
        pageNo: 1,
        pageSize: 20,
        status: filterStatus.value || undefined
      })

      runs.value = page.records || []
    } finally {
      loading.value = false
    }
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
    } catch (error) {
      const message = error instanceof Error ? error.message : '启动任务失败'
      window.alert(message)
      console.error(error)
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
    loadRuns,
    createRun,
    startRun
  }
}