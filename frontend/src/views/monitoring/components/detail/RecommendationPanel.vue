<template>
  <section class="panel">
    <div class="panel-head">
      <div>
        <h3>优化建议</h3>
        <p>基于本次检测结果自动生成。</p>
      </div>
    </div>

    <div class="recommend-list">
      <article v-for="item in recommendations" :key="item.type">
        <span class="badge" :class="severityClass(item.severity)">
          {{ item.severity }}
        </span>
        <b>{{ item.title }}</b>
        <p>{{ item.content }}</p>
      </article>
    </div>
  </section>
</template>

<script setup lang="ts">
import type { VisibilityRunReport } from '@/api/visibility'

defineProps<{
  recommendations: VisibilityRunReport['recommendations']
}>()

function severityClass(severity: string) {
  if (severity === 'high') return 'danger'
  if (severity === 'medium') return 'gold'
  return 'neutral'
}
</script>

<style scoped>
.recommend-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.recommend-list article {
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 12px;
  background: #fff;
}

.recommend-list b {
  display: block;
  margin: 8px 0 6px;
}

.recommend-list p {
  margin: 0;
  color: var(--muted);
  font-size: 13px;
  line-height: 1.7;
}
</style>