<template>
  <div class="responsive-table">
    <table>
      <thead>
        <tr>
          <th>任务</th>
          <th>品牌</th>
          <th>引擎</th>
          <th>状态</th>
          <th>进度</th>
          <th>提及率</th>
          <th>推荐率</th>
          <th>分数</th>
          <th>创建时间</th>
          <th>操作</th>
        </tr>
      </thead>

      <tbody>
        <tr v-for="run in runs" :key="run.id">
          <td>
            <b>{{ run.name }}</b>
            <small>{{ run.industry || '-' }}</small>
          </td>

          <td>{{ run.brandName }}</td>

          <td>
            <div class="engine-chips">
              <span
                v-for="code in run.providers || []"
                :key="code"
                class="engine-chip"
              >
                {{ providerName(code) }}
              </span>
              <small v-if="!(run.providers || []).length" class="engine-empty">-</small>
            </div>
          </td>

          <td>
            <RunStatusBadge :status="run.status" />
          </td>

          <td>{{ run.completedJobs || 0 }}/{{ run.totalJobs || 0 }}</td>
          <td>{{ formatRate(run.brandMentionRate) }}%</td>
          <td>{{ formatRate(run.recommendRate) }}%</td>
          <td>{{ scoreText(run.visibilityScore) }}</td>
          <td>{{ formatDate(run.createdAt) }}</td>

          <td>
            <div class="row-actions">
              <button type="button" @click.stop="emit('detail', run.id)">
                报告
              </button>

              <button
                v-if="canStartRun(run.status)"
                type="button"
                :disabled="startingIds.includes(run.id)"
                @click.stop="emit('start', run.id)"
              >
                {{ startingIds.includes(run.id) ? '启动中...' : '启动' }}
              </button>

              <button type="button" class="btn-delete" @click.stop="emit('delete', run)">
                删除
              </button>
            </div>
          </td>
        </tr>
      </tbody>
    </table>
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
import { providerName } from '@/api/visibility'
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
.engine-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.engine-chip {
  display: inline-block;
  border-radius: 999px;
  background: #eef2ff;
  color: #4338ca;
  padding: 3px 8px;
  font-size: 12px;
  font-weight: 600;
}

.engine-empty {
  color: var(--muted);
}
</style>