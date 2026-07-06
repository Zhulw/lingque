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

import RunListTable from './components/RunListTable.vue'
import RunStatusTabs from './components/RunStatusTabs.vue'
import EmptyRunState from './components/EmptyRunState.vue'
import RunStatCards from './components/RunStatCards.vue'
import CreateRunDialog from './components/CreateRunDialog.vue'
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
