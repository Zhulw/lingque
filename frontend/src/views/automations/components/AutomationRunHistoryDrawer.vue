<template>
  <div v-if="visible" class="drawer-overlay" @click.self="$emit('close')">
    <aside class="drawer">
      <div class="drawer-head">
        <div>
          <span class="eyebrow">EXECUTION HISTORY</span>
          <h3>执行历史 · {{ automation?.name || '任务' }}</h3>
          <p>查看该自动化任务的每一次执行结果与错误信息</p>
        </div>
        <button class="close-btn" type="button" @click="$emit('close')">✕</button>
      </div>

      <div v-if="loading" class="drawer-empty">加载中...</div>
      <div v-else-if="records.length === 0" class="drawer-empty">
        暂无执行记录，点击"立即执行"或等待定时调度后在此查看结果。
      </div>

      <div v-else class="run-list">
        <div v-for="run in records" :key="run.id" class="run-item">
          <div class="run-head">
            <span :class="['run-status', statusClass(run.status)]">{{ statusLabel(run.status) }}</span>
            <span class="run-time">{{ formatTime(run.startAt || run.createdAt) }}</span>
            <span v-if="run.duration != null" class="run-duration">⏱ {{ run.duration }} ms</span>
          </div>
          <p v-if="run.result" class="run-result">{{ run.result }}</p>
          <p v-if="run.errorMessage" class="run-error">错误：{{ run.errorMessage }}</p>
          <div v-if="run.endAt" class="run-meta">
            <span>开始 {{ formatTime(run.startAt) }}</span>
            <span>结束 {{ formatTime(run.endAt) }}</span>
          </div>
        </div>
      </div>
    </aside>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { getAutomationHistory, type Automation, type AutomationRunRecord } from '@/api/automation'

const props = defineProps<{
  visible: boolean
  automation: Automation | null
}>()

defineEmits<{
  (event: 'close'): void
}>()

const records = ref<AutomationRunRecord[]>([])
const loading = ref(false)

watch(
  () => [props.visible, props.automation] as const,
  async ([visible, automation]) => {
    if (!visible || !automation) return
    loading.value = true
    records.value = []
    try {
      const result = await getAutomationHistory(automation.id, { pageNo: 1, pageSize: 20 })
      records.value = Array.isArray(result)
        ? result
        : (result.records || [])
    } finally {
      loading.value = false
    }
  },
  { immediate: true }
)

function statusLabel(status: string) {
  const map: Record<string, string> = {
    SUCCESS: '成功',
    FAILED: '失败',
    RUNNING: '运行中',
    PENDING: '排队中'
  }
  return map[status?.toUpperCase()] || status || '-'
}

function statusClass(status: string) {
  const s = status?.toUpperCase()
  if (s === 'SUCCESS') return 'is-success'
  if (s === 'FAILED') return 'is-failed'
  if (s === 'RUNNING') return 'is-running'
  return 'is-pending'
}

function formatTime(value?: string) {
  if (!value) return '-'
  return value.replace('T', ' ').slice(0, 19)
}
</script>

<style scoped>
.drawer-overlay {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.35);
  display: flex;
  justify-content: flex-end;
  z-index: 120;
}
.drawer {
  width: 480px;
  max-width: 92vw;
  height: 100%;
  background: #fff;
  padding: 28px;
  box-sizing: border-box;
  overflow-y: auto;
  box-shadow: -12px 0 40px rgba(15, 23, 42, 0.12);
}
.drawer-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 20px;
}
.eyebrow {
  font-size: 11px;
  letter-spacing: 0.12em;
  color: #64748b;
  font-weight: 900;
}
.drawer-head h3 { margin: 6px 0 4px; font-size: 18px; }
.drawer-head p { margin: 0; color: #64748b; font-size: 12px; line-height: 1.6; }
.close-btn {
  flex-shrink: 0;
  border: 1px solid #e5e7eb;
  border-radius: 10px;
  padding: 8px 12px;
  background: #fff;
  color: #475569;
  font-weight: 800;
  cursor: pointer;
}
.drawer-empty { padding: 40px 16px; text-align: center; color: #6b5c4a; font-size: 13px; }
.run-list { display: flex; flex-direction: column; gap: 12px; }
.run-item {
  padding: 14px 16px;
  border-radius: 12px;
  border: 1px solid #e7ebe7;
  background: #fafbfc;
}
.run-head {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.run-status {
  padding: 2px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 800;
}
.is-success { background: #f0fdf4; color: #047857; }
.is-failed { background: #fef2f2; color: #dc2626; }
.is-running { background: #fde9ec; color: #be123c; }
.is-pending { background: #f1f5f9; color: #64748b; }
.run-time { font-size: 12px; color: #475569; font-weight: 700; }
.run-duration { font-size: 11px; color: #94a3b8; margin-left: auto; }
.run-result { margin: 8px 0 0; font-size: 12px; color: #334155; line-height: 1.6; }
.run-error { margin: 8px 0 0; font-size: 12px; color: #dc2626; line-height: 1.6; }
.run-meta { display: flex; gap: 16px; margin-top: 8px; font-size: 11px; color: #94a3b8; }
</style>
