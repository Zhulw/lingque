<template>
  <div class="dashboard-metrics-grid">
    <div
      v-for="item in metrics"
      :key="item.label"
      class="metric-card"
      :class="`metric-card--${item.icon || 'default'}`"
      @click="handleCardClick(item)"
    >
      <div class="metric-card__header">
        <div class="metric-card__title-row">
          <span class="metric-icon-orb" :class="`icon-${item.icon || 'default'}`">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2">
              <path v-for="p in getIconPath(item.icon)" :key="p" :d="p" />
            </svg>
          </span>
          <span class="metric-label">{{ item.label }}</span>
        </div>
        <span class="type-tag">{{ getTypeTag(item.icon) }}</span>
      </div>

      <div class="metric-card__body">
        <div class="metric-card__value">
          <span class="val-num">{{ item.value }}</span>
        </div>
        <div class="metric-card__sub">
          <span class="sub-pill" :class="`tone-${item.metaTone || 'neutral'}`">{{ item.meta }}</span>
        </div>
      </div>

      <div class="metric-card__footer">
        <span>{{ getTip(item.icon) }}</span>
        <span class="arrow-glyph">→</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
export interface DashboardMetricCardItem {
  label: string
  value: string | number
  meta: string
  metaTone?: string
  icon?: string
  route?: string
}

const props = defineProps<{ metrics: DashboardMetricCardItem[] }>()
const emit = defineEmits<{ (event: 'navigate', path: string): void }>()

function getIconPath(icon?: string): string[] {
  switch (icon) {
    case 'recommend':
      return ['M14 9V5a3 3 0 0 0-3-3l-4 9v11h11.28a2 2 0 0 0 2-1.7l1.38-9a2 2 0 0 0-2-2.3zM7 22H4a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2h3']
    case 'mention':
      return ['M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z']
    case 'keywords':
      return ['M12 2l3.09 6.26L22 9.27l-5 4.87 1.18 6.88L12 17.77l-6.18 3.25L7 14.14 2 9.27l6.91-1.01L12 2z']
    case 'conversion':
      return ['M23 6l-9.5 9.5-5-5L1 18', 'M17 6h6v6']
    default:
      return ['M12 2v20M17 5H9.5a3.5 3.5 0 0 0 0 7h5a3.5 3.5 0 0 1 0 7H6']
  }
}

function getTypeTag(icon?: string): string {
  switch (icon) {
    case 'recommend': return '推荐率'
    case 'mention': return '提及声量'
    case 'keywords': return '意图资产'
    case 'conversion': return '获客转化'
    default: return '核心'
  }
}

function getTip(icon?: string): string {
  switch (icon) {
    case 'recommend': return '查看多模型推荐诊断'
    case 'mention': return '查看品牌全网声量'
    case 'keywords': return '管理分层意图词库'
    case 'conversion': return '查看商业 ROI 归因'
    default: return '查看全景详情'
  }
}

function handleCardClick(item: DashboardMetricCardItem) {
  if (item.route) {
    emit('navigate', item.route)
  }
}
</script>

<style scoped>
.dashboard-metrics-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 22px;
}

@media (max-width: 1180px) {
  .dashboard-metrics-grid { grid-template-columns: repeat(2, 1fr); }
}

@media (max-width: 640px) {
  .dashboard-metrics-grid { grid-template-columns: 1fr; }
}

.metric-card {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  min-height: 140px;
  cursor: pointer;
  padding: 20px 22px;
  background: #FFFFFF;
  border: 1px solid #E2E8F0;
  border-radius: 14px;
  box-shadow: 0 1px 3px 0 rgba(15, 23, 42, 0.04), 0 1px 2px -1px rgba(15, 23, 42, 0.02);
  transition: all var(--lq-transition-fast);
}

.metric-card:hover {
  border-color: #CBD5E1;
  box-shadow: 0 8px 20px -2px rgba(15, 23, 42, 0.06);
  transform: translateY(-2px);
}

.metric-card__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.metric-card__title-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.metric-icon-orb {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.icon-recommend { background: #ECFDF5; color: #059669; border: 1px solid #A7F3D0; }
.icon-mention { background: #F0F9FF; color: #0284C7; border: 1px solid #BAE6FD; }
.icon-keywords { background: #EEF2FF; color: #4F46E5; border: 1px solid #C7D2FE; }
.icon-conversion { background: #FFFBEB; color: #D97706; border: 1px solid #FDE68A; }

.type-tag {
  font-size: 11px;
  padding: 2px 7px;
  border-radius: 6px;
  background: #F1F5F9;
  color: #475569;
  font-weight: 650;
}

.metric-label {
  font-size: 13px;
  font-weight: 650;
  color: #475569;
}

.metric-card__value {
  display: flex;
  align-items: baseline;
  gap: 4px;
  margin-bottom: 6px;
}

.val-num {
  font-size: 30px;
  font-weight: 850;
  color: #0F172A;
  line-height: 1.1;
  letter-spacing: -0.02em;
}

.metric-card__sub {
  margin-bottom: 12px;
}

.sub-pill {
  font-size: 12px;
  color: #64748B;
  display: inline-block;
}

.sub-pill.tone-success { color: #059669; font-weight: 650; }
.sub-pill.tone-primary { color: #4F46E5; font-weight: 650; }
.sub-pill.tone-warning { color: #D97706; font-weight: 650; }

.metric-card__footer {
  padding-top: 10px;
  border-top: 1px solid #F1F5F9;
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 11.5px;
  color: #64748B;
  font-weight: 550;
}

.arrow-glyph {
  color: #4F46E5;
  font-weight: 700;
  transition: transform 0.2s ease;
}

.metric-card:hover .arrow-glyph {
  transform: translateX(3px);
}
</style>
