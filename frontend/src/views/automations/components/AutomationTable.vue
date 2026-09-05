<template>
  <section class="workspace-jade-card panel-section">
    <div class="panel-head">
      <div class="ph-title">
        <span class="ph-dot"></span>
        <div>
          <h3>流水线调度任务列表</h3>
          <p>支持按周期自动执行 GEO 全流程诊断、生成与发布。</p>
        </div>
      </div>
      <div class="ph-actions">
        <select :value="status" class="filter-select" @change="updateStatus">
          <option value="">全部任务状态</option>
          <option value="ACTIVE">运行中</option>
          <option value="INACTIVE">已停用</option>
        </select>
        <button class="primary-btn btn-sm" @click="$emit('create')">+ 创建自动化</button>
      </div>
    </div>

    <div class="table-responsive">
      <table class="data-table">
        <thead>
          <tr>
            <th>任务名称</th>
            <th>触发调度器</th>
            <th>执行动作</th>
            <th>状态</th>
            <th>运行次数</th>
            <th>成功率</th>
            <th>上次运行</th>
            <th>下次运行</th>
            <th style="text-align: right;">操作管理</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="automation in automations" :key="automation.id">
            <td>
              <strong class="rule-name">{{ automation.name }}</strong>
            </td>
            <td>
              <span class="trigger-badge">
                {{ triggerLabel(automation.triggerType) }}
              </span>
            </td>
            <td>
              <span class="action-badge">
                {{ actionLabel(automation.actionType) }}
              </span>
            </td>
            <td>
              <span class="status-badge" :class="automation.status === 'ACTIVE' ? 'status--active' : 'status--inactive'">
                <span class="status-dot"></span>
                {{ automation.status === 'ACTIVE' ? '运行中' : '已停用' }}
              </span>
            </td>
            <td><strong>{{ automation.runCount || 0 }}</strong> 次</td>
            <td>
              <span v-if="(automation.runCount || 0) > 0" class="rate-pill" :class="successRateClass(automation)">
                {{ successRate(automation) }}%
              </span>
              <span v-else class="muted">-</span>
            </td>
            <td><small class="time-text">{{ formatDate(automation.lastRunAt) || '-' }}</small></td>
            <td><small class="time-text">{{ formatDate(automation.nextRunAt) || '-' }}</small></td>
            <td style="text-align: right;">
              <div class="action-btn-group">
                <button class="icon-btn" @click="$emit('execute', automation)" title="立即触发执行">
                  ▶
                </button>
                <button class="icon-btn" @click="$emit('history', automation)" title="执行历史日志">
                  📜
                </button>
                <button v-if="automation.status !== 'ACTIVE'" class="icon-btn" @click="$emit('enable', automation)" title="启用任务">
                  ✓
                </button>
                <button v-else class="icon-btn" @click="$emit('disable', automation)" title="暂停任务">
                  ⏸
                </button>
                <button class="icon-btn" @click="$emit('edit', automation)" title="编辑配置">
                  ⚙
                </button>
                <button class="icon-btn btn-del" @click="$emit('delete', automation)" title="删除任务">
                  🗑
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="loading" class="loading-state">
      <span class="loading-spinner"></span>
      <span>正在加载任务列表...</span>
    </div>
    <div v-else-if="automations.length === 0" class="empty-state">
      <div class="empty-icon">⚡</div>
      <p>暂无自动化流水线，点击右上角「+ 创建自动化」开启全自动内容托管！</p>
    </div>
  </section>
</template>

<script setup lang="ts">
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
  SCHEDULE: '⏰ 定时触发',
  EVENT: '⚡ 事件触发',
  MANUAL: '🖐 手动触发'
}

const actionLabels: Record<string, string> = {
  PUBLISH: '✍ 发布文章',
  PUBLISH_SITE: '🌐 发布到站内',
  SYNC_MEDIA: '📰 同步媒体',
  MONITOR: '🔍 执行监测',
  REPORT: '📊 生成报告'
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
.panel-section {
  padding: 24px 28px;
}

.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.ph-title {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.ph-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #00F2B6;
  margin-top: 6px;
  box-shadow: 0 0 8px #00F2B6;
}

.ph-title h3 {
  font-family: var(--lq-font-serif, serif);
  font-size: 17px;
  font-weight: 800;
  color: #0F172A !important;
  margin: 0;
}

.ph-title p {
  font-size: 12px;
  color: #64748B !important;
  margin: 4px 0 0;
}

.ph-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}

.filter-select {
  padding: 6px 12px;
  border-radius: 8px;
  background: rgba(10, 14, 20, 0.85);
  border: 1px solid rgba(255, 255, 255, 0.12);
  color: #0F172A;
  font-size: 12.5px;
  outline: none;
}

.rule-name {
  color: #0F172A;
  font-size: 13.5px;
}

.trigger-badge {
  font-size: 11.5px;
  padding: 3px 8px;
  border-radius: 4px;
  background: rgba(56, 189, 248, 0.12);
  color: #38BDF8;
  border: 1px solid rgba(56, 189, 248, 0.25);
}

.action-badge {
  font-size: 11.5px;
  padding: 3px 8px;
  border-radius: 4px;
  background: rgba(245, 158, 11, 0.12);
  color: #FBBF24;
  border: 1px solid rgba(245, 158, 11, 0.25);
}

.status-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 11.5px;
  padding: 3px 10px;
  border-radius: 999px;
}

.status--active {
  background: #EEF2FF;
  color: #4F46E5;
  border: 1px solid rgba(0, 242, 182, 0.3);
}

.status--inactive {
  background: rgba(255, 255, 255, 0.05);
  color: #64748B;
  border: 1px solid rgba(255, 255, 255, 0.08);
}

.status-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
}

.rate-pill {
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 11.5px;
  font-weight: 800;
}

.rate-high { background: #EEF2FF; color: #4F46E5; }
.rate-mid { background: rgba(245, 158, 11, 0.15); color: #F59E0B; }
.rate-low { background: rgba(239, 68, 68, 0.15); color: #EF4444; }

.time-text {
  color: #94A3B8;
  font-size: 11.5px;
}

.action-btn-group {
  display: flex;
  gap: 6px;
  justify-content: flex-end;
}

.icon-btn {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.1);
  color: #CBD5E1;
  font-size: 12px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s ease;
}

.icon-btn:hover {
  background: rgba(0, 242, 182, 0.2);
  border-color: #4F46E5;
  color: #4F46E5;
}

.btn-del:hover {
  background: rgba(239, 68, 68, 0.2);
  border-color: #EF4444;
  color: #EF4444;
}

.loading-state,
.empty-state {
  padding: 48px;
  text-align: center;
  color: #94A3B8;
}

.empty-icon {
  font-size: 32px;
  margin-bottom: 10px;
}
</style>
