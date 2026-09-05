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
    notifySuccess('建议已采纳，可在 AI 可见度工作台查看后续任务')
    const go = await confirmAction('建议已采纳，是否前往 AI 可见度总览查看监测数据？', {
      title: '采纳建议',
      confirmButtonText: '前往查看'
    })
    if (go) {
      router.push('/workspace/monitoring')
    }
  } catch (error) {
    console.error('采纳建议失败:', error)
    notifyError(error, '采纳建议失败，请稍后重试')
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
  color: #6b5c4a;
}

/* 页面头部（此前缺少全局定义，此处补齐以匹配国风设计体系） */
.page-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 24px;
}
.page-head > div:first-child > span {
  display: inline-block;
  font-size: 12px;
  letter-spacing: 0.18em;
  font-weight: 700;
  color: var(--lq-color-gold);
  margin-bottom: 8px;
}
.page-head h1 {
  font-size: 26px;
  font-weight: 800;
  color: var(--lq-color-text);
  margin: 0 0 6px;
  letter-spacing: -0.01em;
}
.page-head p {
  margin: 0;
  color: var(--lq-color-text-muted);
  font-size: 14px;
  max-width: 680px;
  line-height: 1.6;
}
.page-actions {
  flex-shrink: 0;
}

/* 面板容器 */
.panel {
  background: var(--lq-color-surface);
  border: 1px solid var(--lq-color-border);
  border-radius: var(--lq-radius-lg);
  padding: 22px 24px;
  box-shadow: var(--lq-shadow-sm);
}
.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}
.panel-head h3 {
  margin: 0;
  font-size: 17px;
  font-weight: 700;
  color: var(--lq-color-text);
}
.panel-head p {
  margin: 4px 0 0;
  font-size: 13px;
  color: var(--lq-color-text-muted);
}

/* 按钮（此前缺少全局定义） */
.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  border: 1px solid transparent;
  border-radius: var(--lq-radius-sm);
  padding: 11px 20px;
  font-size: 14px;
  font-weight: 600;
  font-family: var(--lq-font-sans);
  cursor: pointer;
  transition: transform var(--lq-transition-fast), box-shadow var(--lq-transition-base), background var(--lq-transition-fast);
}
.btn-dark,
.btn-primary {
  background: var(--lq-gradient-primary);
  color: #fff;
  box-shadow: var(--lq-shadow-sm);
}
.btn-dark:hover,
.btn-primary:hover {
  transform: translateY(-1px);
  box-shadow: var(--lq-shadow-md);
}
.btn-soft {
  background: var(--lq-color-surface-soft);
  border-color: var(--lq-color-border);
  color: var(--lq-color-text-secondary);
}
.btn-soft:hover {
  border-color: var(--lq-color-border-strong);
}
</style>
