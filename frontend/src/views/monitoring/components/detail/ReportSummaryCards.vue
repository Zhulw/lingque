<template>
  <div class="metric-grid">
    <article class="metric">
      <small>可见度总分</small>
      <strong>{{ scoreText(overview.visibilityScore) }}</strong>
    </article>

    <article class="metric">
      <small>品牌提及率</small>
      <strong>{{ formatRate(overview.brandMentionRate) }}%</strong>
    </article>

    <article class="metric">
      <small>推荐率</small>
      <strong>{{ formatRate(overview.recommendRate) }}%</strong>
    </article>

    <article class="metric">
      <small>任务进度</small>
      <strong>{{ overview.completedJobs }}/{{ overview.totalJobs }}</strong>
    </article>
  </div>
</template>

<script setup lang="ts">
import type { VisibilityRunReport } from '@/api/visibility'
import { formatRate, scoreText } from '../../utils'

defineProps<{
  overview: VisibilityRunReport['overview']
}>()
</script>