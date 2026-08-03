<template>
  <div>
    <div class="page-head">
      <div>
        <span>AI CRAWLER</span>
        <h1>AI 收录检测</h1>
        <p>向多个 AI 搜索引擎发送品牌相关问题，检测品牌是否被 AI 收录及在回答中的出现情况。</p>
      </div>
      <div class="page-actions" style="display: flex; align-items: center; gap: 12px;">
        <div class="auto-monitoring-tag">
          <span class="status-dot"></span>
          <span>多模型检测与回测闭环</span>
        </div>
        <button class="btn btn-dark" type="button" @click="showCreateDialog = true">
          新建抓取任务
        </button>
      </div>
    </div>

    <div v-if="errorMessage" class="form-error global-error">{{ errorMessage }}</div>

    <!-- 进行中的任务进度 -->
    <div v-if="creating || (selectedTask && (selectedTask.status === 'RUNNING' || selectedTask.status === 'PENDING'))" class="progress-card">
      <div class="progress-card-header">
        <div class="progress-card-title">
          <span class="progress-spinner" />
          <span class="progress-stage">{{ stageLabel(progressStage || selectedTask?.progressStage || 'pending') }}</span>
        </div>
        <span class="progress-percent">{{ progress }}%</span>
      </div>
      <div v-if="selectedTask" class="progress-task-name">
        任务「{{ selectedTask.name }}」 · 品牌：{{ selectedTask.brandName }}
      </div>
      <div class="progress-track">
        <div class="progress-fill" :style="{ width: `${progress}%` }">
          <div class="progress-stripes" />
        </div>
      </div>
      <div class="progress-detail">
        <p v-if="progressMessage" class="progress-message">{{ progressMessage }}</p>
        <p v-else-if="selectedTask" class="progress-message">
          已完成 {{ selectedTask.completedQueries || 0 }} / {{ selectedTask.totalQueries }} 次查询
        </p>
        <span v-if="selectedTask" class="progress-query-badge">
          {{ selectedTask.completedQueries || 0 }} / {{ selectedTask.totalQueries }}
        </span>
      </div>
    </div>

    <CrawlerMetricCards
      v-if="tasks.length > 0"
      :total-tasks="tasks.length"
      :total-indexed="totalIndexed"
      :total-not-indexed="totalNotIndexed"
      :avg-coverage="avgCoverage"
    />

    <MeasurementCoveragePanel :tasks="tasks" :avg-coverage="avgCoverage" />

    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>抓取任务列表</h3>
          <p>点击「查看」可查看每个问题的 AI 回答和品牌收录详情。</p>
        </div>
      </div>

      <CrawlerTaskTable
        :tasks="tasks"
        @view="viewTask"
        @report="(task: any) => { showReport = true; loadReport(task.id) }"
        @delete="handleDelete"
      />

      <div v-if="loading" class="loading">加载中...</div>
      <div v-if="!loading && tasks.length === 0" class="empty">暂无抓取任务，点击右上角创建</div>
    </section>

    <CrawlerTaskDrawer
      :task="selectedTask"
      :results="results"
      :loading="resultsLoading"
      @close="closeTask"
      @export="handleExport"
    />

    <CreateCrawlerTaskDialog
      v-model="showCreateDialog"
      :creating="creating"
      :error-message="createError"
      :reset-key="createResetKey"
      @submit="handleCreate"
    />

    <CrawlerReportDetail 
      v-model:visible="showReport" 
      :report="reportData" 
      :loading="reportLoading"
      :error="reportError"
    />
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import type { CrawlerResult, CrawlerTaskCreateRequest } from '@/api/crawler'
import { deleteCrawlerTask, getReport } from '@/api/crawler'
import { confirmAction, notifyError, notifySuccess } from '@/utils/feedback'

import CrawlerMetricCards from './components/CrawlerMetricCards.vue'
import CrawlerReportDetail from './components/CrawlerReportDetail.vue'
import CrawlerTaskDrawer from './components/CrawlerTaskDrawer.vue'
import CrawlerTaskTable from './components/CrawlerTaskTable.vue'
import CreateCrawlerTaskDialog from './components/CreateCrawlerTaskDialog.vue'
import MeasurementCoveragePanel from './components/MeasurementCoveragePanel.vue'
import { useCrawlerTasks } from './composables/useCrawlerTasks'
import type { CrawlerReportSummary } from './types/CrawlerReportTypes'

const showCreateDialog = ref(false)
const createResetKey = ref(0)
const showReport = ref(false)
const reportData = ref<CrawlerReportSummary | null>(null)
const reportLoading = ref(false)
const reportError = ref('')
const deleting = ref(false)

const {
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
} = useCrawlerTasks()

onMounted(loadTasks)
onBeforeUnmount(() => stopTracking())

async function handleCreate(payload: CrawlerTaskCreateRequest) {
  const task = await createTask(payload)
  if (!task) return

  showCreateDialog.value = false
  createResetKey.value += 1
}

async function handleExport(taskId: number) {
  const rows = await exportResults(taskId)
  downloadCsv(rows)
}

function downloadCsv(rows: CrawlerResult[]) {
  if (rows.length === 0) return
  const headers = ['provider', 'question', 'brandMentioned', 'mentionCount', 'answerLength', 'status', 'answer']
  const escape = (v: string | number | boolean | null) => {
    const s = v == null ? '' : String(v).replace(/"/g, '""')
    return `"${s}"`
  }
  const lines = rows.map((r) =>
    [r.provider, r.question, r.brandMentioned, r.mentionCount, r.answerLength, r.status, r.answer]
      .map(escape)
      .join(',')
  )
  const csv = [headers.join(','), ...lines].join('\n')
  const blob = new Blob(['\uFEFF' + csv], { type: 'text/csv;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `crawler-results-${Date.now()}.csv`
  a.click()
  URL.revokeObjectURL(url)
}

async function loadReport(taskId: number) {
  reportLoading.value = true
  reportError.value = ''
  reportData.value = null
  try {
    const report = await getReport(taskId)
    reportData.value = report
  } catch (error: any) {
    console.error('加载报告失败:', error)
    reportError.value = error?.response?.data?.message || '加载报告失败，请稍后重试'
  } finally {
    reportLoading.value = false
  }
}

async function handleDelete(task: any) {
  if (deleting.value) return
  const confirmed = await confirmAction(
    `确定要删除任务「${task.name}」吗？删除后无法恢复。`,
    { title: '删除收录检测任务', confirmButtonText: '删除', tone: 'error' }
  )
  if (!confirmed) return

  try {
    deleting.value = true
    stopTracking(task.id)
    await deleteCrawlerTask(task.id)
    notifySuccess('收录检测任务已删除')
    await loadTasks()
  } catch (error: any) {
    console.error('删除任务失败:', error)
    notifyError(error, '删除收录检测任务失败，请稍后重试')
  } finally {
    deleting.value = false
  }
}
</script>

<style scoped>
.global-error {
  margin-bottom: 16px;
}

.form-error {
  padding: 10px 12px;
  border-radius: 10px;
  background: #fef2f2;
  color: #dc2626;
  font-size: 13px;
}

.progress-card {
  margin-bottom: 18px;
  padding: 18px 20px;
  border: 1px solid #c7dbfe;
  border-radius: 16px;
  background: linear-gradient(135deg, #f8fbff, #eef5ff);
  box-shadow: 0 2px 12px rgba(37, 99, 235, 0.08);
}

.progress-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.progress-card-title {
  display: flex;
  align-items: center;
  gap: 8px;
}

.progress-spinner {
  display: inline-block;
  width: 14px;
  height: 14px;
  border: 2px solid #bfdbfe;
  border-top-color: #2563eb;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.progress-stage {
  font-weight: 700;
  color: #1e40af;
  font-size: 15px;
}

.progress-task-name {
  font-size: 13px;
  color: #64748b;
  margin-bottom: 12px;
}

.progress-percent {
  font-size: 18px;
  color: #2563eb;
  font-weight: 800;
}

.progress-track {
  height: 12px;
  border-radius: 999px;
  background: #dbeafe;
  overflow: hidden;
  position: relative;
}

.progress-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #3b82f6, #2563eb);
  transition: width 0.5s ease;
  position: relative;
  overflow: hidden;
}

.progress-stripes {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-image: linear-gradient(
    45deg,
    rgba(255, 255, 255, 0.2) 25%,
    transparent 25%,
    transparent 50%,
    rgba(255, 255, 255, 0.2) 50%,
    rgba(255, 255, 255, 0.2) 75%,
    transparent 75%,
    transparent
  );
  background-size: 20px 20px;
  animation: stripe-move 1s linear infinite;
}

@keyframes stripe-move {
  from { background-position: 0 0; }
  to { background-position: 20px 0; }
}

.progress-detail {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 10px;
}

.progress-message {
  margin: 0;
  font-size: 13px;
  color: #4b5563;
}

.progress-query-badge {
  flex-shrink: 0;
  padding: 2px 10px;
  border-radius: 999px;
  background: #dbeafe;
  color: #2563eb;
  font-size: 12px;
  font-weight: 700;
}

.loading,
.empty {
  padding: 24px;
  text-align: center;
  color: #6d7f7b;
}

.auto-monitoring-tag {
  display: flex;
  align-items: center;
  gap: 6px;
  background: #f0fdf4;
  border: 1px solid #bbf7d0;
  color: #166534;
  padding: 6px 12px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 500;
}

.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #22c55e;
  box-shadow: 0 0 0 2px rgba(34, 197, 94, 0.2);
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0% { transform: scale(0.95); box-shadow: 0 0 0 0 rgba(34, 197, 94, 0.7); }
  70% { transform: scale(1); box-shadow: 0 0 0 6px rgba(34, 197, 94, 0); }
  100% { transform: scale(0.95); box-shadow: 0 0 0 0 rgba(34, 197, 94, 0); }
}
</style>
