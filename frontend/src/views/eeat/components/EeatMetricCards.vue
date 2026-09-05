<template>
  <div class="eeat-stat-grid">
    <div class="eeat-card workspace-jade-card">
      <div class="ec-icon">📋</div>
      <div class="ec-content">
        <small>累计评估任务</small>
        <b>{{ totalAssessments }}</b>
        <span class="ec-trend">全周期质检覆盖</span>
      </div>
    </div>
    <div class="eeat-card workspace-jade-card">
      <div class="ec-icon">🏆</div>
      <div class="ec-content">
        <small>E-E-A-T 综合评估均分</small>
        <b class="text-emerald">{{ avgOverallScore }} <span class="unit">/ 100</span></b>
        <span class="ec-trend emerald">权威信源标准</span>
      </div>
    </div>
    <div class="eeat-card workspace-jade-card">
      <div class="ec-icon">🌟</div>
      <div class="ec-content">
        <small>最高单项维度分</small>
        <b class="text-gold">{{ maxDimensionScore }}</b>
        <span class="ec-trend gold">权威资质领先</span>
      </div>
    </div>
    <div class="eeat-card workspace-jade-card">
      <div class="ec-icon">💡</div>
      <div class="ec-content">
        <small>AI 强化建议总数</small>
        <b class="text-sky">{{ totalSuggestions }}</b>
        <span class="ec-trend sky">待采用加固点</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  totalAssessments: number
  avgOverallScore: string
  maxDimensionScore: string
  totalSuggestions: number
}>()
</script>

<style scoped>
.eeat-stat-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 20px;
}

@media (max-width: 1024px) {
  .eeat-stat-grid { grid-template-columns: repeat(2, 1fr); }
}

.eeat-card {
  padding: 20px 22px;
  display: flex;
  align-items: center;
  gap: 16px;
}

.ec-icon {
  font-size: 24px;
  width: 46px;
  height: 46px;
  border-radius: 12px;
  background: #EEF2FF;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid rgba(0, 242, 182, 0.2);
}

.ec-content small {
  display: block;
  font-size: 11.5px;
  color: #94A3B8;
  font-weight: 600;
}

.ec-content b {
  font-size: 28px;
  font-weight: 900;
  color: #0F172A !important;
  font-family: var(--lq-font-serif, serif);
  line-height: 1.2;
}

.unit { font-size: 13px; color: #94A3B8; font-weight: normal; }

.ec-trend {
  display: block;
  font-size: 11px;
  color: #94A3B8;
  margin-top: 3px;
}

.emerald { color: #4F46E5 !important; }
.gold { color: #F59E0B !important; }
.sky { color: #38BDF8 !important; }
.text-emerald { color: #4F46E5 !important; }
.text-gold { color: #F59E0B !important; }
.text-sky { color: #38BDF8 !important; }
</style>
