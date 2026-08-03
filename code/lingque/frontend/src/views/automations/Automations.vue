<template>
  <div>
    <div class="page-head">
      <div>
        <span>AUTOMATIONS</span>
        <h1>自动发布</h1>
        <p>配置自动化内容发布任务</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" @click="openCreateDialog">
          <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M5 12h14"></path><path d="M12 5v14"></path>
          </svg>
          创建自动化
        </button>
      </div>
    </div>

    <div v-if="stats.total > 0" class="metric-cards">
      <div class="metric-card">
        <small>任务总数</small>
        <b>{{ stats.total }}</b>
      </div>
      <div class="metric-card success">
        <small>启用中</small>
        <b>{{ stats.active }}</b>
      </div>
      <div class="metric-card">
        <small>已停用</small>
        <b>{{ stats.inactive }}</b>
      </div>
      <div class="metric-card">
        <small>累计运行</small>
        <b>{{ stats.totalRuns }}</b>
      </div>
      <div class="metric-card">
        <small>成功率</small>
        <b>{{ stats.successRate }}%</b>
      </div>
    </div>

    <AutomationTable
      v-model:status="filterStatus"
      v-model:keyword="keyword"
      :automations="filteredAutomations"
      :loading="loading"
      @filter="loadAutomations"
      @reset="resetFilters"
      @execute="handleExecute"
      @enable="enable"
      @disable="disable"
      @edit="openEditDialog"
      @delete="handleDelete"
    />

    <AutomationDialog
      v-model="showDialog"
      :editing="!!editingAutomation"
      :saving="saving"
      :form="form"
      @submit="handleSave"
    />
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import type { Automation, AutomationCreateRequest } from '@/api/automation'
import { confirmAction, notifySuccess } from '@/utils/feedback'

import AutomationDialog from './components/AutomationDialog.vue'
import AutomationTable from './components/AutomationTable.vue'
import { useAutomationsPage } from './composables/useAutomationsPage'

const showDialog = ref(false)
const {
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
} = useAutomationsPage()

onMounted(loadAutomations)

function openCreateDialog() {
  prepareCreate()
  showDialog.value = true
}

function openEditDialog(automation: Automation) {
  prepareEdit(automation)
  showDialog.value = true
}

async function handleSave(payload: AutomationCreateRequest) {
  const saved = await saveAutomation(payload)
  if (saved) {
    showDialog.value = false
    notifySuccess(editingAutomation.value ? '自动发布任务已更新' : '自动发布任务已创建')
  }
}

async function handleExecute(automation: Automation) {
  const executed = await execute(automation)
  if (executed) {
    notifySuccess('任务已触发执行')
  }
}

async function handleDelete(automation: Automation) {
  const confirmed = await confirmAction(`确定要删除自动化任务「${automation.name}」吗？`, {
    title: '删除自动发布任务',
    confirmButtonText: '删除',
    tone: 'error'
  })
  if (!confirmed) return

  if (await removeAutomation(automation)) {
    notifySuccess('自动发布任务已删除')
  }
}
</script>
