<template>
  <div class="crawler-page">
    <header class="crawler-page__head">
      <div>
        <span>AI INDEXING DETECTION</span>
        <h1>AI 收录检测</h1>
        <p>主动向 AI 引擎发送核心问题，记录品牌被收录与未被收录的情况，识别 AI 引用来源。</p>
      </div>
      <div class="crawler-page__actions">
        <button class="crawler-page__btn crawler-page__btn--soft" type="button" :disabled="loading" @click="loadTasks">
          刷新
        </button>
        <button class="crawler-page__btn crawler-page__btn--dark" type="button" :disabled="creating" @click="showCreate = true">
          新建收录任务
        </button>
      </div>
    </header>

    <CrawlerMetricCards
      v-if="!loading && tasks.length > 0"
      :total-tasks="metrics.totalTasks"
      :total-indexed="metrics.totalIndexed"
      :total-not-indexed="metrics.totalNotIndexed"
      :avg-coverage="metrics.avgCoverage"
    />

    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>收录任务列表</h3>
          <p>点击「查看报告」可以查看每个任务的具体引用与建议。</p>
        </div>
      </div>

      <CrawlerTaskTable
        :tasks="tasks"
        @view-report="goReport"
        @delete="handleDelete"
      />

      <div v-if="loading" class="loading">加载中...</div>

      <div v-else-if="tasks.length === 0" class="empty">
        <p>暂无收录任务。点击右上角创建第一个收录检测任务。</p>
      </div>
    </section>

    <CreateCrawlerTaskDialog
      v-model="showCreate"
      :creating="creating"
      :error-message="errorMessage"
      @submit="handleCreate"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  createCrawlerTask,
  deleteCrawlerTask,
  getCrawlerTasks,
  type CrawlerTask
} from '@/api/crawler'
import { confirmAction, notifyError, notifySuccess } from '@/utils/feedback'

import CrawlerMetricCards from './components/crawler/CrawlerMetricCards.vue'
import CrawlerTaskTable from './components/crawler/CrawlerTaskTable.vue'
import CreateCrawlerTaskDialog from './components/crawler/CreateCrawlerTaskDialog.vue'

const router = useRouter()
const tasks = ref<CrawlerTask[]>([])
const loading = ref(false)
const showCreate = ref(false)
const creating = ref(false)
const errorMessage = ref('')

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

async function loadTasks() {
  loading.value = true
  try {
    tasks.value = await getCrawlerTasks()
  } catch (error) {
    console.error('加载收录任务失败:', error)
    notifyError(error, '加载收录任务失败')
  } finally {
    loading.value = false
  }
}

async function handleCreate(payload: unknown) {
  creating.value = true
  errorMessage.value = ''
  try {
    const created = await createCrawlerTask(payload as Parameters<typeof createCrawlerTask>[0])
    notifySuccess('收录任务已创建')
    showCreate.value = false
    await loadTasks()
    if (created?.id) {
      router.push(`/workspace/crawler/report/${created.id}`)
    }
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
    await loadTasks()
  } catch (error) {
    notifyError(error, '删除收录任务失败')
  }
}

function goReport(task: CrawlerTask) {
  router.push(`/workspace/crawler/report/${task.id}`)
}

onMounted(loadTasks)
</script>

<style scoped>
.crawler-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.crawler-page__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 24px;
}

.crawler-page__head h1 {
  margin: 6px 0 6px;
  font-size: 24px;
  letter-spacing: -0.01em;
}

.crawler-page__head p {
  margin: 0;
  color: #5d736f;
  font-size: 13px;
  line-height: 1.6;
  max-width: 580px;
}

.crawler-page__head > div:first-child span {
  color: #0e6c5e;
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.12em;
}

.crawler-page__actions {
  display: flex;
  gap: 8px;
}

.crawler-page__btn {
  padding: 9px 14px;
  border-radius: 10px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.crawler-page__btn--soft {
  border: 1px solid rgba(15, 76, 80, 0.16);
  background: #fff;
  color: #0e6c5e;
}

.crawler-page__btn--dark {
  border: 1px solid #0e6c5e;
  background: #0e6c5e;
  color: #fff;
}

.panel {
  border: 1px solid rgba(15, 76, 80, 0.08);
  border-radius: 18px;
  padding: 22px;
  background: #fff;
}

.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  margin-bottom: 14px;
}

.panel-head h3 {
  margin: 0 0 4px;
  font-size: 16px;
}

.panel-head p {
  margin: 0;
  color: #5d736f;
  font-size: 12px;
}

.loading,
.empty {
  padding: 24px;
  text-align: center;
  color: #5d736f;
  font-size: 13px;
}
</style>
