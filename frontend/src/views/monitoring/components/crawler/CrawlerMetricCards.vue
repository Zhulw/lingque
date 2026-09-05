<template>
  <div class="metric-grid">
    <div class="metric-card workspace-jade-card">
      <div class="metric-card__head">
        <div class="metric-card__icon-wrap">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#C28E20" stroke-width="2"><path d="M9 11l3 3L22 4"/><path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11"/></svg>
        </div>
        <span class="seal-mark">务</span>
      </div>
      <div class="metric-card__title">累计抓取任务</div>
      <div class="metric-card__value">
        <span class="val-num">{{ totalTasks }}</span>
        <span class="val-unit">次</span>
      </div>
      <div class="metric-card__footer">
        <span>多引擎全网调度</span>
        <span class="trend-text">覆盖 7 大主流模型</span>
      </div>
    </div>

    <div class="metric-card workspace-jade-card">
      <div class="metric-card__head">
        <div class="metric-card__icon-wrap icon-wrap--success">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#BE123C" stroke-width="2"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
        </div>
        <span class="seal-mark seal-mark--success">录</span>
      </div>
      <div class="metric-card__title">总收录次数</div>
      <div class="metric-card__value">
        <span class="val-num text-success">{{ totalIndexed }}</span>
        <span class="val-unit">次引用</span>
      </div>
      <div class="metric-card__footer">
        <span>AI 答案正面提及</span>
        <span class="trend-text text-success">权威信源沉淀</span>
      </div>
    </div>

    <div class="metric-card workspace-jade-card">
      <div class="metric-card__head">
        <div class="metric-card__icon-wrap icon-wrap--danger">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#EF4444" stroke-width="2"><circle cx="12" cy="12" r="10"/><line x1="15" y1="9" x2="9" y2="15"/><line x1="9" y1="9" x2="15" y2="15"/></svg>
        </div>
        <span class="seal-mark seal-mark--danger">缺</span>
      </div>
      <div class="metric-card__title">总未收录问题</div>
      <div class="metric-card__value">
        <span class="val-num text-danger">{{ totalNotIndexed }}</span>
        <span class="val-unit">个缺口</span>
      </div>
      <div class="metric-card__footer">
        <span>待 GEO 优化突破</span>
        <span class="trend-text text-danger">自动转化文章</span>
      </div>
    </div>

    <div class="metric-card workspace-jade-card">
      <div class="metric-card__head">
        <div class="metric-card__icon-wrap icon-wrap--gold">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#B8860B" stroke-width="2"><path d="M21.21 15.89A10 10 0 1 1 8 2.83"/><path d="M22 12A10 10 0 0 0 12 2v10z"/></svg>
        </div>
        <span class="seal-mark seal-mark--gold">率</span>
      </div>
      <div class="metric-card__title">平均收录覆盖率</div>
      <div class="metric-card__value">
        <span class="val-num text-gold">{{ avgCoverage }}%</span>
      </div>
      <div class="metric-card__footer">
        <span>全网答案占位率</span>
        <span class="trend-text">实时巡检中</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  totalTasks: number
  totalIndexed: number
  totalNotIndexed: number
  avgCoverage: string
}>()
</script>

<style scoped>
.metric-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 20px;
}

@media (max-width: 1100px) {
  .metric-grid { grid-template-columns: repeat(2, 1fr); }
}

@media (max-width: 600px) {
  .metric-grid { grid-template-columns: 1fr; }
}

.metric-card__head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.metric-card__icon-wrap {
  width: 34px;
  height: 34px;
  border-radius: 8px;
  background: #FFFBEB;
  display: flex;
  align-items: center;
  justify-content: center;
}

.icon-wrap--success { background: #FFFBEB; }
.icon-wrap--danger { background: rgba(239, 68, 68, 0.15); }
.icon-wrap--gold { background: #FFFBEB; }

.seal-mark--success { border-color: rgba(194, 142, 32, 0.4); color: #BE123C; background: #FFFBEB; }
.seal-mark--danger { border-color: rgba(239, 68, 68, 0.4); color: #EF4444; background: rgba(239, 68, 68, 0.15); }
.seal-mark--gold { border-color: rgba(194, 142, 32, 0.4); color: #B8860B; background: #FFFBEB; }

.metric-card__title {
  font-size: 12.5px;
  font-weight: 600;
  color: #94A3B8;
  margin-bottom: 4px;
}

.metric-card__value {
  display: flex;
  align-items: baseline;
  gap: 6px;
  margin-bottom: 12px;
}

.val-num {
  font-size: 28px;
  font-weight: 900;
  color: #0F172A;
  line-height: 1;
  letter-spacing: -0.02em;
}

.val-unit {
  font-size: 12px;
  font-weight: 600;
  color: #64748B;
}

.text-success { color: #BE123C; }
.text-danger { color: #EF4444; }
.text-gold { color: #B8860B; }

.metric-card__footer {
  padding-top: 10px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 11px;
  color: #64748B;
}

.trend-text { font-weight: 600; color: #94A3B8; }
</style>
