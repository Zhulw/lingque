<template>
  <header class="workflow-header">
    <div class="workflow-copy">
      <div class="section-kicker">LINGQUE WORKFLOW</div>

      <h2>把每一次内容投入，变成可衡量的品牌资产</h2>

      <p>
        从品牌知识库、用户问题、可信内容到 AI 回测结果，升级为可持续追踪、持续优化的增长闭环。
      </p>
    </div>

    <div class="workflow-metrics">
      <div
        v-for="metric in workflowHeaderMetrics"
        :key="metric.label"
        class="workflow-metric"
      >
        <strong>{{ metric.value }}</strong>
        <span>{{ metric.label }}</span>
      </div>
    </div>
  </header>
</template>

<script setup lang="ts">
import { workflowHeaderMetrics } from '../../data/workflowSteps'
</script>

<style scoped>
.workflow-header {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(300px, 430px);
  align-items: center;
  gap: 34px;
}

.workflow-copy {
  max-width: 820px;
}

.section-kicker {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  color: #0f8b7b;
  font-size: 12px;
  font-weight: 950;
  letter-spacing: 0.18em;
}

.section-kicker::before {
  content: '';
  width: 8px;
  height: 8px;
  border-radius: 999px;
  background: #5eead4;
  box-shadow: 0 0 22px rgba(94, 234, 212, 0.86);
}

.workflow-copy h2 {
  margin: 8px 0 8px;
  color: #10211d;
  font-size: clamp(28px, 2.8vw, 38px);
  line-height: 1.06;
  letter-spacing: -0.05em;
  white-space: nowrap;
}

.workflow-copy p {
  max-width: 760px;
  margin: 0;
  color: #62736d;
  font-size: 12px;
  line-height: 1.6;
  font-weight: 700;
}

.workflow-metrics {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.workflow-metric {
  min-height: 52px;
  padding: 10px 13px;
  border: 1px solid rgba(15, 118, 110, 0.12);
  border-radius: 16px;
  background:
    linear-gradient(145deg, rgba(255, 255, 255, 0.9), rgba(255, 255, 255, 0.62)),
    rgba(255, 255, 255, 0.72);
  box-shadow: 0 14px 34px rgba(31, 78, 67, 0.08);
  backdrop-filter: blur(16px);
}

.workflow-metric strong {
  display: block;
  color: #0f766e;
  font-size: 18px;
  line-height: 1;
  font-weight: 950;
}

.workflow-metric span {
  display: block;
  margin-top: 6px;
  color: #62736d;
  font-size: 10px;
  font-weight: 850;
}

@media (max-width: 920px) {
  .workflow-header {
    grid-template-columns: 1fr;
    gap: 22px;
  }

  .workflow-copy h2 {
    white-space: normal;
  }
}

@media (max-width: 720px) {
  .workflow-metrics {
    grid-template-columns: 1fr;
  }
}
</style>