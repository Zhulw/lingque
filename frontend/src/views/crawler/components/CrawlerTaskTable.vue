<template>
  <div class="responsive-table">
    <table>
      <thead>
        <tr>
          <th>任务名称</th>
          <th>品牌</th>
          <th>状态</th>
          <th>查询数</th>
          <th>已收录</th>
          <th>未收录</th>
          <th>覆盖率</th>
          <th>创建时间</th>
          <th>操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="task in tasks" :key="task.id">
          <td><b>{{ task.name }}</b></td>
          <td>{{ task.brandName }}</td>
          <td>
            <!-- 运行中/待执行：显示内联进度条 -->
            <div v-if="task.status === 'RUNNING' || task.status === 'PENDING'" class="inline-progress-wrap">
              <span class="status-tag running">
                <span class="spinner-dot" />
                {{ statusLabel(task.status) }}
              </span>
              <div class="inline-progress-track">
                <div
                  class="inline-progress-fill"
                  :style="{ width: `${task.progress || 0}%` }"
                />
              </div>
              <span class="inline-progress-percent">{{ task.progress || 0 }}%</span>
            </div>
            <!-- 其他状态：显示标签 -->
            <span
              v-else
              class="status-tag"
              :class="statusClass(task.status)"
              :title="task.errorMessage || undefined"
            >
              {{ statusLabel(task.status) }}
            </span>
          </td>
          <td>{{ task.totalQueries }}</td>
          <td><span class="indexed">{{ task.indexedCount }}</span></td>
          <td><span class="not-indexed">{{ task.notIndexedCount }}</span></td>
          <td>
            <span class="coverage-pill" :class="coverageClass(task.coverageRate)">
              {{ formatCoverage(task.coverageRate) }}%
            </span>
          </td>
          <td>{{ formatDate(task.createdAt) }}</td>
          <td class="action-cell">
            <button class="btn-link" type="button" @click="$emit('view', task)">查看</button>
            <button
              v-if="task.status === 'COMPLETED'"
              class="btn-link btn-report"
              type="button"
              @click="$emit('report', task)"
            >查看报告</button>
            <button
              class="btn-link btn-delete"
              type="button"
              @click="$emit('delete', task)"
            >删除</button>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>

<script setup lang="ts">
import type { CrawlerTask } from '@/api/crawler'
import { coverageClass, formatCoverage, formatDate, statusClass, statusLabel } from '../utils'

defineProps<{
  tasks: CrawlerTask[]
}>()

defineEmits(['view', 'report', 'delete'])
</script>

<style scoped>
.status-tag {
  display: inline-block;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
}

.status-tag.pending { background: #fef9e6; color: #b7791f; }
.status-tag.running { background: #e6f0fe; color: #2563eb; }
.status-tag.completed { background: #e6f8f1; color: #1d8a75; }
.status-tag.failed { background: #fef2f2; color: #dc2626; }

/* 内联进度条 */
.inline-progress-wrap {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 140px;
}

.inline-progress-track {
  flex: 1;
  height: 6px;
  border-radius: 999px;
  background: #e2e8f0;
  overflow: hidden;
  min-width: 50px;
}

.inline-progress-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #3b82f6, #2563eb);
  transition: width 0.5s ease;
}

.inline-progress-percent {
  font-size: 11px;
  font-weight: 700;
  color: #2563eb;
  min-width: 32px;
  text-align: right;
}

.spinner-dot {
  display: inline-block;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #2563eb;
  margin-right: 4px;
  animation: pulse-dot 1s ease-in-out infinite;
}

@keyframes pulse-dot {
  0%, 100% { opacity: 1; transform: scale(1); }
  50% { opacity: 0.4; transform: scale(0.7); }
}

.indexed { color: #1d8a75; font-weight: 800; }
.not-indexed { color: #dc2626; font-weight: 800; }

.coverage-pill {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 50px;
  height: 24px;
  border-radius: 8px;
  font-weight: 800;
  font-size: 12px;
}

.coverage-pill.high { background: #e6f8f1; color: #1d8a75; }
.coverage-pill.middle { background: #fef9e6; color: #b7791f; }
.coverage-pill.low { background: #fef2f2; color: #dc2626; }

.action-cell {
  display: flex;
  gap: 8px;
  align-items: center;
}

.btn-link {
  border: none;
  background: transparent;
  color: #29a78f;
  cursor: pointer;
  font-size: 13px;
  font-weight: 700;
}

.btn-link.btn-report {
  color: #6366f1;
}

.btn-link.btn-delete {
  color: #ef4444;
}
</style>
