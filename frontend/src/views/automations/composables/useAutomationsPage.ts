import { computed, ref } from 'vue'
import {
  createAutomation,
  deleteAutomation,
  disableAutomation,
  enableAutomation,
  executeAutomation,
  getAutomations,
  updateAutomation,
  type Automation,
  type AutomationCreateRequest
} from '@/api/automation'
import { automationToForm, createDefaultAutomationForm } from '../utils'
import { notifyError } from '@/utils/feedback'

export function useAutomationsPage() {
  const automations = ref<Automation[]>([])
  const loading = ref(true)
  const filterStatus = ref('')
  const keyword = ref('')
  const editingAutomation = ref<Automation | null>(null)
  const saving = ref(false)
  const form = ref<AutomationCreateRequest>(createDefaultAutomationForm())

  const filteredAutomations = computed(() => {
    const kw = keyword.value.trim().toLowerCase()
    if (!kw) return automations.value
    return automations.value.filter(
      (item) => item.name.toLowerCase().includes(kw) || (item.description || '').toLowerCase().includes(kw)
    )
  })

  const stats = computed(() => {
    const total = automations.value.length
    const active = automations.value.filter((item) => item.status === 'ACTIVE').length
    const inactive = total - active
    const totalRuns = automations.value.reduce((acc, item) => acc + (item.runCount || 0), 0)
    const totalSuccess = automations.value.reduce((acc, item) => acc + (item.successCount || 0), 0)
    const successRate = totalRuns ? Math.round((totalSuccess / totalRuns) * 100) : 0
    return { total, active, inactive, totalRuns, successRate }
  })

  function resetFilters() {
    filterStatus.value = ''
    keyword.value = ''
    loadAutomations()
  }

  async function loadAutomations() {
    loading.value = true

    try {
      const result = await getAutomations({
        pageNo: 1,
        pageSize: 50,
        status: filterStatus.value || undefined
      })
      automations.value = result.records
    } catch {
      automations.value = []
    } finally {
      loading.value = false
    }
  }

  function prepareCreate() {
    editingAutomation.value = null
    form.value = createDefaultAutomationForm()
  }

  function prepareEdit(automation: Automation) {
    editingAutomation.value = automation
    form.value = automationToForm(automation)
  }

  async function saveAutomation(payload: AutomationCreateRequest) {
    if (!payload.name) return false

    saving.value = true

    try {
      if (editingAutomation.value) {
        await updateAutomation(editingAutomation.value.id, payload)
      } else {
        await createAutomation(payload)
      }
      await loadAutomations()
      return true
    } catch (error: unknown) {
      notifyError(error, '保存自动发布任务失败')
      return false
    } finally {
      saving.value = false
    }
  }

  async function execute(automation: Automation) {
    try {
      await executeAutomation(automation.id)
      await loadAutomations()
      return true
    } catch (error: unknown) {
      notifyError(error, '执行自动发布任务失败')
      return false
    }
  }

  async function enable(automation: Automation) {
    try {
      await enableAutomation(automation.id)
      await loadAutomations()
    } catch (error: unknown) {
      notifyError(error, '启用自动发布任务失败')
    }
  }

  async function disable(automation: Automation) {
    try {
      await disableAutomation(automation.id)
      await loadAutomations()
    } catch (error: unknown) {
      notifyError(error, '停用自动发布任务失败')
    }
  }

  async function removeAutomation(automation: Automation) {
    try {
      await deleteAutomation(automation.id)
      await loadAutomations()
      return true
    } catch (error: unknown) {
      notifyError(error, '删除自动发布任务失败')
      return false
    }
  }

  return {
    automations,
    filteredAutomations,
    loading,
    filterStatus,
    keyword,
    editingAutomation,
    saving,
    form,
    stats,
    loadAutomations,
    resetFilters,
    prepareCreate,
    prepareEdit,
    saveAutomation,
    execute,
    enable,
    disable,
    removeAutomation
  }
}
