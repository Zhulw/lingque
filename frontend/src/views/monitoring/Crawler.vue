<template>
  <div class="crawler-page">
    <header class="crawler-page__head">
      <div>
        <span class="eyebrow">
          <i class="pulse-dot"></i>
          AI INDEXING & SOURCE TRACEABILITY
        </span>
        <h1>AI 收录与信源溯源</h1>
        <p>
          主动向各大主流大模型（DeepSeek、Kimi、豆包、通义千问等）发起检索，实时记录品牌收录、顺位及引用来源，定位 GEO 优化突破口。
        </p>
      </div>

      <div class="crawler-page__actions">
        <span v-if="hasRunningTasks" class="running-indicator">
          <span class="pulse-circle" />
          ⚡ 正在后台多模型抓取中（实时刷新...）
        </span>

        <button
          class="btn-top btn-top--soft"
          type="button"
          :disabled="loading"
          @click="loadTasks(false)"
        >
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M23 4v6h-6M1 20v-6h6M3.51 9a9 9 0 0 1 14.85-3.36L23 10M20.49 15A9 9 0 0 1 5.64 18.36L1 14"/></svg>
          刷新
        </button>

        <button
          class="btn-top btn-top--primary"
          type="button"
          @click="showCreate = true"
        >
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>
          新建收录任务
        </button>
      </div>
    </header>

    <!-- 顶部 4 大指标卡 -->
    <CrawlerMetricCards
      :total-tasks="metrics.totalTasks"
      :total-indexed="metrics.totalIndexed"
      :total-not-indexed="metrics.totalNotIndexed"
      :avg-coverage="metrics.avgCoverage"
    />

    <!-- 收录任务列表卡片 -->
    <section class="task-table-section">
      <div class="section-title-bar">
        <div>
          <h3>收录检测任务清单</h3>
          <small>点击「查看」查看多模型回答详情与提及次数，点击「报告」查看索引引用与建议</small>
        </div>
      </div>

      <div v-if="loading && tasks.length === 0" class="loading-state">
        <span>正在加载收录检测数据...</span>
      </div>

      <CrawlerTaskTable
        v-else
        :tasks="tasks"
        @view="handleView"
        @report="goReport"
        @delete="handleDelete"
      />
    </section>

    <!-- 任务结果详情抽屉 -->
    <CrawlerTaskDrawer
      :task="selectedTask"
      :results="drawerResults"
      :loading="drawerLoading"
      @close="closeDrawer"
      @export="handleExport"
    />

    <!-- 创建任务弹窗 -->
    <CreateCrawlerTaskDialog
      v-model="showCreate"
      :creating="creating"
      :error-message="errorMessage"
      :reset-key="dialogResetKey"
      @submit="handleCreate"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  createCrawlerTask,
  deleteCrawlerTask,
  getCrawlerResults,
  getCrawlerTasks,
  exportCrawlerResults,
  type CrawlerResult,
  type CrawlerTask
} from '@/api/crawler'
import { confirmAction, notifyError, notifySuccess } from '@/utils/feedback'

import CrawlerMetricCards from './components/crawler/CrawlerMetricCards.vue'
import CrawlerTaskTable from './components/crawler/CrawlerTaskTable.vue'
import CreateCrawlerTaskDialog from './components/crawler/CreateCrawlerTaskDialog.vue'
import CrawlerTaskDrawer from './components/crawler/CrawlerTaskDrawer.vue'

const router = useRouter()
const tasks = ref<CrawlerTask[]>([])
const loading = ref(false)
const showCreate = ref(false)
const creating = ref(false)
const errorMessage = ref('')
const dialogResetKey = ref(0)

// 抽屉详情状态
const selectedTask = ref<CrawlerTask | null>(null)
const drawerResults = ref<CrawlerResult[]>([])
const drawerLoading = ref(false)

// 自动轮询控制
let pollTimer: ReturnType<typeof setInterval> | null = null

const hasRunningTasks = computed(() =>
  tasks.value.some((t) => t.status === 'RUNNING' || t.status === 'PENDING')
)

const metrics = computed(() => {
  const total = tasks.value.length
  if (!total) {
    return { totalTasks: 0, totalIndexed: 0, totalNotIndexed: 0, avgCoverage: '0.0' }
  }
  const totalIndexed = tasks.value.reduce((sum, t) => sum + (t.indexedCount || 0), 0)
  const totalNotIndexed = tasks.value.reduce((sum, t) => sum + (t.notIndexedCount || 0), 0)
  const avgCoverage = tasks.value.reduce((sum, t) => sum + (t.coverageRate || 0), 0) / total
  return {
    totalTasks: total,
    totalIndexed,
    totalNotIndexed,
    avgCoverage: avgCoverage.toFixed(1)
  }
})

async function loadTasks(silent = false) {
  if (!silent) loading.value = true
  try {
    const page = await getCrawlerTasks()
    tasks.value = page.records ?? []
    checkAndSchedulePolling()
  } catch (error) {
    if (!silent) {
      console.error('加载收录任务失败:', error)
      notifyError(error, '加载收录任务失败')
    }
  } finally {
    if (!silent) loading.value = false
  }
}

function checkAndSchedulePolling() {
  if (hasRunningTasks.value) {
    if (!pollTimer) {
      pollTimer = setInterval(() => {
        loadTasks(true)
      }, 2500)
    }
  } else {
    stopPolling()
  }
}

function stopPolling() {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
}

async function handleView(task: CrawlerTask) {
  selectedTask.value = task
  drawerLoading.value = true
  drawerResults.value = []
  try {
    drawerResults.value = await getCrawlerResults(task.id)
  } catch (error) {
    console.error('获取抓取结果详情失败:', error)
    notifyError(error, '获取抓取结果详情失败')
  } finally {
    drawerLoading.value = false
  }
}

function closeDrawer() {
  selectedTask.value = null
  drawerResults.value = []
}

async function handleExport(taskId: number) {
  try {
    const results = await exportCrawlerResults(taskId)
    if (!results || results.length === 0) {
      notifyError(null, '暂无导出数据')
      return
    }
    const headers = ['ID,模型,问题,是否收录,提及次数,顺位,状态,创建时间']
    const rows = results.map((r) =>
      [
        r.id,
        `"${r.provider || ''}"`,
        `"${(r.question || '').replace(/"/g, '""')}"`,
        r.brandMentioned ? '已收录' : '未收录',
        r.mentionCount || 0,
        r.rankPosition || '-',
        r.status || '',
        `"${r.createdAt || ''}"`
      ].join(',')
    )
    const blob = new Blob(['﻿' + headers.concat(rows).join('\n')], {
      type: 'text/csv;charset=utf-8;'
    })
    const link = document.createElement('a')
    link.href = URL.createObjectURL(blob)
    link.download = `收录检测结果_${taskId}_${Date.now()}.csv`
    link.click()
    URL.revokeObjectURL(link.href)
    notifySuccess('导出成功')
  } catch (error) {
    notifyError(error, '导出失败')
  }
}

async function handleCreate(payload: unknown) {
  creating.value = true
  errorMessage.value = ''
  try {
    const created = await createCrawlerTask(payload as Parameters<typeof createCrawlerTask>[0])
    notifySuccess('收录检测任务已创建，正在执行后台多模型抓取...')
    showCreate.value = false
    await loadTasks()
    checkAndSchedulePolling()
  } catch (error) {
    errorMessage.value = (error as Error)?.message || '创建失败'
  } finally {
    creating.value = false
  }
}

async function handleDelete(task: CrawlerTask) {
  const confirmed = await confirmAction(
    `确定要删除收录任务「${task.name}」吗？删除后无法恢复。`,
    { title: '删除收录任务', confirmButtonText: '删除', tone: 'error' }
  )
  if (!confirmed) return
  try {
    await deleteCrawlerTask(task.id)
    notifySuccess('收录任务已删除')
    if (selectedTask.value?.id === task.id) {
      closeDrawer()
    }
    await loadTasks()
  } catch (error) {
    notifyError(error, '删除收录任务失败')
  }
}

function goReport(task: CrawlerTask) {
  router.push({
    path: `/workspace/crawler/report/${task.id}`,
    query: { taskId: String(task.id) }
  })
}

onMounted(() => {
  loadTasks()
})

onUnmounted(() => {
  stopPolling()
})
</script>

<style scoped>
.crawler-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
  max-width: 1480px;
  margin: 0 auto;
}

.crawler-page__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 24px;
}

.eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #be123c;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.1em;
}

.pulse-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #16a34a;
  box-shadow: 0 0 8px #16a34a;
}

.crawler-page__head h1 {
  margin: 6px 0 6px;
  font-size: 24px;
  font-weight: 800;
  color: #2a1a12;
  letter-spacing: -0.01em;
}

.crawler-page__head p {
  margin: 0;
  color: #5d736f;
  font-size: 13px;
  line-height: 1.6;
  max-width: 680px;
}

.crawler-page__actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.running-indicator {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border-radius: 999px;
  background: #f0fdfa;
  color: #be123c;
  font-size: 12px;
  font-weight: 700;
  border: 1px solid rgba(14, 124, 107, 0.25);
}

.pulse-circle {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #16a34a;
  box-shadow: 0 0 0 0 rgba(194, 142, 32, 0.7);
  animation: pulse-ring 1.5s infinite;
}

@keyframes pulse-ring {
  0% { box-shadow: 0 0 0 0 rgba(194, 142, 32, 0.7); }
  70% { box-shadow: 0 0 0 6px rgba(194, 142, 32, 0); }
  100% { box-shadow: 0 0 0 0 rgba(194, 142, 32, 0); }
}

.btn-top {
  padding: 9px 16px;
  border-radius: 10px;
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  transition: all 0.2s ease;
}

.btn-top--soft {
  border: 1px solid var(--lq-color-border);
  background: #fff;
  color: #be123c;
}
.btn-top--soft:hover { background: #f0fdfa; }

.btn-top--primary {
  border: 1px solid #be123c;
  background: linear-gradient(135deg, #be123c 0%, #064e43 100%);
  color: #fff;
  box-shadow: 0 4px 12px rgba(14, 124, 107, 0.3);
}
.btn-top--primary:hover {
  background: linear-gradient(135deg, #064e43 0%, #043d34 100%);
  transform: translateY(-1px);
}

.task-table-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.section-title-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.section-title-bar h3 {
  margin: 0 0 4px;
  font-size: 16px;
  font-weight: 800;
  color: #2a1a12;
}

.section-title-bar small {
  color: #5d736f;
  font-size: 12px;
}

.loading-state {
  padding: 40px;
  text-align: center;
  color: #5d736f;
  background: #fff;
  border-radius: 16px;
  border: 1px solid var(--lq-color-border);
}
</style>
