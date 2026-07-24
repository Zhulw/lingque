import type { Automation, AutomationCreateRequest } from '@/api/automation'

export function createDefaultAutomationForm(): AutomationCreateRequest {
  return {
    name: '',
    description: '',
    triggerType: 'MANUAL',
    triggerConfig: '',
    actionType: 'PUBLISH_SITE',
    actionConfig: '',
    status: 'ACTIVE'
  }
}

export function automationToForm(automation: Automation): AutomationCreateRequest {
  return {
    name: automation.name,
    description: automation.description,
    triggerType: automation.triggerType,
    triggerConfig: automation.triggerConfig,
    actionType: automation.actionType,
    actionConfig: automation.actionConfig,
    status: automation.status
  }
}

export function formatDate(date?: string) {
  if (!date) return '-'
  return date.replace('T', ' ').slice(0, 16)
}
