<template>
  <section class="metric-band" aria-label="核心指标">
    <button
      v-for="metric in metrics"
      :key="metric.label"
      class="metric-item lq-card--hover"
      type="button"
      @click="$emit('navigate', metric.route)"
    >
      <span :class="['metric-icon', `metric-icon--${metric.icon}`]">
        <svg v-if="metric.icon === 'power'" viewBox="0 0 24 24" aria-hidden="true">
          <path d="M12 3v3M12 18v3M3 12h3M18 12h3" />
          <circle cx="12" cy="12" r="5" />
          <path d="m9.5 12 1.7 1.7 3.6-4" />
        </svg>
        <svg v-else-if="metric.icon === 'opportunity'" viewBox="0 0 24 24" aria-hidden="true">
          <path d="M4 18 9 13l3 3 7-9" />
          <path d="M14 7h5v5" />
        </svg>
        <svg v-else-if="metric.icon === 'conversion'" viewBox="0 0 24 24" aria-hidden="true">
          <path d="M4 5h16v14H4z" /><path d="M8 15l3-3 2 2 4-5" />
        </svg>
        <svg v-else-if="metric.icon === 'mention'" viewBox="0 0 24 24" aria-hidden="true">
          <path d="M4 5.5h16v11H8l-4 3z" />
          <path d="M8 9h8M8 13h5" />
        </svg>
        <svg v-else-if="metric.icon === 'recommend'" viewBox="0 0 24 24" aria-hidden="true">
          <path d="M8.5 11.5L11 4c.4-1.1 2-1 2.2.2l.5 4.3H19a2 2 0 0 1 2 2.4l-1.2 6A2 2 0 0 1 17.8 18H8.5z" />
          <path d="M4 10h4.5v8H4z" />
        </svg>
        <svg v-else-if="metric.icon === 'brand'" viewBox="0 0 24 24" aria-hidden="true">
          <circle cx="12" cy="8" r="3.2" />
          <path d="M5.5 19c.7-3.5 3-5.3 6.5-5.3s5.8 1.8 6.5 5.3" />
        </svg>
        <svg v-else viewBox="0 0 24 24" aria-hidden="true">
          <path d="M12 3a6 6 0 0 1 6 6v3l2 3H4l2-3V9a6 6 0 0 1 6-6z" />
          <path d="M9.5 18a2.5 2.5 0 0 0 5 0" />
        </svg>
      </span>

      <span class="metric-copy">
        <small>{{ metric.label }}</small>
        <strong>{{ metric.value }}</strong>
        <i :class="['metric-meta-pill', `is-${metric.metaTone}`]">{{ metric.meta }}</i>
      </span>

      <svg class="metric-arrow" viewBox="0 0 24 24" aria-hidden="true">
        <path d="M9 6l6 6-6 6" />
      </svg>
    </button>
  </section>
</template>

<script setup lang="ts">
type MetricCard = {
  label: string
  value: string
  meta: string
  metaTone: string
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
.metric-band {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.metric-item {
  position: relative;
  min-width: 0;
  min-height: 124px;
  display: grid;
  grid-template-columns: 46px minmax(0, 1fr) 18px;
  align-items: center;
  gap: 14px;
  padding: 20px 22px;
  border: 1px solid var(--lq-color-border);
  border-radius: var(--lq-radius-lg);
  background: var(--lq-gradient-card);
  box-shadow: var(--lq-shadow-xs);
  text-align: left;
  cursor: pointer;
  transition: transform var(--lq-transition-base), box-shadow var(--lq-transition-base), border-color var(--lq-transition-base);
}

.metric-item:hover {
  border-color: var(--lq-color-border-glow);
  box-shadow: var(--lq-shadow-md);
  transform: translateY(-2px);
}

.metric-icon {
  width: 46px;
  height: 46px;
  display: grid;
  place-items: center;
  border-radius: 14px;
  background: var(--lq-color-primary-soft);
  color: var(--lq-color-primary);
  box-shadow: 0 4px 12px rgba(79, 70, 229, 0.12);
}

.metric-icon--recommend {
  background: var(--lq-color-violet-soft);
  color: var(--lq-color-violet);
  box-shadow: 0 4px 12px rgba(124, 58, 237, 0.12);
}

.metric-icon--brand {
  background: var(--lq-color-cyan-soft);
  color: var(--lq-color-cyan);
  box-shadow: 0 4px 12px rgba(8, 145, 178, 0.12);
}

.metric-icon--power {
  background: #e7f8f3;
  color: #0b8b74;
  box-shadow: 0 4px 12px rgba(11, 139, 116, 0.12);
}

.metric-icon--opportunity {
  background: #fff6df;
  color: #bb7a12;
  box-shadow: 0 4px 12px rgba(187, 122, 18, 0.12);
}

.metric-icon--conversion {
  background: #eaf4ff;
  color: #2563a9;
  box-shadow: 0 4px 12px rgba(37, 99, 169, 0.12);
}

.metric-icon--alert {
  background: var(--lq-color-amber-soft);
  color: var(--lq-color-amber);
  box-shadow: 0 4px 12px rgba(217, 119, 6, 0.12);
}

.metric-icon svg {
  width: 22px;
  height: 22px;
}

.metric-copy {
  min-width: 0;
  display: block;
}

.metric-copy small {
  display: block;
  color: var(--lq-color-text-secondary);
  font-size: 13px;
  font-weight: 600;
  letter-spacing: -0.01em;
}

.metric-copy strong {
  display: block;
  margin: 4px 0 6px;
  color: var(--lq-color-text);
  font-size: 26px;
  font-weight: 760;
  line-height: 1.1;
  letter-spacing: -0.03em;
}

.metric-meta-pill {
  display: inline-block;
  font-style: normal;
  font-size: 12px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: var(--lq-radius-sm);
}

.metric-meta-pill.is-positive,
.metric-meta-pill.is-success {
  background: var(--lq-color-success-soft);
  color: var(--lq-color-success);
}

.metric-meta-pill.is-warning {
  background: var(--lq-color-warning-soft);
  color: var(--lq-color-warning);
}

.metric-meta-pill.is-negative,
.metric-meta-pill.is-danger {
  background: var(--lq-color-danger-soft);
  color: var(--lq-color-danger);
}

.metric-meta-pill.is-primary {
  background: var(--lq-color-primary-soft);
  color: var(--lq-color-primary);
}

.metric-meta-pill.is-neutral {
  background: #f1f5f5;
  color: #718087;
}

.metric-arrow {
  width: 18px;
  height: 18px;
  color: var(--lq-color-text-muted);
  transition: transform var(--lq-transition-fast), color var(--lq-transition-fast);
}

.metric-item:hover .metric-arrow {
  color: var(--lq-color-primary);
  transform: translateX(3px);
}

@media (max-width: 1120px) {
  .metric-band {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 600px) {
  .metric-band {
    grid-template-columns: 1fr;
  }
}
</style>
