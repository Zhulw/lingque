<template>
  <div class="metric-grid">
    <article class="metric">
      <small>最新可见度总分</small>
      <strong>{{ latestScore }}</strong>
    </article>

    <article class="metric">
      <small>品牌提及率</small>
      <strong>{{ formatRate(latestRun?.brandMentionRate) }}%</strong>
    </article>

    <article class="metric">
      <small>推荐率</small>
      <strong>{{ formatRate(latestRun?.recommendRate) }}%</strong>
    </article>

    <article class="metric">
      <small>累计检测任务</small>
      <strong>{{ total }}</strong>
    </article>
  </div>
</template>

<script setup lang="ts">
import type { VisibilityRun } from '@/api/visibility'
import { formatRate } from '../../utils'

defineProps<{
  latestRun: VisibilityRun | null
  latestScore: string
  total: number
}>()
</script>