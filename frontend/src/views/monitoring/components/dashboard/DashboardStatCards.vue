<template>
  <div class="stat-cards-grid">
    <div class="stat-card stat-card--score">
      <div class="stat-card__head">
        <span class="stat-icon-wrap">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#be123c" stroke-width="2"><path d="M12 2l3.09 6.26L22 9.27l-5 4.87 1.18 6.88L12 17.77l-6.18 3.25L7 14.14 2 9.27l6.91-1.01L12 2z"/></svg>
        </span>
        <span class="seal-mark">分</span>
      </div>
      <div class="stat-card__title">灵雀 GEO 指数</div>
      <div class="stat-card__value">
        <span class="val-num">{{ latestScore || '--' }}</span>
        <span class="val-unit">分</span>
      </div>
      <div class="stat-card__footer">
        <span>基于 {{ latestRun?.totalJobs || 0 }} 次真实引擎查询</span>
        <span class="badge-sub">真实可证</span>
      </div>
    </div>

    <div class="stat-card stat-card--mention">
      <div class="stat-card__head">
        <span class="stat-icon-wrap icon-wrap--azure">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#1d4ed8" stroke-width="2"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg>
        </span>
        <span class="seal-mark seal-mark--azure">提</span>
      </div>
      <div class="stat-card__title">全网品牌提及率</div>
      <div class="stat-card__value">
        <span class="val-num text-azure">{{ formatRate(latestRun?.brandMentionRate) }}%</span>
      </div>
      <div class="stat-card__footer">
        <span>AI 答案出现频次</span>
        <span class="badge-sub text-azure">正面声量</span>
      </div>
    </div>

    <div class="stat-card stat-card--recommend">
      <div class="stat-card__head">
        <span class="stat-icon-wrap icon-wrap--emerald">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#15803d" stroke-width="2"><path d="M14 9V5a3 3 0 0 0-3-3l-4 9v11h11.28a2 2 0 0 0 2-1.7l1.38-9a2 2 0 0 0-2-2.3zM7 22H4a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2h3"/></svg>
        </span>
        <span class="seal-mark seal-mark--emerald">荐</span>
      </div>
      <div class="stat-card__title">AI 首位推荐率</div>
      <div class="stat-card__value">
        <span class="val-num text-emerald">{{ formatRate(latestRun?.recommendRate) }}%</span>
      </div>
      <div class="stat-card__footer">
        <span>首选服务商占比</span>
        <span class="badge-sub text-emerald">高转化位</span>
      </div>
    </div>

    <div class="stat-card stat-card--total">
      <div class="stat-card__head">
        <span class="stat-icon-wrap icon-wrap--gold">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#c28e20" stroke-width="2"><path d="M22 12h-4l-3 9L9 3l-3 9H2"/></svg>
        </span>
        <span class="seal-mark seal-mark--gold">测</span>
      </div>
      <div class="stat-card__title">累计检测任务</div>
      <div class="stat-card__value">
        <span class="val-num text-gold">{{ total }}</span>
        <span class="val-unit">次</span>
      </div>
      <div class="stat-card__footer">
        <span>历史检测全景沉淀</span>
        <span class="badge-sub text-gold">持续追踪</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { VisibilityRun } from '@/api/visibility'
import { formatRate } from '../../utils'

defineProps<{
  latestRun: VisibilityRun | null
  latestScore: string
  total: number
}>()
</script>

<style scoped>
.stat-cards-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 22px;
}

@media (max-width: 1100px) {
  .stat-cards-grid { grid-template-columns: repeat(2, 1fr); }
}

@media (max-width: 600px) {
  .stat-cards-grid { grid-template-columns: 1fr; }
}

.stat-card {
  background: var(--lq-color-surface);
  border: 1px solid var(--lq-color-border);
  border-radius: 16px;
  padding: 18px 20px;
  box-shadow: 0 4px 16px rgba(6, 78, 67, 0.04);
  transition: all 0.22s cubic-bezier(0.22, 1, 0.36, 1);
  display: flex;
  flex-direction: column;
  position: relative;
  overflow: hidden;
}

.stat-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 3px;
  background: #be123c;
}

.stat-card--mention::before { background: #1d4ed8; }
.stat-card--recommend::before { background: #15803d; }
.stat-card--total::before { background: #c28e20; }

.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 10px 24px -4px rgba(6, 78, 67, 0.1);
  border-color: rgba(14, 124, 107, 0.3);
}

.stat-card__head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.stat-icon-wrap {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: #e6f6f3;
  display: flex;
  align-items: center;
  justify-content: center;
}

.icon-wrap--azure { background: #fdf3f4; }
.icon-wrap--emerald { background: #f0fdf4; }
.icon-wrap--gold { background: #fef8eb; }

.seal-mark {
  font-family: var(--lq-font-serif);
  font-size: 11px;
  font-weight: 800;
  width: 20px;
  height: 20px;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid rgba(14, 124, 107, 0.35);
  color: #be123c;
  background: #e6f6f3;
}

.seal-mark--azure { border-color: rgba(2, 132, 199, 0.35); color: #1d4ed8; background: #fdf3f4; }
.seal-mark--emerald { border-color: rgba(5, 150, 105, 0.35); color: #15803d; background: #f0fdf4; }
.seal-mark--gold { border-color: rgba(194, 142, 32, 0.35); color: #c28e20; background: #fef8eb; }

.stat-card__title {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--lq-color-text-secondary);
  margin-bottom: 4px;
}

.stat-card__value {
  display: flex;
  align-items: baseline;
  gap: 6px;
  margin-bottom: 12px;
}

.val-num {
  font-size: 28px;
  font-weight: 900;
  color: var(--lq-color-text);
  line-height: 1;
  letter-spacing: -0.02em;
}

.val-unit {
  font-size: 13px;
  font-weight: 600;
  color: var(--lq-color-text-muted);
}

.text-azure { color: #1d4ed8; }
.text-emerald { color: #15803d; }
.text-gold { color: #c28e20; }

.stat-card__footer {
  padding-top: 10px;
  border-top: 1px solid var(--lq-color-border-subtle);
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 11px;
  color: var(--lq-color-text-muted);
}

.badge-sub {
  font-weight: 600;
  color: #be123c;
}
</style>
