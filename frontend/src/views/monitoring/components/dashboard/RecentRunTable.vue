<template>
  <div class="runs-table-wrap">
    <table class="geo-table">
      <thead>
        <tr>
          <th style="width: 240px;">检测任务</th>
          <th style="width: 140px;">品牌</th>
          <th style="width: 140px;">状态</th>
          <th style="width: 110px; text-align: center;">进度</th>
          <th style="width: 110px; text-align: center;">可见度分数</th>
          <th style="width: 150px;">创建时间</th>
          <th style="width: 100px; text-align: right;">操作</th>
        </tr>
      </thead>

      <tbody>
        <tr
          v-for="run in runs"
          :key="run.id"
          class="table-row click-row"
          @click="emit('detail', run.id)"
        >
          <td>
            <div class="run-name-cell">
              <span class="run-name-text">{{ run.name }}</span>
              <small class="run-industry-text">{{ run.industry || '综合行业' }}</small>
            </div>
          </td>
          <td>
            <span class="brand-pill">{{ run.brandName }}</span>
          </td>
          <td>
            <span class="status-badge" :class="statusClass(run.status)">
              {{ statusText(run.status) }}
            </span>
          </td>
          <td style="text-align: center;">
            <span class="progress-num">{{ run.completedJobs || 0 }} / {{ run.totalJobs || 0 }}</span>
          </td>
          <td style="text-align: center;">
            <span class="score-badge">{{ scoreText(run.visibilityScore) }}</span>
          </td>
          <td>
            <span class="date-text">{{ formatDate(run.createdAt) }}</span>
          </td>
          <td style="text-align: right;">
            <button class="btn-detail-link" type="button" @click.stop="emit('detail', run.id)">
              详情 →
            </button>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>

<script setup lang="ts">
import type { VisibilityRun } from '@/api/visibility'
import { formatDate, scoreText, statusClass, statusText } from '../../utils'

defineProps<{
  runs: VisibilityRun[]
}>()

const emit = defineEmits<{
  detail: [id: string]
}>()
</script>

<style scoped>
.runs-table-wrap {
  width: 100%;
  overflow-x: auto;
  border: 1px solid var(--lq-color-border);
  border-radius: 14px;
  background: #fff;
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
  padding: 12px 16px;
  font-size: 12px;
  font-weight: 700;
  color: var(--lq-color-text-secondary);
  border-bottom: 1px solid var(--lq-color-border);
  white-space: nowrap;
}

.geo-table td {
  padding: 13px 16px;
  font-size: 13px;
  color: var(--lq-color-text);
  border-bottom: 1px solid var(--lq-color-border-subtle);
  vertical-align: middle;
}

.table-row {
  transition: background 0.15s ease;
  cursor: pointer;
}

.table-row:hover {
  background: #f8fbf9;
}

.table-row:last-child td {
  border-bottom: none;
}

.run-name-cell {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.run-name-text {
  font-weight: 700;
  color: var(--lq-color-text);
}

.run-industry-text {
  font-size: 11px;
  color: var(--lq-color-text-muted);
}

.brand-pill {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 6px;
  background: #f0fdfa;
  color: #be123c;
  font-size: 11.5px;
  font-weight: 600;
  border: 1px solid rgba(14, 124, 107, 0.2);
}

.status-badge {
  display: inline-block;
  padding: 3px 8px;
  border-radius: 999px;
  font-size: 11.5px;
  font-weight: 700;
}

.status-badge.completed { background: #f0fdf4; color: #15803d; border: 1px solid rgba(5, 150, 105, 0.3); }
.status-badge.running { background: #fdf3f4; color: #1d4ed8; border: 1px solid rgba(2, 132, 199, 0.3); }
.status-badge.failed { background: #fff1f2; color: #be123c; border: 1px solid rgba(190, 18, 60, 0.3); }
.status-badge.pending { background: #fef8eb; color: #c28e20; border: 1px solid rgba(194, 142, 32, 0.3); }

.progress-num { font-weight: 700; color: #3b5753; }

.score-badge {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 6px;
  background: #f0fdfa;
  color: #be123c;
  font-weight: 800;
  font-size: 12px;
}

.date-text {
  font-size: 12px;
  color: var(--lq-color-text-secondary);
}

.btn-detail-link {
  border: none;
  background: transparent;
  color: #be123c;
  font-weight: 700;
  font-size: 12px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 6px;
  transition: all 0.15s ease;
}

.btn-detail-link:hover {
  background: #e6f6f3;
}
</style>
