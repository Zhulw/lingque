<template>
  <div class="crawler-table-card">
    <div class="table-responsive">
      <table class="geo-table">
        <thead>
          <tr>
            <th style="width: 260px;">任务名称</th>
            <th style="width: 140px;">品牌名称</th>
            <th style="width: 180px;">状态与进度</th>
            <th style="width: 80px; text-align: center;">查询数</th>
            <th style="width: 80px; text-align: center;">已收录</th>
            <th style="width: 80px; text-align: center;">未收录</th>
            <th style="width: 100px; text-align: center;">覆盖率</th>
            <th style="width: 160px;">创建时间</th>
            <th style="width: 180px; text-align: right;">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="!tasks || tasks.length === 0">
            <td colspan="9" class="empty-cell">
              <div class="empty-state">
                <span>暂无收录检测任务，点击右上角「新建收录任务」开始检测</span>
              </div>
            </td>
          </tr>
          <tr v-for="task in tasks" :key="task.id" class="table-row">
            <td>
              <div class="task-name-cell">
                <span class="task-name-text">{{ task.name }}</span>
                <small class="task-id-text">ID: {{ task.id }}</small>
              </div>
            </td>
            <td>
              <span class="brand-badge">{{ task.brandName || '默认品牌' }}</span>
            </td>
            <td>
              <!-- 运行中/排队中：显示动态进度条 -->
              <div v-if="task.status === 'RUNNING' || task.status === 'PENDING'" class="inline-progress-wrap">
                <span class="status-pill status-pill--running">
                  <span class="spinner-dot" />
                  {{ statusLabel(task.status) }}
                </span>
                <div class="inline-progress-track">
                  <div class="inline-progress-fill" :style="{ width: `${task.progress || 0}%` }" />
                </div>
                <span class="inline-progress-percent">{{ task.progress || 0 }}%</span>
              </div>
              <!-- 已完成/失败 -->
              <span
                v-else
                class="status-pill"
                :class="statusClass(task.status)"
                :title="task.errorMessage || undefined"
              >
                {{ statusLabel(task.status) }}
              </span>
            </td>
            <td style="text-align: center;"><span class="num-cell">{{ task.totalQueries }}</span></td>
            <td style="text-align: center;"><span class="num-cell text-success font-bold">{{ task.indexedCount }}</span></td>
            <td style="text-align: center;"><span class="num-cell text-danger font-bold">{{ task.notIndexedCount }}</span></td>
            <td style="text-align: center;">
              <span class="coverage-tag" :class="coverageClass(task.coverageRate)">
                {{ formatCoverage(task.coverageRate) }}%
              </span>
            </td>
            <td>
              <span class="date-text">{{ formatDate(task.createdAt) }}</span>
            </td>
            <td>
              <div class="action-btn-group">
                <button class="table-btn table-btn--view" type="button" @click="$emit('view', task)">
                  <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>
                  查看
                </button>
                <button
                  v-if="task.status === 'COMPLETED'"
                  class="table-btn table-btn--report"
                  type="button"
                  @click="$emit('report', task)"
                >
                  <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/></svg>
                  报告
                </button>
                <button
                  class="table-btn table-btn--delete"
                  type="button"
                  @click="$emit('delete', task)"
                >
                  <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
                  删除
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { CrawlerTask } from '@/api/crawler'
import { coverageClass, formatCoverage, formatDate, statusClass, statusLabel } from './utils'

defineProps<{
  tasks: CrawlerTask[]
}>()

defineEmits(['view', 'report', 'delete'])
</script>

<style scoped>
.crawler-table-card {
  background: var(--lq-color-surface);
  border: 1px solid var(--lq-color-border);
  border-radius: 18px;
  overflow: hidden;
  box-shadow: 0 4px 18px rgba(6, 78, 67, 0.04);
}

.table-responsive {
  width: 100%;
  overflow-x: auto;
}

.geo-table {
  width: 100%;
  border-collapse: separate;
  border-spacing: 0;
  text-align: left;
}

.geo-table thead tr {
  background: #f4f8f6;
}

.geo-table th {
  padding: 13px 16px;
  font-size: 12.5px;
  font-weight: 700;
  color: var(--lq-color-text-secondary);
  border-bottom: 1px solid var(--lq-color-border);
  white-space: nowrap;
}

.geo-table td {
  padding: 14px 16px;
  font-size: 13px;
  color: var(--lq-color-text);
  border-bottom: 1px solid var(--lq-color-border-subtle);
  vertical-align: middle;
}

.table-row {
  transition: background 0.15s ease;
}

.table-row:hover {
  background: #f8fbf9;
}

.table-row:last-child td {
  border-bottom: none;
}

.task-name-cell {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.task-name-text {
  font-weight: 750;
  color: var(--lq-color-text);
  line-height: 1.4;
}

.task-id-text {
  font-size: 11px;
  color: var(--lq-color-text-muted);
}

.brand-badge {
  display: inline-block;
  padding: 3px 8px;
  border-radius: 6px;
  background: #f0fdfa;
  color: #be123c;
  font-size: 11.5px;
  font-weight: 600;
  border: 1px solid rgba(14, 124, 107, 0.2);
}

/* 状态标签 */
.status-pill {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 3px 9px;
  border-radius: 999px;
  font-size: 11.5px;
  font-weight: 700;
}

.status-pill.completed { background: #f0fdf4; color: #15803d; border: 1px solid rgba(5, 150, 105, 0.3); }
.status-pill.failed { background: #fff1f2; color: #be123c; border: 1px solid rgba(190, 18, 60, 0.25); }
.status-pill.pending { background: #fef8eb; color: #c28e20; border: 1px solid rgba(194, 142, 32, 0.3); }

.status-pill--running {
  background: #fdf3f4;
  color: #1d4ed8;
  border: 1px solid rgba(2, 132, 199, 0.3);
}

/* 进度条 */
.inline-progress-wrap {
  display: flex;
  align-items: center;
  gap: 8px;
}

.inline-progress-track {
  width: 60px;
  height: 5px;
  border-radius: 999px;
  background: #e6dccb;
  overflow: hidden;
}

.inline-progress-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #be123c, #16a34a);
  transition: width 0.4s ease;
}

.inline-progress-percent {
  font-size: 11px;
  font-weight: 700;
  color: #be123c;
}

.spinner-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #1d4ed8;
  animation: pulse-dot 1s infinite;
}

@keyframes pulse-dot {
  0%, 100% { transform: scale(1); opacity: 1; }
  50% { transform: scale(0.6); opacity: 0.4; }
}

.num-cell { font-weight: 600; }
.font-bold { font-weight: 800; }
.text-success { color: #15803d; }
.text-danger { color: #be123c; }

.coverage-tag {
  display: inline-block;
  padding: 3px 8px;
  border-radius: 6px;
  font-size: 11.5px;
  font-weight: 800;
}

.coverage-tag.high { background: #f0fdf4; color: #15803d; }
.coverage-tag.middle { background: #fef8eb; color: #c28e20; }
.coverage-tag.low { background: #fff1f2; color: #be123c; }

.date-text {
  font-size: 12px;
  color: var(--lq-color-text-secondary);
}

.action-btn-group {
  display: flex;
  gap: 6px;
  justify-content: flex-end;
  align-items: center;
}

.table-btn {
  padding: 5px 10px;
  border-radius: 7px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  transition: all 0.16s ease;
}

.table-btn--view {
  background: #f0fdfa;
  border: 1px solid rgba(14, 124, 107, 0.25);
  color: #be123c;
}
.table-btn--view:hover {
  background: #be123c;
  color: #fff;
}

.table-btn--report {
  background: #fdf3f4;
  border: 1px solid rgba(2, 132, 199, 0.25);
  color: #1d4ed8;
}
.table-btn--report:hover {
  background: #1d4ed8;
  color: #fff;
}

.table-btn--delete {
  background: #fff;
  border: 1px solid rgba(190, 18, 60, 0.25);
  color: #be123c;
}
.table-btn--delete:hover {
  background: #be123c;
  color: #fff;
}

.empty-cell {
  padding: 40px !important;
  text-align: center;
  color: var(--lq-color-text-muted);
}
</style>
