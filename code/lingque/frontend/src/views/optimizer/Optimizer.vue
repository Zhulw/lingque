<template>
  <div>
    <div class="page-head">
      <div>
        <span>GEO OPTIMIZER</span>
        <h1>自动优化引擎</h1>
        <p>基于 AI 可见度数据和品牌画像，自动生成针对性的 GEO 优化建议和行动方案。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-dark" type="button" @click="showCreateDialog = true">
          新建优化任务
        </button>
      </div>
    </div>

    <div v-if="errorMessage" class="form-error global-error">{{ errorMessage }}</div>

    <OptimizerMetricCards
      v-if="tasks.length > 0"
      :total-tasks="tasks.length"
      :avg-score="avgScore"
      :total-high-priority="totalHighPriority"
      :total-adopted="totalAdopted"
    />

    <!-- 任务列表 -->
    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>优化任务列表</h3>
          <p>查看所有自动优化任务的执行结果和建议详情。</p>
        </div>
        <div class="task-filter">
          <input
            v-model="keyword"
            placeholder="搜索任务名称 / 品牌"
            @keyup.enter="loadTasks"
          />
          <select v-model="filterStatus" @change="loadTasks">
            <option value="">全部状态</option>
            <option value="PENDING">待执行</option>
            <option value="RUNNING">执行中</option>
            <option value="COMPLETED">已完成</option>
            <option value="FAILED">失败</option>
          </select>
        </div>
      </div>

      <OptimizerTaskTable
        :tasks="filteredTasks"
        @view="viewTask"
        @delete="handleDelete"
      />

      <div v-if="loading" class="loading">加载中...</div>
      <div v-if="!loading && filteredTasks.length === 0" class="empty">当前筛选下暂无优化任务</div>
    </section>

    <OptimizerTaskDrawer
      :task="selectedTask"
      @close="closeTask"
      @adopt="adoptSuggestion"
      @ignore="ignoreSuggestion"
    />

    <CreateOptimizerTaskDialog
      v-model="showCreateDialog"
      :creating="creating"
      :error-message="createError"
      :reset-key="createResetKey"
      @submit="handleCreate"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import type { OptimizerTask, OptimizerTaskCreateRequest } from '@/api/optimizer'
import { deleteOptimizerTask } from '@/api/optimizer'
import { confirmAction, notifyError, notifySuccess } from '@/utils/feedback'

import CreateOptimizerTaskDialog from './components/CreateOptimizerTaskDialog.vue'
import OptimizerMetricCards from './components/OptimizerMetricCards.vue'
import OptimizerTaskDrawer from './components/OptimizerTaskDrawer.vue'
import OptimizerTaskTable from './components/OptimizerTaskTable.vue'
import { useOptimizerTasks } from './composables/useOptimizerTasks'

const showCreateDialog = ref(false)
const createResetKey = ref(0)
const keyword = ref('')
const filterStatus = ref('')
const filteredTasks = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  return tasks.value.filter((task) => {
    const matchesKeyword = !kw || task.name.toLowerCase().includes(kw) || (task.brandName || '').toLowerCase().includes(kw)
    const matchesStatus = !filterStatus.value || task.status === filterStatus.value
    return matchesKeyword && matchesStatus
  })
})
const {
  tasks,
  loading,
  errorMessage,
  creating,
  createError,
  selectedTask,
  avgScore,
  totalHighPriority,
  totalAdopted,
  loadTasks,
  createTask,
  adoptSuggestion,
  ignoreSuggestion,
  viewTask,
  closeTask
} = useOptimizerTasks()

onMounted(loadTasks)

async function handleCreate(payload: OptimizerTaskCreateRequest) {
  const task = await createTask(payload)
  if (!task) return

  showCreateDialog.value = false
  createResetKey.value += 1
}

async function handleDelete(task: OptimizerTask) {
  const confirmed = await confirmAction(
    `确定要删除优化任务「${task.name}」吗？删除后无法恢复。`,
    { title: '删除优化任务', confirmButtonText: '删除', tone: 'error' }
  )
  if (!confirmed) return

  try {
    await deleteOptimizerTask(task.id)
    await loadTasks()
    notifySuccess('优化任务已删除')
  } catch (error) {
    console.error('删除优化任务失败:', error)
    notifyError(error, '删除优化任务失败，请稍后重试')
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

.loading,
.empty {
  padding: 24px;
  text-align: center;
  color: #6d7f7b;
}

.task-filter {
  display: flex;
  gap: 8px;
}

.task-filter input,
.task-filter select {
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  padding: 8px 12px;
  font-size: 13px;
  background: #fff;
  color: #334155;
}
</style>
