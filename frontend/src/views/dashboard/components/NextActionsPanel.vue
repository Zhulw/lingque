<template>
  <section class="dashboard-panel actions-panel">
    <header class="panel-head">
      <div>
        <span class="panel-eyebrow">NEXT BEST ACTION</span>
        <h2>今天最值得做的事</h2>
        <p>灵雀 AI 顾问已按影响力与紧迫度排序</p>
      </div>
      <span v-if="actions.length" class="action-count">{{ actions.length }}</span>
    </header>

    <div v-if="actions.length" class="action-list">
      <button
        v-for="item in actions"
        :key="item.title"
        type="button"
        @click="$emit('navigate', item.route)"
      >
        <span :class="['action-marker', `is-${item.level}`]"></span>
        <span class="action-copy">
          <strong>{{ item.title }}</strong>
          <small>{{ item.desc }}</small>
        </span>
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M9 6l6 6-6 6" />
        </svg>
      </button>
    </div>

    <div v-else class="action-empty">
      <span>
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M5 12.5l4 4L19 6.5" />
        </svg>
      </span>
      <strong>当前没有紧急待办</strong>
      <p>系统会根据真实运营数据自动生成提醒。</p>
    </div>
  </section>
</template>

<script setup lang="ts">
type NextAction = {
  title: string
  desc: string
  level: string
  route: string
}

defineProps<{
  actions: NextAction[]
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

.actions-panel {
  min-height: 262px;
}

.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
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
}

.panel-head p {
  margin: 5px 0 0;
  color: var(--lq-color-text-muted);
  font-size: 12px;
}

.action-count {
  min-width: 28px;
  height: 28px;
  display: grid;
  place-items: center;
  border-radius: 9px;
  background: var(--lq-color-danger-soft);
  color: var(--lq-color-danger);
  font-size: 12px;
  font-weight: 750;
}

.action-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 16px;
}

.action-list button {
  min-width: 0;
  display: grid;
  grid-template-columns: 8px minmax(0, 1fr) 16px;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 10px;
  border: 1px solid transparent;
  border-radius: 11px;
  background: var(--lq-color-surface-soft);
  text-align: left;
  cursor: pointer;
  transition:
    border-color var(--lq-transition-fast),
    background var(--lq-transition-fast);
}

.action-list button:hover {
  border-color: #dfe3ff;
  background: #fafaff;
}

.action-marker {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--lq-color-primary);
  box-shadow: 0 0 0 4px rgba(79, 91, 255, 0.08);
}

.action-marker.is-success {
  background: var(--lq-color-success);
  box-shadow: 0 0 0 4px rgba(16, 167, 123, 0.08);
}

.action-marker.is-warning {
  background: var(--lq-color-warning);
  box-shadow: 0 0 0 4px rgba(213, 139, 23, 0.09);
}

.action-marker.is-danger {
  background: var(--lq-color-danger);
  box-shadow: 0 0 0 4px rgba(223, 77, 90, 0.09);
}

.action-copy {
  min-width: 0;
}

.action-copy strong,
.action-copy small {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.action-copy strong {
  color: var(--lq-color-text);
  font-size: 12px;
}

.action-copy small {
  margin-top: 3px;
  color: var(--lq-color-text-muted);
  font-size: 10px;
}

.action-list button > svg {
  width: 14px;
  height: 14px;
  color: #b5bdcc;
}

.action-empty {
  min-height: 164px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  text-align: center;
}

.action-empty > span {
  width: 42px;
  height: 42px;
  display: grid;
  place-items: center;
  border-radius: 14px;
  background: var(--lq-color-success-soft);
  color: var(--lq-color-success);
}

.action-empty svg {
  width: 22px;
  height: 22px;
}

.action-empty strong {
  margin-top: 11px;
  color: var(--lq-color-text-secondary);
  font-size: 12px;
}

.action-empty p {
  margin: 5px 0 0;
  color: var(--lq-color-text-muted);
  font-size: 10px;
}
</style>
