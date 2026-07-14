<template>
  <div>
    <div class="page-head">
      <div>
        <span>AI CRAWLER</span>
        <h1>AI 收录抓取</h1>
        <p>向多个 AI 搜索引擎发送品牌相关问题，检测品牌是否被 AI 收录及在回答中的出现情况。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-dark" type="button" @click="showCreateDialog = true">
          新建抓取任务
        </button>
      </div>
    </div>

    <div v-if="errorMessage" class="form-error global-error">{{ errorMessage }}</div>

    <!-- 进行中的任务进度 -->
    <div v-if="creating || (selectedTask && selectedTask.status === 'RUNNING')" class="progress-card">
      <div class="progress-head">
        <span class="progress-stage">{{ stageLabel(progressStage || selectedTask?.progressStage || 'pending') }}</span>
        <span class="progress-percent">{{ progress }}%</span>
      </div>
      <div class="progress-track">
        <div class="progress-fill" :style="{ width: `${progress}%` }" />
      </div>
      <p v-if="progressMessage" class="progress-message">{{ progressMessage }}</p>
      <p v-else-if="selectedTask" class="progress-message">
        任务「{{ selectedTask.name }}」正在执行，已完成 {{ selectedTask.completedQueries || 0 }} / {{ selectedTask.totalQueries }} 次查询
      </p>
    </div>

    <CrawlerMetricCards
      v-if="tasks.length > 0"
      :total-tasks="tasks.length"
      :total-indexed="totalIndexed"
      :total-not-indexed="totalNotIndexed"
      :avg-coverage="avgCoverage"
    />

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
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import type { CrawlerResult, CrawlerTaskCreateRequest } from '@/api/crawler'

import CrawlerMetricCards from './components/CrawlerMetricCards.vue'
import CrawlerTaskDrawer from './components/CrawlerTaskDrawer.vue'
import CrawlerTaskTable from './components/CrawlerTaskTable.vue'
import CreateCrawlerTaskDialog from './components/CreateCrawlerTaskDialog.vue'
import { useCrawlerTasks } from './composables/useCrawlerTasks'

const showCreateDialog = ref(false)
const createResetKey = ref(0)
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
onBeforeUnmount(stopTracking)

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
  padding: 16px 18px;
  border: 1px solid #dbeafe;
  border-radius: 16px;
  background: #f8fbff;
}

.progress-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.progress-stage {
  font-weight: 700;
  color: #1e40af;
}

.progress-percent {
  font-size: 14px;
  color: #3b82f6;
  font-weight: 800;
}

.progress-track {
  height: 10px;
  border-radius: 999px;
  background: #dbeafe;
  overflow: hidden;
}

.progress-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #3b82f6, #2563eb);
  transition: width 0.4s ease;
}

.progress-message {
  margin: 10px 0 0;
  font-size: 13px;
  color: #4b5563;
}

.loading,
.empty {
  padding: 24px;
  text-align: center;
  color: #6d7f7b;
}
</style>
