<template>
  <div class="battle-panel glowing-card">
    <div class="battle-header">
      <div class="header-title-box">
        <span class="aurora-badge">Citation Battle Matrix</span>
        <h3 class="panel-title">竞品 AI 引文攻防占有率</h3>
      </div>
      <div class="win-rate">胜率: <span class="highlight">78%</span></div>
    </div>

    <div class="table-container">
      <table class="battle-table">
        <thead>
          <tr>
            <th>核心目标词</th>
            <th>我方占有率</th>
            <th>主要竞品</th>
            <th>竞品占有率</th>
            <th>攻防状态</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in items" :key="item.keyword">
            <td class="kw">{{ item.keyword }}</td>
            <td class="our-share">{{ item.ourShare }}</td>
            <td>{{ item.topCompetitor }}</td>
            <td class="comp-share">{{ item.competitorShare }}</td>
            <td>
              <span :class="['status-tag', item.status.toLowerCase()]">{{ item.status }}</span>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'

const items = ref([
  { keyword: 'AI SEO 优化工具', ourShare: '68%', topCompetitor: 'SurferSEO', competitorShare: '24%', status: 'WIN' },
  { keyword: 'GEO 生成式搜索引擎优化', ourShare: '82%', topCompetitor: 'Profound', competitorShare: '12%', status: 'DOMINANT' },
  { keyword: '跨境 AI 内容创作', ourShare: '45%', topCompetitor: 'Jasper AI', competitorShare: '42%', status: 'BATTLE' }
])
</script>

<style scoped>
.battle-panel {
  padding: 20px 24px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.battle-header {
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

.win-rate {
  font-size: 14px;
  color: #cbd5e1;
}

.highlight {
  color: #34d399;
  font-size: 18px;
  font-weight: 800;
}

.table-container {
  overflow-x: auto;
}

.battle-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
  text-align: left;
}

.battle-table th {
  padding: 10px 12px;
  color: #94a3b8;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.battle-table td {
  padding: 12px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.04);
  color: #cbd5e1;
}

.kw { font-weight: 600; color: #f8fafc; }
.our-share { color: #38bdf8; font-weight: 700; }
.comp-share { color: #f43f5e; }

.status-tag {
  padding: 3px 8px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 700;
}

.status-tag.win { background: rgba(52, 211, 153, 0.15); color: #34d399; }
.status-tag.dominant { background: rgba(99, 102, 241, 0.2); color: #818cf8; }
.status-tag.battle { background: rgba(251, 191, 36, 0.15); color: #fbbf24; }
</style>
