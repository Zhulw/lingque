<template>
  <div class="responsive-table">
    <table>
      <thead>
        <tr>
          <th>任务名称</th>
          <th>品牌</th>
          <th>状态</th>
          <th>优化分</th>
          <th>建议数</th>
          <th>高优先级</th>
          <th>创建时间</th>
          <th>操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="task in tasks" :key="task.id">
          <td><b>{{ task.name }}</b></td>
          <td>{{ task.brandName }}</td>
          <td>
            <span class="status-tag" :class="statusClass(task.status)">
              {{ statusLabel(task.status) }}
            </span>
          </td>
          <td>
            <span class="score-pill-sm" :class="scoreClass(task.overallScore)">
              {{ formatScore(task.overallScore) }}
            </span>
          </td>
          <td>{{ task.suggestionCount }}</td>
          <td>
            <span v-if="task.highPriorityCount > 0" class="high-count">
              {{ task.highPriorityCount }}
            </span>
            <span v-else>-</span>
          </td>
          <td>{{ formatDate(task.createdAt) }}</td>
          <td class="action-cell">
            <button class="btn-link" type="button" @click="$emit('view', task)">查看</button>
            <button class="btn-link btn-delete" type="button" @click="$emit('delete', task)">删除</button>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>

<script setup lang="ts">
import type { OptimizerTask } from '@/api/optimizer'
import { formatDate, formatScore, scoreClass, statusClass, statusLabel } from '../utils'

defineProps<{
  tasks: OptimizerTask[]
}>()

defineEmits<{
  (event: 'view', task: OptimizerTask): void
  (event: 'delete', task: OptimizerTask): void
}>()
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

.score-pill-sm {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 44px;
  height: 28px;
  border-radius: 8px;
  font-weight: 800;
  font-size: 13px;
}

.score-pill-sm.high { background: #e6f8f1; color: #1d8a75; }
.score-pill-sm.middle { background: #fef9e6; color: #b7791f; }
.score-pill-sm.low { background: #fef2f2; color: #dc2626; }

.high-count {
  color: #dc2626;
  font-weight: 800;
}

.btn-link {
  border: none;
  background: transparent;
  color: #29a78f;
  cursor: pointer;
  font-size: 13px;
  font-weight: 700;
}

.btn-link.btn-delete {
  color: #ef4444;
}

.action-cell {
  display: flex;
  gap: 8px;
  align-items: center;
}
</style>
