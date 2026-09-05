<template>
  <div class="runs-table-card">
    <div class="table-responsive">
      <table class="geo-table">
        <thead>
          <tr>
            <th style="width: 220px;">任务名称</th>
            <th style="width: 120px;">品牌</th>
            <th style="width: 130px;">状态</th>
            <th style="width: 100px; text-align: center;">进度</th>
            <th style="width: 90px; text-align: center;">提及率</th>
            <th style="width: 90px; text-align: center;">推荐率</th>
            <th style="width: 90px; text-align: center;">分数</th>
            <th style="width: 150px;">创建时间</th>
            <th style="width: 180px; text-align: right;">操作</th>
          </tr>
        </thead>

        <tbody>
          <tr v-for="run in runs" :key="run.id" class="table-row">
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
              <RunStatusBadge :status="run.status" />
            </td>

            <td style="text-align: center;">
              <span class="progress-text">{{ run.completedJobs || 0 }} / {{ run.totalJobs || 0 }}</span>
            </td>
            <td style="text-align: center;">
              <span class="rate-num text-azure font-bold">{{ formatRate(run.brandMentionRate) }}%</span>
            </td>
            <td style="text-align: center;">
              <span class="rate-num text-emerald font-bold">{{ formatRate(run.recommendRate) }}%</span>
            </td>
            <td style="text-align: center;">
              <span class="score-pill">{{ scoreText(run.visibilityScore) }}</span>
            </td>
            <td>
              <span class="date-text">{{ formatDate(run.createdAt) }}</span>
            </td>

            <td>
              <div class="row-actions">
                <button class="table-btn table-btn--report" type="button" @click.stop="emit('detail', run.id)">
                  <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/></svg>
                  报告
                </button>

                <button
                  v-if="canStartRun(run.status)"
                  class="table-btn table-btn--start"
                  type="button"
                  :disabled="startingIds.includes(run.id)"
                  @click.stop="emit('start', run.id)"
                >
                  <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="5 3 19 12 5 21 5 3"/></svg>
                  {{ startingIds.includes(run.id) ? '启动中...' : '启动' }}
                </button>

                <button class="table-btn table-btn--delete" type="button" @click.stop="emit('delete', run)">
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
import type { VisibilityRun } from '@/api/visibility'
import {
  canStartRun,
  formatDate,
  formatRate,
  scoreText
} from '../../utils'
import RunStatusBadge from '../shared/RunStatusBadge.vue'

defineProps<{
  runs: VisibilityRun[]
  startingIds: string[]
}>()

const emit = defineEmits<{
  (event: 'detail', id: string): void
  (event: 'start', id: string): void
  (event: 'delete', run: VisibilityRun): void
}>()
</script>

<style scoped>
.runs-table-card {
  background: var(--lq-color-surface);
  border: 1px solid var(--lq-color-border);
  border-radius: 16px;
  overflow: hidden;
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
  padding: 13px 16px;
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

.progress-text { font-weight: 700; color: #3b5753; font-size: 12.5px; }
.rate-num { font-size: 13px; }
.font-bold { font-weight: 800; }
.text-azure { color: #1d4ed8; }
.text-emerald { color: #15803d; }

.score-pill {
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

.row-actions {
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

.table-btn--report {
  background: #f0fdfa;
  border: 1px solid rgba(14, 124, 107, 0.25);
  color: #be123c;
}
.table-btn--report:hover { background: #be123c; color: #fff; }

.table-btn--start {
  background: #fdf3f4;
  border: 1px solid rgba(2, 132, 199, 0.25);
  color: #1d4ed8;
}
.table-btn--start:hover { background: #1d4ed8; color: #fff; }

.table-btn--delete {
  background: #fff;
  border: 1px solid rgba(190, 18, 60, 0.25);
  color: #be123c;
}
.table-btn--delete:hover { background: #be123c; color: #fff; }
</style>
