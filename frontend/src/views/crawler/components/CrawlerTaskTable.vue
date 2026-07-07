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
            <span class="status-tag" :class="statusClass(task.status)">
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
          <td>
            <button class="btn-link" type="button" @click="$emit('view', task)">查看</button>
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

defineEmits<{
  (event: 'view', task: CrawlerTask): void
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

.btn-link {
  border: none;
  background: transparent;
  color: #29a78f;
  cursor: pointer;
  font-size: 13px;
  font-weight: 700;
}
</style>
