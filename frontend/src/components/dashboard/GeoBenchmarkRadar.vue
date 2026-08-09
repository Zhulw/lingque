<template>
  <div class="geo-radar-panel glowing-card">
    <div class="radar-header">
      <div class="header-left">
        <span class="aurora-badge">AI LLM Radar</span>
        <h3 class="panel-title">多模型 GEO 声量与引文占有率 (SOV)</h3>
      </div>
      <div class="score-pill">
        综合 GEO 指数: <span class="score-val">85</span> / 100
      </div>
    </div>

    <div class="radar-content">
      <div class="engine-grid">
        <div v-for="engine in engines" :key="engine.name" class="engine-item">
          <div class="engine-info">
            <span class="engine-name">{{ engine.name }}</span>
            <span class="engine-sov">{{ engine.sov }}% SOV</span>
          </div>
          <div class="progress-bar-bg">
            <div class="progress-bar-fill" :style="{ width: engine.sov + '%' }"></div>
          </div>
          <div class="engine-meta">
            <span>好评率: {{ Math.round(engine.sentiment * 100) }}%</span>
            <span>引文数: {{ engine.citationCount }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'

const engines = ref([
  { name: 'Perplexity AI', sov: 88, sentiment: 0.92, citationCount: 142 },
  { name: 'SearchGPT', sov: 76, sentiment: 0.85, citationCount: 98 },
  { name: 'DeepSeek-R1', sov: 94, sentiment: 0.96, citationCount: 210 },
  { name: 'Kimi Chat', sov: 82, sentiment: 0.89, citationCount: 115 },
  { name: 'Claude 3.5', sov: 79, sentiment: 0.88, citationCount: 104 },
  { name: 'Copilot Search', sov: 71, sentiment: 0.81, citationCount: 87 }
])
</script>

<style scoped>
.geo-radar-panel {
  padding: 20px 24px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.radar-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.panel-title {
  margin: 6px 0 0 0;
  font-size: 18px;
  font-weight: 700;
  color: #f8fafc;
}

.score-pill {
  background: rgba(99, 102, 241, 0.15);
  border: 1px solid rgba(129, 140, 248, 0.3);
  padding: 6px 14px;
  border-radius: 20px;
  font-size: 13px;
  color: #cbd5e1;
}

.score-val {
  color: #818cf8;
  font-size: 18px;
  font-weight: 800;
}

.engine-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

.engine-item {
  background: rgba(30, 41, 59, 0.4);
  padding: 12px 16px;
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.05);
}

.engine-info {
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
  font-size: 14px;
  font-weight: 600;
}

.engine-sov {
  color: #38bdf8;
}

.progress-bar-bg {
  height: 6px;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 3px;
  overflow: hidden;
  margin-bottom: 8px;
}

.progress-bar-fill {
  height: 100%;
  background: linear-gradient(90deg, #6366f1, #38bdf8);
  border-radius: 3px;
  transition: width 0.8s cubic-bezier(0.4, 0, 0.2, 1);
}

.engine-meta {
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: #94a3b8;
}

@media (max-width: 900px) {
  .engine-grid { grid-template-columns: 1fr; }
}
</style>
