<template>
  <section class="metric-band" aria-label="核心指标">
    <button
      v-for="metric in metrics"
      :key="metric.label"
      class="metric-item"
      type="button"
      @click="$emit('navigate', metric.route)"
    >
      <span :class="['metric-icon', `metric-icon--${metric.icon}`]">
        <svg v-if="metric.icon === 'mention'" viewBox="0 0 24 24" aria-hidden="true">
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
        <i :class="`is-${metric.metaTone}`">{{ metric.meta }}</i>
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
  overflow: hidden;
  border: 1px solid var(--lq-color-border);
  border-radius: var(--lq-radius-lg);
  background: var(--lq-color-surface);
  box-shadow: var(--lq-shadow-xs);
}

.metric-item {
  position: relative;
  min-width: 0;
  min-height: 118px;
  display: grid;
  grid-template-columns: 42px minmax(0, 1fr) 16px;
  align-items: center;
  gap: 13px;
  padding: 18px 20px;
  border: 0;
  border-right: 1px solid var(--lq-color-border);
  background: transparent;
  text-align: left;
  cursor: pointer;
  transition: background var(--lq-transition-fast);
}

.metric-item:last-child {
  border-right: 0;
}

.metric-item:hover {
  background: #fafbff;
}

.metric-icon {
  width: 42px;
  height: 42px;
  display: grid;
  place-items: center;
  border-radius: 13px;
  background: var(--lq-color-primary-soft);
  color: var(--lq-color-primary);
}

.metric-icon--recommend {
  background: #f1efff;
  color: var(--lq-color-violet);
}

.metric-icon--brand {
  background: var(--lq-color-cyan-soft);
  color: #0f9bb4;
}

.metric-icon--alert {
  background: var(--lq-color-warning-soft);
  color: var(--lq-color-warning);
}

.metric-icon svg {
  width: 20px;
  height: 20px;
}

.metric-copy {
  min-width: 0;
  display: block;
}

.metric-copy small,
.metric-copy strong,
.metric-copy i {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.metric-copy small {
  color: var(--lq-color-text-secondary);
  font-size: 12px;
  font-weight: 650;
}

.metric-copy strong {
  margin: 5px 0 4px;
  color: var(--lq-color-text);
  font-size: 25px;
  line-height: 1.08;
  letter-spacing: -0.02em;
}

.metric-copy i {
  color: var(--lq-color-text-muted);
  font-size: 11px;
  font-style: normal;
}

.metric-copy i.is-success {
  color: var(--lq-color-success);
}

.metric-copy i.is-danger {
  color: var(--lq-color-danger);
}

.metric-copy i.is-primary {
  color: var(--lq-color-primary);
}

.metric-arrow {
  width: 15px;
  height: 15px;
  color: #b5bdcc;
  transition:
    color var(--lq-transition-fast),
    transform var(--lq-transition-fast);
}

.metric-item:hover .metric-arrow {
  color: var(--lq-color-primary);
  transform: translateX(2px);
}

@media (max-width: 1060px) {
  .metric-band {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .metric-item:nth-child(2) {
    border-right: 0;
  }

  .metric-item:nth-child(-n + 2) {
    border-bottom: 1px solid var(--lq-color-border);
  }
}

@media (max-width: 620px) {
  .metric-band {
    grid-template-columns: 1fr;
  }

  .metric-item,
  .metric-item:nth-child(2) {
    min-height: 102px;
    border-right: 0;
    border-bottom: 1px solid var(--lq-color-border);
  }

  .metric-item:last-child {
    border-bottom: 0;
  }
}
</style>
