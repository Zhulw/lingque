import { ref } from 'vue'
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

export function useAutomationsPage() {
  const automations = ref<Automation[]>([])
  const loading = ref(true)
  const filterStatus = ref('')
  const editingAutomation = ref<Automation | null>(null)
  const saving = ref(false)
  const form = ref<AutomationCreateRequest>(createDefaultAutomationForm())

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
      const err = error as Error
      console.error('保存失败:', err.message)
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
      const err = error as Error
      console.error('执行失败:', err.message)
      return false
    }
  }

  async function enable(automation: Automation) {
    try {
      await enableAutomation(automation.id)
      await loadAutomations()
    } catch (error: unknown) {
      const err = error as Error
      console.error('启用失败:', err.message)
    }
  }

  async function disable(automation: Automation) {
    try {
      await disableAutomation(automation.id)
      await loadAutomations()
    } catch (error: unknown) {
      const err = error as Error
      console.error('停用失败:', err.message)
    }
  }

  async function removeAutomation(automation: Automation) {
    try {
      await deleteAutomation(automation.id)
      await loadAutomations()
    } catch (error: unknown) {
      const err = error as Error
      console.error('删除失败:', err.message)
    }
  }

  return {
    automations,
    loading,
    filterStatus,
    editingAutomation,
    saving,
    form,
    loadAutomations,
    prepareCreate,
    prepareEdit,
    saveAutomation,
    execute,
    enable,
    disable,
    removeAutomation
  }
}
