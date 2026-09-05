<template>
  <section class="stats-grid">
    <div class="stat-card">
      <div class="sc-icon sc-icon--indigo">
        <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="#4338CA" stroke-width="2">
          <path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20" />
          <path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z" />
        </svg>
      </div>
      <div class="sc-content">
        <small>GEO 结构化资产总数</small>
        <b>{{ stats.total }} <span class="unit">篇</span></b>
        <span class="sc-trend indigo">全库收录沉淀</span>
      </div>
    </div>

    <div class="stat-card">
      <div class="sc-icon sc-icon--emerald">
        <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="#0F766E" stroke-width="2">
          <path d="M13 2L3 14h9l-1 8 10-12h-9l1-8z" />
        </svg>
      </div>
      <div class="sc-content">
        <small>AI 靶向自动化创作</small>
        <b class="text-emerald">{{ stats.ai }} <span class="unit">篇</span></b>
        <span class="sc-trend emerald">高权重语料生成</span>
      </div>
    </div>

    <div class="stat-card">
      <div class="sc-icon sc-icon--amber">
        <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="#D97706" stroke-width="2">
          <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z" />
        </svg>
      </div>
      <div class="sc-content">
        <small>E-E-A-T 待质检审核</small>
        <b class="text-amber">{{ stats.pending }} <span class="unit">篇</span></b>
        <span class="sc-trend amber">事实准确度门禁</span>
      </div>
    </div>

    <div class="stat-card">
      <div class="sc-icon sc-icon--sky">
        <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="#0284C7" stroke-width="2">
          <circle cx="12" cy="12" r="10" />
          <line x1="2" y1="12" x2="22" y2="12" />
          <path d="M12 2a15.3 15.3 0 0 1 4 10 15.3 15.3 0 0 1-4 10 15.3 15.3 0 0 1-4-10 15.3 15.3 0 0 1 4-10z" />
        </svg>
      </div>
      <div class="sc-content">
        <small>已全网权威分发</small>
        <b class="text-sky">{{ stats.published }} <span class="unit">篇</span></b>
        <span class="sc-trend sky">Agent 持续被引回测</span>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
defineProps<{
  stats: {
    total: number
    ai: number
    pending: number
    published: number
  }
}>()
</script>

<style scoped>
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 20px;
}

@media (max-width: 1024px) {
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

.stat-card {
  padding: 20px 24px;
  display: flex;
  align-items: center;
  gap: 16px;
  background: #FFFFFF;
  border: 1px solid rgba(226, 232, 240, 0.9);
  border-radius: 16px;
  box-shadow: 0 4px 20px -2px rgba(15, 23, 42, 0.04);
  transition: all var(--lq-transition-fast);
}

.stat-card:hover {
  border-color: #CBD5E1;
  box-shadow: 0 8px 24px -4px rgba(15, 23, 42, 0.08);
  transform: translateY(-2px);
}

.sc-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.sc-icon--indigo { background: #EEF2FF; border: 1px solid #C7D2FE; }
.sc-icon--emerald { background: #F0FDFA; border: 1px solid #CCFBF1; }
.sc-icon--amber { background: #FFFBEB; border: 1px solid #FDE68A; }
.sc-icon--sky { background: #F0F9FF; border: 1px solid #BAE6FD; }

.sc-content small {
  display: block;
  font-size: 12px;
  color: #64748B;
  font-weight: 650;
}

.sc-content b {
  font-size: 28px;
  font-weight: 850;
  color: #0F172A;
  line-height: 1.15;
  letter-spacing: -0.02em;
}

.unit {
  font-size: 13px;
  color: #94A3B8;
  font-weight: normal;
  margin-left: 2px;
}

.sc-trend {
  display: block;
  font-size: 11.5px;
  margin-top: 3px;
  font-weight: 700;
}

.indigo { color: #4338CA; }
.emerald { color: #059669; }
.amber { color: #D97706; }
.sky { color: #0284C7; }

.text-emerald { color: #059669 !important; }
.text-amber { color: #D97706 !important; }
.text-sky { color: #0284C7 !important; }
</style>
