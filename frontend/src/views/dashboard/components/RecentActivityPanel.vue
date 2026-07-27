<template>
  <section class="dashboard-panel activity-panel">
    <header class="panel-head">
      <div>
        <span class="panel-eyebrow">RECENT ACTIVITY</span>
        <h2>最近内容动态</h2>
        <p>内容生成、审核与发布进度</p>
      </div>
      <button class="text-button" type="button" @click="$emit('navigate', '/workspace/articles')">
        查看全部
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M9 6l6 6-6 6" />
        </svg>
      </button>
    </header>

    <div v-if="items.length" class="activity-list">
      <button
        v-for="item in items"
        :key="item.id"
        type="button"
        @click="$emit('navigate', '/workspace/articles')"
      >
        <span class="activity-icon">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M5 4h10l4 4v12H5z" />
            <path d="M14 4v5h5M8 13h8M8 16h6" />
          </svg>
        </span>
        <span class="activity-copy">
          <strong>{{ item.title }}</strong>
          <small>{{ item.platform }} · {{ item.time }}</small>
        </span>
        <i :class="['activity-status', `is-${item.statusClass || 'neutral'}`]">
          {{ item.status }}
        </i>
      </button>
    </div>

    <div v-else class="activity-empty">
      <span>
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M5 4h10l4 4v12H5z" />
          <path d="M14 4v5h5M8 13h8M8 16h6" />
        </svg>
      </span>
      <strong>暂无内容动态</strong>
      <p>生成或上传内容后，状态会显示在这里。</p>
    </div>
  </section>
</template>

<script setup lang="ts">
type ActivityItem = {
  id: string | number
  title: string
  platform: string
  time: string
  status: string
  statusClass?: string
}

defineProps<{
  items: ActivityItem[]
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

.activity-panel {
  min-height: 288px;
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

.activity-list {
  display: flex;
  flex-direction: column;
  margin-top: 14px;
}

.activity-list button {
  min-width: 0;
  display: grid;
  grid-template-columns: 34px minmax(0, 1fr) auto;
  align-items: center;
  gap: 11px;
  min-height: 48px;
  padding: 7px 5px;
  border: 0;
  border-bottom: 1px solid #eef1f5;
  background: transparent;
  text-align: left;
  cursor: pointer;
}

.activity-list button:last-child {
  border-bottom: 0;
}

.activity-list button:hover .activity-copy strong {
  color: var(--lq-color-primary);
}

.activity-icon {
  width: 32px;
  height: 32px;
  display: grid;
  place-items: center;
  border-radius: 10px;
  background: var(--lq-color-primary-soft);
  color: var(--lq-color-primary);
}

.activity-icon svg {
  width: 16px;
  height: 16px;
}

.activity-copy {
  min-width: 0;
}

.activity-copy strong,
.activity-copy small {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.activity-copy strong {
  color: var(--lq-color-text);
  font-size: 12px;
  transition: color var(--lq-transition-fast);
}

.activity-copy small {
  margin-top: 3px;
  color: var(--lq-color-text-muted);
  font-size: 10px;
}

.activity-status {
  min-height: 23px;
  display: inline-flex;
  align-items: center;
  padding: 0 8px;
  border-radius: 999px;
  background: #f1f3f7;
  color: var(--lq-color-text-secondary);
  font-size: 10px;
  font-style: normal;
  font-weight: 650;
  white-space: nowrap;
}

.activity-status.is-success {
  background: var(--lq-color-success-soft);
  color: var(--lq-color-success);
}

.activity-status.is-warning {
  background: var(--lq-color-warning-soft);
  color: var(--lq-color-warning);
}

.activity-status.is-danger {
  background: var(--lq-color-danger-soft);
  color: var(--lq-color-danger);
}

.activity-empty {
  min-height: 190px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  text-align: center;
}

.activity-empty > span {
  width: 44px;
  height: 44px;
  display: grid;
  place-items: center;
  border-radius: 14px;
  background: var(--lq-color-primary-soft);
  color: var(--lq-color-primary);
}

.activity-empty svg {
  width: 22px;
  height: 22px;
}

.activity-empty strong {
  margin-top: 11px;
  color: var(--lq-color-text-secondary);
  font-size: 12px;
}

.activity-empty p {
  margin: 5px 0 0;
  color: var(--lq-color-text-muted);
  font-size: 10px;
}
</style>
