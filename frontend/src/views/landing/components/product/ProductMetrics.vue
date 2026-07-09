<template>
  <div class="product-metrics">
    <div v-for="metric in productMetrics" :key="metric.label" class="metric-card">
      <strong>{{ metric.value }}</strong>
      <span>{{ metric.label }}</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { productMetrics } from '../../data/productCapabilities'
</script>

<style scoped>
.product-metrics {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-top: 30px;
}

.metric-card {
  padding: 16px 14px;
  border: 1px solid rgba(16, 32, 29, 0.09);
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.66);
  box-shadow: 0 14px 34px rgba(18, 36, 32, 0.05);
  transition:
    transform 0.2s ease,
    border-color 0.2s ease,
    box-shadow 0.2s ease;
}

.metric-card:hover {
  transform: translateY(-3px);
  border-color: rgba(15, 118, 110, 0.22);
  box-shadow: 0 18px 42px rgba(18, 36, 32, 0.08);
}

.metric-card strong {
  display: block;
  color: var(--landing-primary);
  font-size: 24px;
  line-height: 1;
  letter-spacing: -0.04em;
}

.metric-card span {
  display: block;
  margin-top: 8px;
  color: var(--landing-text-muted);
  font-size: 12px;
  font-weight: 800;
}

@media (max-width: 520px) {
  .product-metrics {
    grid-template-columns: 1fr;
    gap: 10px;
  }

  .metric-card {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .metric-card span {
    margin-top: 0;
  }
}
</style>
