<template>
  <div class="runs-page">
    <header class="runs-head">
      <div>
        <span class="eyebrow">
          <i class="pulse-dot"></i>
          AI VISIBILITY RUNS & AUDIT LOGS
        </span>
        <h1>AI 可见度检测任务</h1>
        <p>创建多模型 AI 可见度批量检测任务，实时监控多引擎回答、提及率、推荐顺位及引用来源。</p>
      </div>

      <div class="runs-actions">
        <button class="btn-top btn-top--soft" type="button" :disabled="loading" @click="loadRuns">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M23 4v6h-6M1 20v-6h6M3.51 9a9 9 0 0 1 14.85-3.36L23 10M20.49 15A9 9 0 0 1 5.64 18.36L1 14"/></svg>
          刷新
        </button>
        <button class="btn-top btn-top--primary" type="button" @click="showCreate = true">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>
          新建检测任务
        </button>
      </div>
    </header>

    <RunStatCards
      v-if="!loading && runs.length > 0"
      :runs="runs"
    />

    <section class="runs-panel-card">
      <div class="panel-head-bar">
        <div>
          <h3>任务批次列表</h3>
          <p>支持按状态筛选，包含 DeepSeek、豆包、通义千问、Kimi、ChatGPT 等全网模型。</p>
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
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import type { VisibilityRun } from '@/api/visibility'
import { deleteVisibilityRun } from '@/api/visibility'
import { confirmAction, notifyError, notifySuccess } from '@/utils/feedback'

import RunListTable from './components/runs/RunListTable.vue'
import RunStatCards from './components/runs/RunStatCards.vue'
import RunStatusTabs from './components/runs/RunStatusTabs.vue'
import EmptyRunState from './components/runs/EmptyRunState.vue'
import CreateRunDialog from './components/runs/CreateRunDialog.vue'
import AppSkeleton from '@/components/common/AppSkeleton.vue'
import StateView from '@/components/common/StateView.vue'
import { useVisibilityRuns } from './composables/useVisibilityRuns'

const router = useRouter()
const showCreate = ref(false)

const {
  runs,
  loading,
  creating,
  startingIds,
  loadError,
  errorMessage,
  filterStatus,
  loadRuns,
  createRun: rawCreateRun,
  startRun
} = useVisibilityRuns()

async function createRun(payload: any) {
  const success = await rawCreateRun(payload)
  if (success) {
    showCreate.value = false
    notifySuccess('检测任务创建成功')
  }
}

async function handleDelete(run: VisibilityRun) {
  const confirmed = await confirmAction(`确定要删除检测任务「${run.name}」吗？`, {
    title: '删除检测任务',
    confirmButtonText: '删除',
    tone: 'error'
  })
  if (!confirmed) return
  try {
    await deleteVisibilityRun(run.id)
    notifySuccess('任务已删除')
    await loadRuns()
  } catch (error) {
    notifyError(error, '删除失败')
  }
}

function goDetail(id: string) {
  router.push(`/workspace/monitoring/runs/${id}`)
}

onMounted(loadRuns)
</script>

<style scoped>
.runs-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
  max-width: 1480px;
  margin: 0 auto;
}

.runs-head {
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

.runs-head h1 {
  margin: 6px 0 6px;
  font-size: 24px;
  font-weight: 800;
  color: #2a1a12;
  letter-spacing: -0.01em;
}

.runs-head p {
  margin: 0;
  color: #5d736f;
  font-size: 13px;
  line-height: 1.6;
  max-width: 680px;
}

.runs-actions {
  display: flex;
  align-items: center;
  gap: 10px;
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

.runs-panel-card {
  background: var(--lq-color-surface);
  border: 1px solid var(--lq-color-border);
  border-radius: 18px;
  padding: 22px;
  box-shadow: 0 4px 18px rgba(6, 78, 67, 0.04);
}

.panel-head-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.panel-head-bar h3 {
  margin: 0 0 4px;
  font-size: 16px;
  font-weight: 800;
  color: var(--lq-color-text);
}

.panel-head-bar p {
  margin: 0;
  color: var(--lq-color-text-secondary);
  font-size: 12.5px;
}

.runs-skeleton {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 16px 0;
}

.runs-skeleton-row {
  display: flex;
  gap: 16px;
  align-items: center;
}
</style>
