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

      <StateView
        v-if="loadError"
        state="error"
        title="任务列表加载失败"
        :description="loadError"
        action-text="重试"
        @action="loadRuns"
      />

      <div v-if="loading" class="runs-skeleton" aria-busy="true">
        <div v-for="i in 6" :key="i" class="runs-skeleton-row">
          <AppSkeleton variant="text" width="30%" />
          <AppSkeleton variant="text" width="16%" />
          <AppSkeleton variant="text" width="12%" />
          <AppSkeleton variant="text" width="10%" />
        </div>
      </div>

      <EmptyRunState
        v-if="!loading && runs.length === 0 && !loadError"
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
import { useVisibilityRuns } from './composables/useVisibilityRuns'
import StateView from '@/components/common/StateView.vue'
import AppSkeleton from '@/components/common/AppSkeleton.vue'

const router = useRouter()
const showCreate = ref(false)
const {
  runs,
  loading,
  creating,
  startingIds,
  filterStatus,
  errorMessage,
  loadError,
  loadRuns,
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

.runs-skeleton {
  display: flex;
  flex-direction: column;
  gap: 18px;
  padding: 10px 4px;
}

.runs-skeleton-row {
  display: grid;
  grid-template-columns: 1.4fr 0.6fr 0.5fr 0.5fr;
  gap: 16px;
  align-items: center;
}
</style>
