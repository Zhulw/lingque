<template>
  <section class="stats-grid">
    <div class="stat-card">
      <span>全部资产</span>
      <strong>{{ summary.total }}</strong>
    </div>
    <div class="stat-card">
      <span>核心词</span>
      <strong>{{ summary.coreCount }}</strong>
    </div>
    <div class="stat-card">
      <span>长尾词</span>
      <strong>{{ summary.longTailCount }}</strong>
    </div>
    <div class="stat-card">
      <span>用户问题</span>
      <strong>{{ summary.questionCount }}</strong>
    </div>
    <div class="stat-card">
      <span>主题簇</span>
      <strong>{{ summary.clusterCount }}</strong>
    </div>
  </section>
</template>

<script setup lang="ts">
import type { KeywordQuestionSummary } from '@/api/knowledge'

defineProps<{
  summary: KeywordQuestionSummary
}>()
</script>

<style scoped>
.stats-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(150px, 1fr));
  gap: 16px;
  margin: 18px 0;
}

.stat-card {
  padding: 20px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
}

.stat-card span {
  color: #64748b;
  font-size: 13px;
  font-weight: 700;
}

.stat-card strong {
  display: block;
  margin-top: 8px;
  font-size: 28px;
}

@media (max-width: 1100px) {
  .stats-grid {
    grid-template-columns: 1fr;
  }
}
</style>
