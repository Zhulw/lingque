<template>
  <div class="responsive-table">
    <table>
      <thead>
        <tr>
          <th>任务名称</th>
          <th>品牌</th>
          <th>状态</th>
          <th>综合分</th>
          <th>经验</th>
          <th>专业</th>
          <th>权威</th>
          <th>可信</th>
          <th>建议数</th>
          <th>创建时间</th>
          <th>操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="item in assessments" :key="item.id">
          <td><b>{{ item.name }}</b></td>
          <td>{{ item.brandName }}</td>
          <td>
            <span class="status-tag" :class="statusClass(item.status)">
              {{ statusLabel(item.status) }}
            </span>
          </td>
          <td>
            <span class="score-pill-sm" :class="scoreClass(item.overallScore)">
              {{ formatScore(item.overallScore) }}
            </span>
          </td>
          <td><span class="dim-sm" :class="scoreClass(item.experienceScore)">{{ formatDimScore(item.experienceScore) }}</span></td>
          <td><span class="dim-sm" :class="scoreClass(item.expertiseScore)">{{ formatDimScore(item.expertiseScore) }}</span></td>
          <td><span class="dim-sm" :class="scoreClass(item.authorityScore)">{{ formatDimScore(item.authorityScore) }}</span></td>
          <td><span class="dim-sm" :class="scoreClass(item.trustScore)">{{ formatDimScore(item.trustScore) }}</span></td>
          <td>{{ item.suggestionCount }}</td>
          <td>{{ formatDate(item.createdAt) }}</td>
          <td class="action-cell">
            <button class="btn-link" type="button" @click="$emit('view', item)">查看</button>
            <button class="btn-link btn-delete" type="button" @click="$emit('delete', item)">删除</button>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>

<script setup lang="ts">
import type { EeatAssessment } from '@/api/eeat'
import {
  formatDate,
  formatDimScore,
  formatScore,
  scoreClass,
  statusClass,
  statusLabel
} from '../utils'

defineProps<{
  assessments: EeatAssessment[]
}>()

defineEmits<{
  (event: 'view', assessment: EeatAssessment): void
  (event: 'delete', assessment: EeatAssessment): void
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
.status-tag.running { background: #e6f0fe; color: #be123c; }
.status-tag.completed { background: #e9f7ee; color: #1d8a75; }
.status-tag.failed { background: #fef2f2; color: #dc2626; }

.score-pill-sm {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 48px;
  height: 24px;
  border-radius: 8px;
  font-weight: 800;
  font-size: 12px;
}

.score-pill-sm.high { background: #e9f7ee; color: #1d8a75; }
.score-pill-sm.middle { background: #fef9e6; color: #b7791f; }
.score-pill-sm.low { background: #fef2f2; color: #dc2626; }

.dim-sm {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 28px;
  height: 20px;
  border-radius: 6px;
  font-weight: 700;
  font-size: 11px;
}

.dim-sm.high { background: #e9f7ee; color: #1d8a75; }
.dim-sm.middle { background: #fef9e6; color: #b7791f; }
.dim-sm.low { background: #fef2f2; color: #dc2626; }

.btn-link {
  border: none;
  background: transparent;
  color: #be123c;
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
