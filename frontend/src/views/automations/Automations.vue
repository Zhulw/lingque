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

    <div class="auto-stats">
      <div class="stat-card stat-primary">
        <span>自动化任务</span>
        <b>{{ stats.total }}</b>
        <small>已配置的自动化任务总数</small>
      </div>
      <div class="stat-card stat-success">
        <span>运行中</span>
        <b>{{ stats.active }}</b>
        <small>当前启用的任务</small>
      </div>
      <div class="stat-card">
        <span>已停用</span>
        <b>{{ stats.inactive }}</b>
        <small>暂停中的任务</small>
      </div>
      <div class="stat-card">
        <span>累计执行</span>
        <b>{{ stats.totalRuns }}</b>
        <small>全部任务累计运行次数</small>
      </div>
      <div class="stat-card">
        <span>平均成功率</span>
        <b>{{ stats.successRate }}%</b>
        <small>成功执行 / 总执行</small>
      </div>
    </div>

    <AutomationTable
      v-model:status="filterStatus"
      :automations="automations"
      :loading="loading"
      @filter="loadAutomations"
      @history="openHistory"
      @execute="handleExecute"
      @enable="enable"
      @disable="disable"
      @edit="openEditDialog"
      @delete="handleDelete"
      @create="openCreateDialog"
    />

    <AutomationDialog
      v-model="showDialog"
      :editing="!!editingAutomation"
      :saving="saving"
      :form="form"
      @submit="handleSave"
    />

    <AutomationRunHistoryDrawer
      :visible="showHistory"
      :automation="historyAutomation"
      @close="closeHistory"
    />
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import type { Automation, AutomationCreateRequest } from '@/api/automation'
import { confirmAction, notifySuccess } from '@/utils/feedback'

import AutomationDialog from './components/AutomationDialog.vue'
import AutomationRunHistoryDrawer from './components/AutomationRunHistoryDrawer.vue'
import AutomationTable from './components/AutomationTable.vue'
import { useAutomationsPage } from './composables/useAutomationsPage'

const showDialog = ref(false)
const showHistory = ref(false)
const historyAutomation = ref<Automation | null>(null)
const {
  automations,
  loading,
  filterStatus,
  editingAutomation,
  saving,
  form,
  stats,
  loadAutomations,
  prepareCreate,
  prepareEdit,
  saveAutomation,
  execute,
  enable,
  disable,
  removeAutomation
} = useAutomationsPage()

function openHistory(automation: Automation) {
  historyAutomation.value = automation
  showHistory.value = true
}

function closeHistory() {
  showHistory.value = false
  historyAutomation.value = null
}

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

<style scoped>
.auto-stats {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 14px;
  margin-bottom: 20px;
}
@media (max-width: 1200px) {
  .auto-stats { grid-template-columns: repeat(3, 1fr); }
}
@media (max-width: 640px) {
  .auto-stats { grid-template-columns: repeat(2, 1fr); }
}
.stat-card {
  padding: 16px 18px;
  border-radius: 16px;
  background: #fff;
  border: 1px solid #e7ebe7;
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.04);
}
.stat-card span {
  display: block;
  font-size: 12px;
  color: #64748b;
  font-weight: 700;
  margin-bottom: 6px;
}
.stat-card b {
  display: block;
  font-size: 30px;
  line-height: 1.1;
  color: #0f172a;
}
.stat-card small {
  display: block;
  margin-top: 4px;
  font-size: 11px;
  color: #94a3b8;
}
.stat-card.stat-primary { border-color: #c7d2fe; background: linear-gradient(135deg, #eef2ff, #fff); }
.stat-card.stat-success { border-color: #a7f3d0; background: linear-gradient(135deg, #ecfdf5, #fff); }
</style>
