<template>
  <div class="responsive-table">
    <table>
      <thead>
        <tr>
          <th>任务</th>
          <th>品牌</th>
          <th>状态</th>
          <th>进度</th>
          <th>分数</th>
          <th>创建时间</th>
        </tr>
      </thead>

      <tbody>
        <tr
          v-for="run in runs"
          :key="run.id"
          class="click-row"
          @click="emit('detail', run.id)"
        >
          <td>
            <b>{{ run.name }}</b>
            <small>{{ run.industry || '-' }}</small>
          </td>
          <td>{{ run.brandName }}</td>
          <td>
            <span class="badge" :class="statusClass(run.status)">
              {{ statusText(run.status) }}
            </span>
          </td>
          <td>{{ run.completedJobs || 0 }}/{{ run.totalJobs || 0 }}</td>
          <td>{{ scoreText(run.visibilityScore) }}</td>
          <td>{{ formatDate(run.createdAt) }}</td>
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
.click-row {
  cursor: pointer;
}

.click-row:hover {
  background: #f7f8f4;
}
</style>