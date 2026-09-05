<template>
  <section class="dashboard-panel actions-panel">
    <header class="panel-head">
      <div>
        <div class="panel-eyebrow">
          <span class="eyebrow-dot"></span>
          <span>NEXT BEST ACTIONS · 智能增长建议</span>
        </div>
        <h2>今日优先执行建议</h2>
        <p>灵雀 GEO 顾问根据真实全网监测已完成排序</p>
      </div>
      <span v-if="actions.length" class="action-count">{{ actions.length }} 项待办</span>
    </header>

    <div v-if="actions.length" class="action-list">
      <div
        v-for="item in actions"
        :key="item.title"
        class="action-item"
        @click="$emit('navigate', item.route)"
      >
        <span class="action-marker" :class="`is-${item.level}`"></span>
        <div class="action-copy">
          <strong>{{ item.title }}</strong>
          <small>{{ item.desc }}</small>
        </div>
        <span class="action-arrow">→</span>
      </div>
    </div>

    <div v-else class="action-empty">
      <div class="empty-icon-pill">✓</div>
      <strong>当前无紧急待办项</strong>
      <p>系统已完成本轮意图诊断，新数据生成后将实时更新任务清单。</p>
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

defineProps<{ actions: NextAction[] }>()
defineEmits<{ (event: 'navigate', path: string): void }>()
</script>

<style scoped>
.actions-panel {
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

.action-count {
  font-size: 11.5px;
  font-weight: 750;
  padding: 3px 10px;
  border-radius: 9999px;
  background: #EEF2FF;
  border: 1px solid #C7D2FE;
  color: #4338CA;
}

.action-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.action-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 13px 16px;
  border-radius: 12px;
  background: #FFFFFF;
  border: 1px solid #E2E8F0;
  cursor: pointer;
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.03);
  transition: all var(--lq-transition-fast);
}

.action-item:hover {
  border-color: #0F766E;
  background: #F8FAFC;
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(15, 118, 110, 0.1);
}

.action-marker {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #4338CA;
  flex-shrink: 0;
}

.action-marker.is-danger, .action-marker.is-p0 { background: #DC2626; box-shadow: 0 0 6px rgba(220, 38, 38, 0.4); }
.action-marker.is-warning, .action-marker.is-p1 { background: #D97706; box-shadow: 0 0 6px rgba(217, 119, 6, 0.4); }
.action-marker.is-success { background: #059669; box-shadow: 0 0 6px rgba(5, 150, 105, 0.4); }

.action-copy {
  flex: 1;
  min-width: 0;
}

.action-copy strong {
  display: block;
  font-size: 13.5px;
  font-weight: 750;
  color: #0F172A;
  margin-bottom: 2px;
}

.action-copy small {
  display: block;
  font-size: 12px;
  color: #64748B;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.action-arrow {
  color: #94A3B8;
  font-weight: 700;
  transition: transform 0.2s ease, color 0.2s ease;
}

.action-item:hover .action-arrow {
  color: #0F766E;
  transform: translateX(3px);
}

.action-empty {
  min-height: 180px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 24px;
}

.empty-icon-pill {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  background: #ECFDF5;
  border: 1px solid #A7F3D0;
  color: #059669;
  font-size: 18px;
  font-weight: 900;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 10px;
}

.action-empty strong {
  color: #0F172A;
  font-size: 13.5px;
  font-weight: 750;
  margin-bottom: 4px;
}

.action-empty p {
  color: #64748B;
  font-size: 12px;
  margin: 0;
}
</style>
