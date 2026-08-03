<template>
  <div>
    <div class="page-head">
      <div>
        <span>VISIBILITY RUNS</span>
        <h1>检测任务</h1>
        <p>创建多模型 AI 可见度检测任务，并查看任务进度。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-soft" type="button" @click="loadRuns">刷新</button>
        <button class="btn btn-dark" type="button" @click="showCreate = true">新建检测任务</button>
      </div>
    </div>

    <RunStatCards
      v-if="!loading && runs.length > 0"
      :runs="runs"
    />

    <VisibilityFilterBar
      v-model:time-range="timeRange"
      v-model:brand-name="brandName"
      v-model:provider="provider"
      @search="loadRuns"
      @reset="resetFilters"
    />

    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>任务列表</h3>
          <p>当前已支持 DeepSeek、豆包、通义千问；Kimi、百度、混元先保留待配置。</p>
        </div>
        <RunStatusTabs
          v-model="filterStatus"
          @change="loadRuns"
        />
      </div>

      <RunListTable
        :runs="runs"
        :starting-ids="startingIds"
        @detail="goDetail"
        @start="startRun"
        @delete="handleDelete"
      />

      <div v-if="loading" class="empty">加载中...</div>
      <EmptyRunState
        v-if="!loading && runs.length === 0"
        @create="showCreate = true"
      />
    </section>

    <CreateRunDialog
      v-model="showCreate"
      :creating="creating"
      :error-message="errorMessage"
      @submit="createRun"
    />
  </div>
</template>

<script setup lang="ts">
import { onMounted,ref } from 'vue'
import { useRouter } from 'vue-router'
import type { VisibilityRun } from '@/api/visibility'
import { deleteVisibilityRun } from '@/api/visibility'
import { confirmAction, notifyError, notifySuccess } from '@/utils/feedback'

import RunListTable from './components/runs/RunListTable.vue'
import RunStatusTabs from './components/runs/RunStatusTabs.vue'
import EmptyRunState from './components/runs/EmptyRunState.vue'
import RunStatCards from './components/runs/RunStatCards.vue'
import CreateRunDialog from './components/runs/CreateRunDialog.vue'
import VisibilityFilterBar from './components/shared/VisibilityFilterBar.vue'
import { useVisibilityRuns } from './composables/useVisibilityRuns'

const router = useRouter()
const showCreate = ref(false)
const {
  runs,
  loading,
  creating,
  startingIds,
  filterStatus,
  errorMessage,
  timeRange,
  brandName,
  provider,
  loadRuns,
  resetFilters,
  createRun: submitCreateRun,
  startRun
} = useVisibilityRuns()

type CreateRunPayload = Parameters<typeof submitCreateRun>[0]

onMounted(loadRuns)

async function createRun(payload: CreateRunPayload) {
  const run = await submitCreateRun(payload)
  if (!run) return

  showCreate.value = false
  router.push(`/workspace/monitoring/runs/${run.id}`)
}

function goDetail(id: string) {
  router.push(`/workspace/monitoring/runs/${id}`)
}

async function handleDelete(run: VisibilityRun) {
  const confirmed = await confirmAction(
    `确定要删除检测任务「${run.name}」吗？删除后无法恢复。`,
    { title: '删除检测任务', confirmButtonText: '删除', tone: 'error' }
  )
  if (!confirmed) return

  try {
    await deleteVisibilityRun(run.id)
    await loadRuns()
    notifySuccess('检测任务已删除')
  } catch (error) {
    console.error('删除检测任务失败:', error)
    notifyError(error, '删除检测任务失败，请稍后重试')
  }
}
</script>

<style scoped>
.select,
.form-grid input,
.prompt-area textarea {
  border: 1px solid var(--line);
  border-radius: 10px;
  padding: 10px 12px;
  font: inherit;
  background: #fff;
  color: var(--ink);
}

.empty {
  padding: 24px;
  text-align: center;
  color: var(--muted);
}
</style>
