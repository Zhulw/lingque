<template>
  <section class="stats-grid">
    <div class="stat-card">
      <div class="sc-icon sc-icon--indigo">📊</div>
      <div class="sc-content">
        <small>全部词库资产</small>
        <b>{{ summary.total }} <span class="unit">个</span></b>
        <span class="sc-trend">4阶段意图漏斗</span>
      </div>
    </div>
    <div class="stat-card">
      <div class="sc-icon sc-icon--emerald">🎯</div>
      <div class="sc-content">
        <small>核心意图词</small>
        <b class="text-emerald">{{ summary.coreCount }}</b>
        <span class="sc-trend emerald">高转化决策主词</span>
      </div>
    </div>
    <div class="stat-card">
      <div class="sc-icon sc-icon--sky">🌱</div>
      <div class="sc-content">
        <small>高价值长尾词</small>
        <b class="text-sky">{{ summary.longTailCount }}</b>
        <span class="sc-trend sky">精准搜索拦截</span>
      </div>
    </div>
    <div class="stat-card">
      <div class="sc-icon sc-icon--amber">💬</div>
      <div class="sc-content">
        <small>AI 真实提问库</small>
        <b class="text-amber">{{ summary.questionCount }}</b>
        <span class="sc-trend amber">用户 Prompt 映射</span>
      </div>
    </div>
    <div class="stat-card">
      <div class="sc-icon sc-icon--violet">🌐</div>
      <div class="sc-content">
        <small>主题意图簇</small>
        <b class="text-violet">{{ summary.clusterCount }}</b>
        <span class="sc-trend violet">自动语义拓扑</span>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import type { KeywordQuestionSummary } from '@/api/knowledge'

defineProps<{
  summary: KeywordQuestionSummary
}>()
</script>

<style scoped>
.stats-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(140px, 1fr));
  gap: 14px;
  margin: 18px 0;
}

@media (max-width: 1200px) {
  .stats-grid { grid-template-columns: repeat(3, 1fr); }
}

@media (max-width: 768px) {
  .stats-grid { grid-template-columns: 1fr; }
}

.stat-card {
  padding: 18px 20px;
  display: flex;
  align-items: center;
  gap: 14px;
  background: #FFFFFF;
  border: 1px solid #E2E8F0;
  border-radius: 14px;
  box-shadow: 0 1px 3px 0 rgba(15, 23, 42, 0.04);
  transition: all var(--lq-transition-fast);
}

.stat-card:hover {
  border-color: #CBD5E1;
  box-shadow: 0 6px 16px rgba(15, 23, 42, 0.06);
  transform: translateY(-1px);
}

.sc-icon {
  font-size: 20px;
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.sc-icon--indigo { background: #EEF2FF; border: 1px solid #C7D2FE; }
.sc-icon--emerald { background: #ECFDF5; border: 1px solid #A7F3D0; }
.sc-icon--sky { background: #F0F9FF; border: 1px solid #BAE6FD; }
.sc-icon--amber { background: #FFFBEB; border: 1px solid #FDE68A; }
.sc-icon--violet { background: #F5F3FF; border: 1px solid #DDD6FE; }

.sc-content small {
  display: block;
  font-size: 11.5px;
  color: #64748B;
  font-weight: 600;
}

.sc-content b {
  font-size: 26px;
  font-weight: 850;
  color: #0F172A !important;
  line-height: 1.2;
}

.unit { font-size: 12px; color: #64748B; font-weight: normal; }

.sc-trend {
  display: block;
  font-size: 11px;
  color: #64748B;
  margin-top: 2px;
}

.text-emerald { color: #059669 !important; }
.text-sky { color: #0284C7 !important; }
.text-amber { color: #D97706 !important; }
.text-violet { color: #7C3AED !important; }

.emerald { color: #059669 !important; }
.sky { color: #0284C7 !important; }
.amber { color: #D97706 !important; }
.violet { color: #7C3AED !important; }
</style>
