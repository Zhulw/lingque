<template>
  <section class="dashboard-panel platform-panel lq-card lq-card--glass">
    <header class="panel-head">
      <div>
        <span class="panel-eyebrow">AI ENGINE COVERAGE</span>
        <h2>AI 引擎覆盖率与推荐表现</h2>
        <p>评估主流 AI 搜索引擎的归因引述率与推荐位占比</p>
      </div>
      <div class="lq-badge lq-badge--violet">
        <span>全网 AI 网关</span>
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
        <b class="platform-score">{{ formatRate(platform.recommendRate) }}</b>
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
      <p>发起 AI 引擎监测任务后将自动计算各大模型推荐位分值。</p>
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
  padding: 24px;
  border-radius: var(--lq-radius-xl);
}

.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}

.platform-panel {
  min-height: 290px;
}

.panel-eyebrow {
  color: var(--lq-color-primary);
  font-size: 11px;
  font-weight: 760;
  letter-spacing: 0.14em;
}

.panel-head h2 {
  margin: 6px 0 0;
  color: var(--lq-color-text);
  font-size: 18px;
  font-weight: 760;
  line-height: 1.25;
}

.panel-head p {
  margin: 4px 0 0;
  color: var(--lq-color-text-muted);
  font-size: 13px;
}

.platform-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  margin-top: 20px;
}

.platform-item {
  display: grid;
  grid-template-columns: 38px minmax(90px, 0.8fr) minmax(90px, 1.3fr) 52px;
  align-items: center;
  gap: 12px;
  padding: 8px 12px;
  border-radius: var(--lq-radius-md);
  background: var(--lq-color-surface-soft);
  transition: background var(--lq-transition-fast);
}

.platform-item:hover {
  background: rgba(238, 242, 255, 0.6);
}

.platform-icon {
  width: 38px;
  height: 38px;
  display: grid;
  place-items: center;
  border: 1px solid var(--lq-color-border);
  border-radius: 12px;
  background: #ffffff;
  color: var(--lq-color-primary);
  font-size: 13px;
  font-weight: 800;
  box-shadow: var(--lq-shadow-xs);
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
  font-size: 13px;
  font-weight: 700;
}

.platform-copy small {
  margin-top: 2px;
  color: var(--lq-color-text-muted);
  font-size: 11px;
}

.platform-bar {
  height: 8px;
  overflow: hidden;
  border-radius: var(--lq-radius-full);
  background: #e2e8f0;
}

.platform-bar i {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: var(--lq-gradient-primary);
  transition: width 0.8s cubic-bezier(0.4, 0, 0.2, 1);
}

.platform-score {
  color: var(--lq-color-primary);
  font-size: 14px;
  font-weight: 760;
  text-align: right;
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
