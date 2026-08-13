<template>
  <section class="panel">
    <div class="panel-head">
      <div>
        <h3>自动化任务列表</h3>
        <p>所有自动化发布任务</p>
      </div>
      <div class="page-actions">
        <select :value="status" class="filter-select" @change="updateStatus">
          <option value="">全部状态</option>
          <option value="ACTIVE">启用</option>
          <option value="INACTIVE">停用</option>
        </select>
      </div>
    </div>
    <div class="responsive-table">
      <table>
        <thead>
          <tr>
            <th>任务名称</th>
            <th>触发器</th>
            <th>动作</th>
            <th>状态</th>
            <th>运行次数</th>
            <th>成功率</th>
            <th>上次运行</th>
            <th>下次运行</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="automation in automations" :key="automation.id">
            <td><b>{{ automation.name }}</b></td>
            <td>{{ triggerLabel(automation.triggerType) }}</td>
            <td>{{ actionLabel(automation.actionType) }}</td>
            <td><span :class="['badge', automation.status === 'ACTIVE' ? 'success' : 'neutral']">{{ automation.status === 'ACTIVE' ? '启用' : '停用' }}</span></td>
            <td>{{ automation.runCount || 0 }}</td>
            <td>
              <span v-if="(automation.runCount || 0) > 0" class="rate-badge" :class="successRateClass(automation)">
                {{ successRate(automation) }}%
              </span>
              <span v-else class="muted">-</span>
            </td>
            <td>{{ formatDate(automation.lastRunAt) }}</td>
            <td>{{ formatDate(automation.nextRunAt) }}</td>
            <td class="row-actions">
              <button @click="$emit('history', automation)" title="执行历史">
                <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <circle cx="12" cy="12" r="10"></circle><polyline points="12 6 12 12 16 14"></polyline>
                </svg>
              </button>
              <button @click="$emit('execute', automation)" title="立即执行">
                <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M6 3v18"></path><path d="M19 3v18"></path>
                </svg>
              </button>
              <button v-if="automation.status !== 'ACTIVE'" @click="$emit('enable', automation)" title="启用">
                <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M20 6 9 17l-5-5"></path>
                </svg>
              </button>
              <button v-else @click="$emit('disable', automation)" title="停用">
                <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <rect width="18" height="18" x="3" y="3" rx="2"></rect>
                </svg>
              </button>
              <button @click="$emit('edit', automation)" title="编辑">
                <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M17 3a2.85 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z"></path><path d="m15 5 4 4"></path>
                </svg>
              </button>
              <button @click="$emit('delete', automation)" title="删除">
                <svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M3 6h18"></path><path d="M19 6v14c0 1-1 2-2 2H7c-1 0-2-1-2-2V6"></path><path d="M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2"></path>
                </svg>
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <div v-if="loading" class="loading" aria-busy="true">
      <AppSkeleton v-for="i in 6" :key="i" type="table-row" :columns="9" :col-widths="['20%','14%','14%','8%','8%','8%','12%','12%','4%']" style="height:52px" />
    </div>
    <EmptyState
      v-else-if="automations.length === 0"
      variant="empty"
      title="暂无自动化任务"
      description="创建第一个自动化任务，让内容发布更高效省心"
      action-text="创建自动化"
      @action="$emit('create')"
    />
  </section>
</template>

<script setup lang="ts">
import AppSkeleton from '@/components/common/AppSkeleton.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import type { Automation } from '@/api/automation'
import { formatDate } from '../utils'

defineProps<{
  automations: Automation[]
  loading: boolean
  status: string
}>()

const emit = defineEmits<{
  (event: 'update:status', value: string): void
  (event: 'filter'): void
  (event: 'create'): void
  (event: 'history', automation: Automation): void
  (event: 'execute', automation: Automation): void
  (event: 'enable', automation: Automation): void
  (event: 'disable', automation: Automation): void
  (event: 'edit', automation: Automation): void
  (event: 'delete', automation: Automation): void
}>()

const triggerLabels: Record<string, string> = {
  SCHEDULE: '定时触发',
  EVENT: '事件触发',
  MANUAL: '手动触发'
}

const actionLabels: Record<string, string> = {
  PUBLISH: '发布文章',
  PUBLISH_SITE: '发布到站内',
  SYNC_MEDIA: '同步媒体',
  MONITOR: '执行监测',
  REPORT: '生成报告'
}

function triggerLabel(type: string) {
  return triggerLabels[type?.toUpperCase()] || type || '-'
}

function actionLabel(type: string) {
  return actionLabels[type?.toUpperCase()] || type || '-'
}

function updateStatus(event: Event) {
  emit('update:status', (event.target as HTMLSelectElement).value)
  emit('filter')
}

function successRate(automation: Automation) {
  const runs = automation.runCount || 0
  if (runs === 0) return 0
  return Math.round(((automation.successCount || 0) / runs) * 100)
}

function successRateClass(automation: Automation) {
  const rate = successRate(automation)
  return rate >= 80 ? 'rate-high' : rate >= 50 ? 'rate-mid' : 'rate-low'
}
</script>

<style scoped>
.filter-select { border: 1px solid #e7ebe7; border-radius: 8px; padding: 8px 12px; font-size: 13px; background: #fff; }
.loading, .empty { padding: 24px; text-align: center; color: #6d7f7b; }
.rate-badge {
  display: inline-block;
  min-width: 44px;
  padding: 2px 8px;
  border-radius: 999px;
  text-align: center;
  font-size: 12px;
  font-weight: 800;
}
.rate-high { background: #ecfdf5; color: #047857; }
.rate-mid { background: #fef9c3; color: #a16207; }
.rate-low { background: #fef2f2; color: #dc2626; }
.muted { color: #94a3b8; }
</style>
