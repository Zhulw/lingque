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
import { onMounted, ref } from 'vue'
import type { CrawlerTaskCreateRequest } from '@/api/crawler'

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
  totalIndexed,
  totalNotIndexed,
  avgCoverage,
  loadTasks,
  createTask,
  viewTask,
  closeTask
} = useCrawlerTasks()

onMounted(loadTasks)

async function handleCreate(payload: CrawlerTaskCreateRequest) {
  const task = await createTask(payload)
  if (!task) return

  showCreateDialog.value = false
  createResetKey.value += 1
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

.loading,
.empty {
  padding: 24px;
  text-align: center;
  color: #6d7f7b;
}
</style>
