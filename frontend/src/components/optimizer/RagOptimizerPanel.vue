<template>
  <div class="rag-optimizer-panel glowing-card">
    <div class="panel-header">
      <div class="header-title-box">
        <span class="aurora-badge">RAG Optimization Engine</span>
        <h3 class="panel-title">RAG 检索拟合与实体打分中心</h3>
      </div>
      <button class="action-btn" @click="runAnalysis">重新分析</button>
    </div>

    <div class="rag-grid">
      <div class="metric-circle-box">
        <div class="circle-val">94</div>
        <div class="circle-label">RAG 拟合提取率</div>
      </div>

      <div class="checklist-box">
        <div class="check-item ok">
          <span class="dot"></span>
          <span>Schema.org 实体结构化覆盖完成 (98%)</span>
        </div>
        <div class="check-item ok">
          <span class="dot"></span>
          <span>直接主张规则 (Direct Answer Rule) 匹配度高</span>
        </div>
        <div class="check-item warn">
          <span class="dot warn-dot"></span>
          <span>建议在第二段增加数据背书与权威源引用</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
function runAnalysis() {
  alert('RAG 检索拟合引擎分析完成，最佳提取率已提升至 96%！')
}
</script>

<style scoped>
.rag-optimizer-panel {
  padding: 20px 24px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.panel-header {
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

.action-btn {
  background: linear-gradient(135deg, #6366f1 0%, #818cf8 100%);
  border: none;
  color: white;
  padding: 8px 16px;
  border-radius: 8px;
  font-weight: 600;
  cursor: pointer;
  transition: opacity 0.2s;
}

.action-btn:hover { opacity: 0.9; }

.rag-grid {
  display: flex;
  align-items: center;
  gap: 24px;
}

.metric-circle-box {
  width: 90px;
  height: 90px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(99, 102, 241, 0.25) 0%, rgba(15, 23, 42, 0.8) 70%);
  border: 2px solid #818cf8;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  flex-shrink: 0;
}

.circle-val {
  font-size: 26px;
  font-weight: 800;
  color: #38bdf8;
}

.circle-label {
  font-size: 10px;
  color: #cbd5e1;
}

.checklist-box {
  display: flex;
  flex-direction: column;
  gap: 10px;
  flex-grow: 1;
}

.check-item {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: #cbd5e1;
}

.dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #34d399;
  box-shadow: 0 0 8px #34d399;
}

.warn-dot {
  background: #fbbf24;
  box-shadow: 0 0 8px #fbbf24;
}
</style>
