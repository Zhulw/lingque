<template>
  <section class="dashboard-panel platform-panel">
    <header class="panel-head">
      <div>
        <span class="panel-eyebrow">PLATFORM SIGNAL</span>
        <h2>AI 平台表现</h2>
        <p>按最近推荐率横向比较</p>
      </div>
    </header>

    <div v-if="platforms.length" class="platform-list">
      <div v-for="platform in platforms" :key="platform.name" class="platform-item">
        <span class="platform-icon">{{ platform.icon }}</span>
        <span class="platform-copy">
          <strong>{{ platform.name }}</strong>
          <small>提及率 {{ formatRate(platform.mentionRate) }}</small>
        </span>
        <span class="platform-bar">
          <i :style="{ width: `${clampRate(platform.recommendRate)}%` }"></i>
        </span>
        <b>{{ formatRate(platform.recommendRate) }}</b>
      </div>
    </div>

    <div v-else class="platform-empty">
      <span>
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M4 18V9M9 18V5M14 18v-7M19 18V3" />
          <path d="M3 21h18" />
        </svg>
      </span>
      <strong>暂无平台对比数据</strong>
      <p>监测多个 AI 平台后将自动生成排名。</p>
    </div>
  </section>
</template>

<script setup lang="ts">
import type { DashboardPlatformItem } from '@/api/dashboard'

defineProps<{
  platforms: DashboardPlatformItem[]
}>()

function clampRate(value: number) {
  return Math.max(0, Math.min(100, value))
}

function formatRate(value: number) {
  return `${Number(value.toFixed(1))}%`
}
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

.platform-panel {
  min-height: 288px;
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

.platform-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 18px;
}

.platform-item {
  display: grid;
  grid-template-columns: 34px minmax(86px, 0.8fr) minmax(90px, 1.3fr) 45px;
  align-items: center;
  gap: 10px;
}

.platform-icon {
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  border: 1px solid #e4e7ff;
  border-radius: 11px;
  background: #fafaff;
  color: var(--lq-color-primary);
  font-size: 12px;
  font-weight: 750;
}

.platform-copy {
  min-width: 0;
}

.platform-copy strong,
.platform-copy small {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.platform-copy strong {
  color: var(--lq-color-text);
  font-size: 12px;
}

.platform-copy small {
  margin-top: 3px;
  color: var(--lq-color-text-muted);
  font-size: 9px;
}

.platform-bar {
  height: 7px;
  overflow: hidden;
  border-radius: 999px;
  background: #edf0f5;
}

.platform-bar i {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, var(--lq-color-primary), var(--lq-color-violet));
  transition: width 0.6s ease;
}

.platform-item b {
  color: var(--lq-color-text);
  font-size: 12px;
  text-align: right;
}

.platform-empty {
  min-height: 190px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  text-align: center;
}

.platform-empty > span {
  width: 44px;
  height: 44px;
  display: grid;
  place-items: center;
  border-radius: 14px;
  background: var(--lq-color-primary-soft);
  color: var(--lq-color-primary);
}

.platform-empty svg {
  width: 23px;
  height: 23px;
}

.platform-empty strong {
  margin-top: 11px;
  color: var(--lq-color-text-secondary);
  font-size: 12px;
}

.platform-empty p {
  margin: 5px 0 0;
  color: var(--lq-color-text-muted);
  font-size: 10px;
}

@media (max-width: 520px) {
  .platform-item {
    grid-template-columns: 34px minmax(0, 1fr) 45px;
  }

  .platform-bar {
    display: none;
  }
}
</style>
