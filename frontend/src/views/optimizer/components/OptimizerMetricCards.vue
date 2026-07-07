<template>
  <div class="metric-grid">
    <article class="metric">
      <div class="metric-top"><span class="metric-icon">✦</span></div>
      <small>累计优化任务</small>
      <strong>{{ totalTasks }}</strong>
    </article>
    <article class="metric">
      <div class="metric-top"><span class="metric-icon">↗</span></div>
      <small>平均优化分</small>
      <strong>{{ avgScore }}</strong>
    </article>
    <article class="metric">
      <div class="metric-top"><span class="metric-icon">!</span></div>
      <small>高优先级建议</small>
      <strong>{{ totalHighPriority }}</strong>
    </article>
    <article class="metric">
      <div class="metric-top"><span class="metric-icon">✓</span></div>
      <small>已采纳建议</small>
      <strong>{{ totalAdopted }}</strong>
    </article>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  totalTasks: number
  avgScore: string
  totalHighPriority: number
  totalAdopted: number
}>()
</script>

<style scoped>
.metric-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 20px;
}

.metric {
  border: 1px solid #e7ebe7;
  border-radius: 14px;
  padding: 18px;
  background: #fff;
}

.metric-top {
  margin-bottom: 10px;
}

.metric-icon {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  background: #e6f8f1;
  color: #29a78f;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
}

.metric small {
  display: block;
  color: #6d7f7b;
  font-size: 12px;
  margin-bottom: 6px;
}

.metric strong {
  font-size: 22px;
  color: #073b36;
}

@media (max-width: 900px) {
  .metric-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
