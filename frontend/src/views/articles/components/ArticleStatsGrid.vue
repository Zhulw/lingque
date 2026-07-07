<template>
  <section class="stats-grid">
    <div class="stat-card">
      <span>全部文章</span>
      <strong>{{ stats.total }}</strong>
    </div>
    <div class="stat-card">
      <span>AI 自动化</span>
      <strong>{{ stats.ai }}</strong>
    </div>
    <div class="stat-card">
      <span>待审核</span>
      <strong>{{ stats.pending }}</strong>
    </div>
    <div class="stat-card">
      <span>已发布</span>
      <strong>{{ stats.published }}</strong>
    </div>
  </section>
</template>

<script setup lang="ts">
defineProps<{
  stats: {
    total: number
    ai: number
    pending: number
    published: number
  }
}>()
</script>

<style scoped>
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(160px, 1fr));
  gap: 16px;
  margin: 18px 0;
}

.stat-card {
  padding: 20px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 18px;
}

.stat-card span {
  display: block;
  color: #6b7280;
  font-size: 13px;
}

.stat-card strong {
  display: block;
  margin-top: 8px;
  font-size: 28px;
}

@media (max-width: 900px) {
  .stats-grid {
    grid-template-columns: 1fr;
  }
}
</style>
