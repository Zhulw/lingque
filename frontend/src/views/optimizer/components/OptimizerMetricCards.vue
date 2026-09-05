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
  position: relative;
  overflow: hidden;
  border: 1px solid var(--lq-color-border);
  border-radius: var(--lq-radius-md);
  padding: 20px;
  background: var(--lq-color-surface);
  box-shadow: var(--lq-shadow-xs);
  transition: transform var(--lq-transition-fast), box-shadow var(--lq-transition-base), border-color var(--lq-transition-fast);
}
.metric::after {
  content: "";
  position: absolute;
  inset: 0 0 auto 0;
  height: 2px;
  background: linear-gradient(90deg, transparent, rgba(194, 142, 32, 0.5), transparent);
  opacity: 0;
  transition: opacity var(--lq-transition-base);
}
.metric:hover {
  transform: translateY(-3px);
  box-shadow: var(--lq-shadow-lg);
  border-color: var(--lq-color-border-strong);
}
.metric:hover::after {
  opacity: 1;
}

.metric-top {
  margin-bottom: 12px;
}

.metric-icon {
  width: 38px;
  height: 38px;
  border-radius: 11px;
  background: var(--lq-color-primary-soft);
  color: var(--lq-color-primary);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
  font-size: 18px;
}

.metric small {
  display: block;
  color: var(--lq-color-text-muted);
  font-size: 12px;
  margin-bottom: 6px;
}

.metric strong {
  font-size: 26px;
  font-weight: 800;
  letter-spacing: -0.01em;
  font-variant-numeric: tabular-nums;
  background: var(--lq-gradient-primary);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
  color: transparent;
}

@media (max-width: 900px) {
  .metric-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
