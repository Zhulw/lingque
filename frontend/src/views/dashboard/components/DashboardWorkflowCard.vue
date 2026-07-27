<template>
  <section class="dashboard-panel workflow-panel">
    <header class="panel-head">
      <div>
        <span class="panel-eyebrow">GEO GROWTH LOOP</span>
        <h2>GEO 运营闭环</h2>
        <p>五个阶段的数据与任务状态</p>
      </div>
      <button class="text-button" type="button" @click="$emit('navigate', '/workspace/monitoring')">
        查看监测
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M9 6l6 6-6 6" />
        </svg>
      </button>
    </header>

    <div class="workflow">
      <button
        v-for="(step, index) in steps"
        :key="step.phase"
        class="workflow-step"
        type="button"
        @click="$emit('navigate', step.route)"
      >
        <span class="step-topline">
          <i>{{ String(index + 1).padStart(2, '0') }}</i>
          {{ step.phase }}
        </span>

        <span :class="['step-icon', `is-${step.icon}`]">
          <svg v-if="step.icon === 'identity'" viewBox="0 0 24 24" aria-hidden="true">
            <circle cx="12" cy="8" r="3.2" />
            <path d="M5.5 19c.7-3.5 3-5.3 6.5-5.3s5.8 1.8 6.5 5.3" />
          </svg>
          <svg v-else-if="step.icon === 'assets'" viewBox="0 0 24 24" aria-hidden="true">
            <path d="M5 4h10l4 4v12H5z" />
            <path d="M14 4v5h5M8 13h8M8 16h6" />
          </svg>
          <svg v-else-if="step.icon === 'sources'" viewBox="0 0 24 24" aria-hidden="true">
            <circle cx="6" cy="12" r="2.3" />
            <circle cx="18" cy="6" r="2.3" />
            <circle cx="18" cy="18" r="2.3" />
            <path d="M8.1 10.9l7.8-3.8M8.1 13.1l7.8 3.8" />
          </svg>
          <svg v-else-if="step.icon === 'publish'" viewBox="0 0 24 24" aria-hidden="true">
            <path d="M12 17V4" />
            <path d="M7 9l5-5 5 5" />
            <path d="M5 14v6h14v-6" />
          </svg>
          <svg v-else viewBox="0 0 24 24" aria-hidden="true">
            <path d="M4 18V9M9 18V5M14 18v-7M19 18V3" />
            <path d="M3 21h18" />
          </svg>
        </span>

        <strong>{{ step.title }}</strong>
        <b>{{ step.value }}</b>
        <small>{{ step.note }}</small>

        <svg class="step-arrow" viewBox="0 0 24 24" aria-hidden="true">
          <path d="M9 6l6 6-6 6" />
        </svg>
      </button>
    </div>
  </section>
</template>

<script setup lang="ts">
type WorkflowStep = {
  phase: string
  title: string
  value: string
  note: string
  icon: string
  route: string
}

defineProps<{
  steps: WorkflowStep[]
}>()

defineEmits<{
  (event: 'navigate', path: string): void
}>()
</script>

<style scoped>
.dashboard-panel {
  min-width: 0;
  padding: 21px 22px;
  border: 1px solid var(--lq-color-border);
  border-radius: var(--lq-radius-lg);
  background: var(--lq-color-surface);
  box-shadow: var(--lq-shadow-xs);
}

.workflow-panel {
  min-height: 262px;
}

.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
}

.panel-eyebrow {
  color: var(--lq-color-primary);
  font-size: 10px;
  font-weight: 760;
  letter-spacing: 0.14em;
}

.panel-head h2 {
  margin: 5px 0 0;
  color: var(--lq-color-text);
  font-size: 18px;
  line-height: 1.25;
  letter-spacing: -0.015em;
}

.panel-head p {
  margin: 5px 0 0;
  color: var(--lq-color-text-muted);
  font-size: 12px;
}

.text-button {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 5px 0;
  border: 0;
  background: transparent;
  color: var(--lq-color-primary);
  font-size: 11px;
  font-weight: 700;
  cursor: pointer;
}

.text-button svg {
  width: 14px;
  height: 14px;
}

.workflow {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 10px;
  margin-top: 18px;
}

.workflow-step {
  position: relative;
  min-width: 0;
  min-height: 155px;
  display: flex;
  align-items: flex-start;
  flex-direction: column;
  padding: 13px;
  border: 1px solid #e6e9f2;
  border-radius: 14px;
  background: linear-gradient(180deg, #fbfcff 0%, #ffffff 100%);
  text-align: left;
  cursor: pointer;
  transition:
    transform var(--lq-transition-fast),
    border-color var(--lq-transition-fast),
    box-shadow var(--lq-transition-fast);
}

.workflow-step:hover {
  z-index: 2;
  border-color: #cfd4ff;
  box-shadow: 0 9px 22px rgba(47, 57, 96, 0.08);
  transform: translateY(-2px);
}

.workflow-step:not(:last-child)::after {
  content: "";
  position: absolute;
  z-index: 3;
  top: 75px;
  right: -11px;
  width: 11px;
  height: 1px;
  background: #d9deea;
}

.step-topline {
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--lq-color-text-muted);
  font-size: 10px;
  font-weight: 650;
}

.step-topline i {
  color: var(--lq-color-primary);
  font-style: normal;
}

.step-icon {
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  margin: 10px 0;
  border-radius: 11px;
  background: var(--lq-color-primary-soft);
  color: var(--lq-color-primary);
}

.step-icon.is-assets {
  background: #f1efff;
  color: var(--lq-color-violet);
}

.step-icon.is-sources {
  background: var(--lq-color-cyan-soft);
  color: #0f9bb4;
}

.step-icon.is-publish {
  background: var(--lq-color-success-soft);
  color: var(--lq-color-success);
}

.step-icon.is-monitor {
  background: var(--lq-color-info-soft);
  color: var(--lq-color-info);
}

.step-icon svg {
  width: 17px;
  height: 17px;
}

.workflow-step strong,
.workflow-step b,
.workflow-step small {
  display: block;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.workflow-step strong {
  color: var(--lq-color-text);
  font-size: 12px;
}

.workflow-step b {
  margin-top: 5px;
  color: var(--lq-color-text);
  font-size: 14px;
}

.workflow-step small {
  margin-top: 4px;
  color: var(--lq-color-text-muted);
  font-size: 10px;
}

.step-arrow {
  position: absolute;
  right: 10px;
  bottom: 11px;
  width: 14px;
  height: 14px;
  color: #b4bccb;
}

.workflow-step:hover .step-arrow {
  color: var(--lq-color-primary);
}

@media (max-width: 760px) {
  .workflow {
    grid-template-columns: 1fr 1fr;
  }

  .workflow-step:not(:last-child)::after {
    display: none;
  }
}

@media (max-width: 480px) {
  .workflow {
    grid-template-columns: 1fr;
  }
}
</style>
