<template>
  <div class="metric-grid">
    <article
      v-for="metric in metrics"
      :key="metric.label"
      class="metric-card"
      @click="$emit('navigate', metric.route)"
    >
      <div class="metric-head">
        <span class="metric-icon">{{ metric.icon }}</span>
        <span class="metric-status" :class="metric.statusClass">{{ metric.status }}</span>
      </div>
      <p>{{ metric.label }}</p>
      <strong>{{ metric.value }}</strong>
      <small>{{ metric.desc }}</small>
    </article>
  </div>
</template>

<script setup lang="ts">
type MetricCard = {
  label: string
  value: string
  desc: string
  status: string
  statusClass: string
  icon: string
  route: string
}

defineProps<{
  metrics: MetricCard[]
}>()

defineEmits<{
  (event: 'navigate', path: string): void
}>()
</script>

<style scoped>
.metric-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 14px;
}

.metric-card {
  padding: 18px;
  border-radius: 22px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  box-shadow: 0 14px 36px rgba(15, 23, 42, 0.04);
  cursor: pointer;
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}

.metric-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 20px 42px rgba(15, 23, 42, 0.08);
}

.metric-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.metric-icon {
  display: inline-flex;
  width: 34px;
  height: 34px;
  align-items: center;
  justify-content: center;
  border-radius: 12px;
  background: #ecfdf5;
  color: #0f766e;
  font-weight: 900;
}

.metric-status {
  padding: 4px 8px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 800;
}

.metric-status.success {
  color: #047857;
  background: #d1fae5;
}

.metric-status.warning {
  color: #b45309;
  background: #fef3c7;
}

.metric-status.neutral {
  color: #475569;
  background: #f1f5f9;
}

.metric-card p {
  margin: 16px 0 6px;
  color: #64748b;
  font-size: 13px;
}

.metric-card strong {
  display: block;
  font-size: 26px;
  color: #0f172a;
}

.metric-card small {
  display: block;
  margin-top: 8px;
  color: #94a3b8;
  line-height: 1.5;
}

@media (max-width: 1280px) {
  .metric-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .metric-grid {
    grid-template-columns: 1fr;
  }
}
</style>
