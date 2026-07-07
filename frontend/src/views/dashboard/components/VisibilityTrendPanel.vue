<template>
  <section class="panel panel-large">
    <div class="section-head">
      <div>
        <span class="eyebrow">VISIBILITY SIGNAL</span>
        <h2>AI 可见度趋势</h2>
        <p>用于观察品牌在 AI 回答中的提及、推荐和语义占位变化。</p>
      </div>
      <div class="legend">
        <span><i class="teal"></i>提及率</span>
        <span><i class="gold"></i>推荐率</span>
      </div>
    </div>

    <div class="line-chart">
      <svg viewBox="0 0 640 220" preserveAspectRatio="none">
        <line class="grid-line" x1="0" y1="40" x2="640" y2="40"></line>
        <line class="grid-line" x1="0" y1="90" x2="640" y2="90"></line>
        <line class="grid-line" x1="0" y1="140" x2="640" y2="140"></line>
        <line class="grid-line" x1="0" y1="190" x2="640" y2="190"></line>
        <polyline class="line teal-line" :points="mentionPoints"></polyline>
        <polyline class="line gold-line" :points="recommendPoints"></polyline>
      </svg>
    </div>

    <div class="axis">
      <span v-for="date in trendDates" :key="date">{{ date }}</span>
    </div>
  </section>
</template>

<script setup lang="ts">
defineProps<{
  mentionPoints: string
  recommendPoints: string
  trendDates: string[]
}>()
</script>

<style scoped>
.panel {
  padding: 22px;
  border-radius: 26px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  box-shadow: 0 14px 36px rgba(15, 23, 42, 0.04);
}

.panel-large {
  min-height: 320px;
}

.section-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
  margin-bottom: 18px;
}

.section-head h2 {
  margin: 5px 0 0;
  color: #0f172a;
  font-size: 20px;
}

.section-head p {
  margin: 8px 0 0;
  color: #64748b;
  line-height: 1.6;
}

.eyebrow {
  font-size: 12px;
  letter-spacing: 0.16em;
  font-weight: 800;
  color: #0f766e;
}

.legend {
  display: flex;
  gap: 14px;
  color: #64748b;
  font-size: 13px;
}

.legend i {
  display: inline-block;
  width: 18px;
  height: 4px;
  margin-right: 6px;
  border-radius: 999px;
  vertical-align: middle;
}

.legend .teal {
  background: #0f766e;
}

.legend .gold {
  background: #f59e0b;
}

.line-chart {
  height: 220px;
  margin-top: 8px;
}

.line-chart svg {
  width: 100%;
  height: 100%;
}

.grid-line {
  stroke: #e2e8f0;
  stroke-width: 1;
}

.line {
  fill: none;
  stroke-width: 4;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.teal-line {
  stroke: #0f766e;
}

.gold-line {
  stroke: #f59e0b;
}

.axis {
  display: flex;
  justify-content: space-between;
  color: #94a3b8;
  font-size: 12px;
}
</style>
