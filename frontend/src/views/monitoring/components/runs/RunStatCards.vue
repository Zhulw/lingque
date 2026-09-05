<template>
  <div class="run-stat-cards">
    <article v-for="item in stats" :key="item.key" class="stat-card">
      <span>{{ item.label }}</span>
      <strong>{{ item.value }}</strong>
      <small>{{ item.desc }}</small>
    </article>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { VisibilityRun } from '@/api/visibility'

const props = defineProps<{
  runs: VisibilityRun[]
}>()

const stats = computed(() => {
  const total = props.runs.length
  const running = countByStatus(['running'])
  const completed = countByStatus(['completed'])
  const abnormal = countByStatus(['failed', 'partial_failed'])

  const scoredRuns = props.runs.filter((run) => run.visibilityScore != null)
  const averageScore = scoredRuns.length
    ? Math.round(
        scoredRuns.reduce((sum, run) => sum + Number(run.visibilityScore), 0) / scoredRuns.length
      )
    : 0

  return [
    {
      key: 'total',
      label: '任务总数',
      value: total,
      desc: '当前列表中的检测任务'
    },
    {
      key: 'running',
      label: '检测中',
      value: running,
      desc: '正在执行的任务'
    },
    {
      key: 'completed',
      label: '已完成',
      value: completed,
      desc: '已生成报告的任务'
    },
    {
      key: 'score',
      label: '平均分',
      value: averageScore,
      desc: abnormal > 0 ? `${abnormal} 个异常任务需关注` : '暂无异常任务'
    }
  ]
})

function countByStatus(statusList: string[]) {
  return props.runs.filter((run) => statusList.includes(run.status)).length
}
</script>

<style scoped>
.run-stat-cards {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 16px;
}

.stat-card {
  padding: 18px;
  border: 1px solid #e6dccb;
  border-radius: 18px;
  background: #ffffff;
}

.stat-card span {
  display: block;
  color: #64748b;
  font-size: 13px;
  font-weight: 700;
}

.stat-card strong {
  display: block;
  margin-top: 8px;
  color: #0f172a;
  font-size: 28px;
  font-weight: 900;
  line-height: 1;
}

.stat-card small {
  display: block;
  margin-top: 8px;
  color: #94a3b8;
  font-size: 12px;
  line-height: 1.5;
}

@media (max-width: 960px) {
  .run-stat-cards {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 560px) {
  .run-stat-cards {
    grid-template-columns: 1fr;
  }
}
</style>