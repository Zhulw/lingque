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
      </div>

      <OptimizerTaskTable
        :tasks="tasks"
        @view="viewTask"
        @delete="handleDelete"
      />

      <div v-if="loading" class="loading" aria-busy="true">
        <AppSkeleton v-for="i in 6" :key="i" type="table-row" :columns="8" :col-widths="['18%','12%','10%','10%','10%','10%','15%','15%']" style="height:52px" />
      </div>
      <EmptyState
        v-else-if="tasks.length === 0"
        variant="empty"
        title="暂无优化任务"
        description="创建第一个 GEO 优化任务，基于 AI 可见度数据自动生成优化建议"
        action-text="新建优化任务"
        @action="showCreateDialog = true"
      />
    </section>

    <OptimizerTaskDrawer
      :task="selectedTask"
      @close="closeTask"
      @adopt="adoptSuggestion"
      @ignore="ignoreSuggestion"
      @to-task="handleToTask"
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
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppSkeleton from '@/components/common/AppSkeleton.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import type { OptimizerSuggestion, OptimizerTask, OptimizerTaskCreateRequest } from '@/api/optimizer'
import { deleteOptimizerTask } from '@/api/optimizer'
import { confirmAction, notifyError, notifySuccess } from '@/utils/feedback'

import CreateOptimizerTaskDialog from './components/CreateOptimizerTaskDialog.vue'
import OptimizerMetricCards from './components/OptimizerMetricCards.vue'
import OptimizerTaskDrawer from './components/OptimizerTaskDrawer.vue'
import OptimizerTaskTable from './components/OptimizerTaskTable.vue'
import { useOptimizerTasks } from './composables/useOptimizerTasks'

const router = useRouter()
const showCreateDialog = ref(false)
const createResetKey = ref(0)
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
  convertToTask,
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

async function handleToTask(suggestion: OptimizerSuggestion) {
  try {
    await convertToTask(suggestion)
    notifySuccess('建议已转为协作任务')
    const go = await confirmAction('已创建协作任务，是否前往团队协作页面查看？', {
      title: '转为任务',
      confirmButtonText: '前往查看'
    })
    if (go) {
      router.push('/workspace/collaboration')
    }
  } catch (error) {
    console.error('建议转为协作任务失败:', error)
    notifyError(error, '转为协作任务失败，请稍后重试')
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
</style>
