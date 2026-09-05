<template>
  <section class="dashboard-panel activity-panel">
    <header class="panel-head">
      <div>
        <div class="panel-eyebrow">
          <span class="eyebrow-dot"></span>
          <span>RECENT WORKFLOW · 内容运营流</span>
        </div>
        <h2>最新内容生产与分发动态</h2>
        <p>全渠道文章生成、合规审核与投喂回测进展</p>
      </div>
      <button class="view-all-btn" type="button" @click="$emit('navigate', '/workspace/articles')">
        进入工坊 →
      </button>
    </header>

    <div v-if="items.length" class="activity-list">
      <div
        v-for="item in items"
        :key="item.id"
        class="activity-item"
        @click="$emit('navigate', '/workspace/articles')"
      >
        <div class="activity-icon-wrap">
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z" />
            <polyline points="14 2 14 8 20 8" />
            <line x1="16" y1="13" x2="8" y2="13" />
            <line x1="16" y1="17" x2="8" y2="17" />
          </svg>
        </div>
        <div class="activity-copy">
          <strong>{{ item.title }}</strong>
          <small>{{ item.platform }} · {{ item.time }}</small>
        </div>
        <span class="status-pill" :class="`pill-${item.statusClass || 'neutral'}`">
          {{ item.status }}
        </span>
      </div>
    </div>

    <div v-else class="activity-empty">
      <div class="empty-icon-wrap">
        <svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="#64748B" stroke-width="2">
          <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z" />
        </svg>
      </div>
      <strong>暂无内容动态</strong>
      <p>前往「GEO 内容工坊」生成并分发第一篇结构化事实知识文章！</p>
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

defineProps<{ items: ActivityItem[] }>()
defineEmits<{ (event: 'navigate', path: string): void }>()
</script>

<style scoped>
.activity-panel {
  padding: 24px 28px;
  background: #FFFFFF;
  border: 1px solid rgba(226, 232, 240, 0.9);
  border-radius: 18px;
  box-shadow: 0 4px 20px -2px rgba(15, 23, 42, 0.04);
}

.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 14px;
  margin-bottom: 18px;
}

.panel-eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  color: #0F766E;
  font-size: 11px;
  font-weight: 850;
  letter-spacing: 0.08em;
  margin-bottom: 4px;
}

.eyebrow-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #10B981;
  box-shadow: 0 0 6px #10B981;
}

.panel-head h2 {
  margin: 0 0 4px;
  color: #0F172A;
  font-size: 17px;
  font-weight: 850;
  letter-spacing: -0.015em;
}

.panel-head p {
  margin: 0;
  color: #64748B;
  font-size: 12.5px;
}

.view-all-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 12px;
  border-radius: 9999px;
  background: #F1F5F9;
  border: 1px solid #E2E8F0;
  color: #0F766E;
  font-size: 12px;
  font-weight: 750;
  cursor: pointer;
  transition: all var(--lq-transition-fast);
}

.view-all-btn:hover {
  background: #0F766E;
  color: #FFFFFF;
  border-color: #0F766E;
}

.activity-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.activity-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  border-radius: 12px;
  background: #FFFFFF;
  border: 1px solid #E2E8F0;
  cursor: pointer;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.03);
  transition: all var(--lq-transition-fast);
}

.activity-item:hover {
  border-color: #CBD5E1;
  background: #F8FAFC;
  transform: translateY(-1px);
}

.activity-icon-wrap {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  background: #F0FDFA;
  border: 1px solid #CCFBF1;
  color: #0F766E;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.activity-copy {
  flex: 1;
  min-width: 0;
}

.activity-copy strong {
  display: block;
  font-size: 13px;
  font-weight: 750;
  color: #0F172A;
  margin-bottom: 2px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.activity-copy small {
  display: block;
  font-size: 11.5px;
  color: #64748B;
}

.status-pill {
  font-size: 11px;
  padding: 3px 8px;
  border-radius: 9999px;
  font-weight: 700;
  flex-shrink: 0;
}

.pill-success { background: #ECFDF5; color: #059669; border: 1px solid #A7F3D0; }
.pill-warning { background: #FFFBEB; color: #D97706; border: 1px solid #FDE68A; }
.pill-neutral { background: #F1F5F9; color: #475569; border: 1px solid #E2E8F0; }

.activity-empty {
  min-height: 180px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 24px;
}

.empty-icon-wrap {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  background: #F8FAFC;
  border: 1px solid #E2E8F0;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 10px;
}

.activity-empty strong {
  color: #0F172A;
  font-size: 13.5px;
  font-weight: 750;
  margin-bottom: 4px;
}

.activity-empty p {
  color: #64748B;
  font-size: 12px;
  margin: 0;
}
</style>
