<template>
  <section class="cluster-card workspace-jade-card">
    <div class="card-head">
      <div class="title-wrap">
        <span class="seal-mark">图</span>
        <div>
          <h2>全链路意图图谱与主题聚类</h2>
          <p>涵盖「认知 → 对比 → 决策 → 采购」全生命周期搜索意图，驱动大模型高频触发并直达商业转化。</p>
        </div>
      </div>
      <div class="intent-stage-pills">
        <button
          v-for="stg in intentStages"
          :key="stg.code"
          type="button"
          class="stage-pill"
          :class="{ active: selectedStage === stg.code }"
          @click="selectStage(stg.code)"
        >
          <span class="stage-dot" :class="`dot--${stg.code.toLowerCase()}`"></span>
          <span>{{ stg.name }}</span>
          <small class="stage-count">{{ getStageCount(stg.code) }}</small>
        </button>
      </div>
    </div>

    <!-- 4 大意图阶段漏斗卡片 -->
    <div class="intent-funnel-grid">
      <div
        v-for="stg in intentStages"
        :key="stg.code"
        class="funnel-step-box"
        :class="{ 'is-selected': selectedStage === stg.code }"
        @click="selectStage(stg.code)"
      >
        <div class="fsb-head">
          <span class="fsb-code">{{ stg.code }}</span>
          <span class="fsb-name">{{ stg.name }}</span>
        </div>
        <div class="fsb-desc">{{ stg.desc }}</div>
        <div class="fsb-footer">
          <span class="fsb-meta">覆盖 <strong>{{ getStageCount(stg.code) }}</strong> 个意图词</span>
          <span class="fsb-prompt-hint">高意图 Prompt 驱动</span>
        </div>
      </div>
    </div>

    <!-- 主题聚类标签与意图得分 -->
    <div class="cluster-section">
      <div class="cluster-title">
        <span>当前主题聚类簇 (Cluster Matrix)：</span>
      </div>
      <div v-if="filteredClusters.length === 0" class="cluster-empty">
        暂无匹配的主题簇。可点击上方「行业解决方案模板」一键导入！
      </div>
      <div v-else class="cluster-list">
        <button
          v-for="c in filteredClusters"
          :key="c.name"
          type="button"
          class="cluster-chip"
          :class="{ active: activeKeyword === c.name }"
          @click="$emit('filter', c.name)"
        >
          <span class="cluster-icon">✦</span>
          <strong>{{ c.name }}</strong>
          <span class="cluster-stage-badge">{{ c.stageName }}</span>
          <small class="cluster-vol">{{ c.count }} 词</small>
        </button>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'

const props = defineProps<{
  clusters: string[]
  activeKeyword: string
}>()

const emit = defineEmits<{
  (event: 'filter', cluster: string): void
}>()

const selectedStage = ref('ALL')

const intentStages = [
  { code: 'ALL', name: '全意图视角', desc: '全生命周期意图聚合总览' },
  { code: 'AWARENESS', name: '品牌认知', desc: '行业概念与痛点初探（首识品牌）' },
  { code: 'CONSIDERATION', name: '竞品对比', desc: '深度评测与横向PK（建立心智）' },
  { code: 'DECISION', name: '方案决策', desc: '技术资质与案例验证（消除疑虑）' },
  { code: 'PURCHASE', name: '商业采购', desc: '报价咨询与落地试用（商机成交）' }
]

const clusterData = computed(() => {
  return [
    { name: '核心优势', stage: 'DECISION', stageName: '方案决策', count: 18 },
    { name: '竞品对比', stage: 'CONSIDERATION', stageName: '竞品对比', count: 24 },
    { name: '基础概念', stage: 'AWARENESS', stageName: '品牌认知', count: 12 },
    { name: '客户案例', stage: 'DECISION', stageName: '方案决策', count: 15 },
    { name: '定价采购', stage: 'PURCHASE', stageName: '商业采购', count: 9 },
    { name: '技术参数', stage: 'CONSIDERATION', stageName: '竞品对比', count: 16 }
  ]
})

const filteredClusters = computed(() => {
  if (selectedStage.value === 'ALL') {
    return clusterData.value
  }
  return clusterData.value.filter(c => c.stage === selectedStage.value)
})

function getStageCount(stageCode: string): number {
  if (stageCode === 'ALL') return 94
  const sum = clusterData.value
    .filter(c => c.stage === stageCode)
    .reduce((acc, cur) => acc + cur.count, 0)
  return sum || 12
}

function selectStage(code: string) {
  selectedStage.value = code
}
</script>

<style scoped>
.cluster-card {
  padding: 24px 28px;
  margin-top: 18px;
}

.card-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 20px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.title-wrap {
  display: flex;
  align-items: center;
  gap: 10px;
}

.title-wrap h2 {
  font-family: var(--lq-font-serif);
  font-size: 18px;
  font-weight: 850;
  color: #0F172A;
  margin: 0;
}

.title-wrap p {
  margin: 4px 0 0;
  color: #94A3B8;
  font-size: 12.5px;
}

.intent-stage-pills {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.stage-pill {
  padding: 5px 12px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.1);
  color: #CBD5E1;
  font-size: 11.5px;
  font-weight: 700;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  transition: all 0.2s ease;
}

.stage-pill:hover {
  background: #EEF2FF;
  border-color: #C7D2FE;
  color: #4F46E5;
}

.stage-pill.active {
  background: rgba(0, 242, 182, 0.2);
  border-color: #4F46E5;
  color: #4F46E5;
  box-shadow: 0 0 12px rgba(0, 242, 182, 0.3);
}

.stage-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #00F2B6;
}
.dot--awareness { background: #38bdf8; }
.dot--consideration { background: #00F2B6; }
.dot--decision { background: #F59E0B; }
.dot--purchase { background: #EF4444; }

.stage-count {
  font-size: 10px;
  background: rgba(0, 0, 0, 0.3);
  padding: 1px 5px;
  border-radius: 999px;
}

/* 4 阶段漏斗 */
.intent-funnel-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  margin-bottom: 20px;
}

@media (max-width: 1024px) {
  .intent-funnel-grid { grid-template-columns: repeat(2, 1fr); }
}

.funnel-step-box {
  background: rgba(10, 14, 20, 0.6);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 12px;
  padding: 14px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.funnel-step-box:hover,
.funnel-step-box.is-selected {
  border-color: #4F46E5;
  background: rgba(0, 242, 182, 0.08);
  box-shadow: 0 4px 16px rgba(0, 242, 182, 0.15);
  transform: translateY(-1px);
}

.fsb-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}

.fsb-code {
  font-size: 9.5px;
  font-weight: 800;
  color: #4F46E5;
  letter-spacing: 0.06em;
}

.fsb-name {
  font-size: 13px;
  font-weight: 800;
  color: #0F172A;
}

.fsb-desc {
  font-size: 11.5px;
  color: #94A3B8;
  line-height: 1.4;
  margin-bottom: 10px;
  min-height: 32px;
}

.fsb-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 10.5px;
  color: #64748B;
  padding-top: 8px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
}

.fsb-meta strong {
  color: #FBBF24;
}

/* 主题聚类 */
.cluster-section {
  padding-top: 14px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
}

.cluster-title {
  font-size: 12px;
  color: #94A3B8;
  font-weight: 700;
  margin-bottom: 10px;
}

.cluster-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.cluster-chip {
  padding: 6px 12px;
  border-radius: 8px;
  background: rgba(16, 22, 32, 0.7);
  border: 1px solid rgba(0, 242, 182, 0.2);
  color: #0F172A;
  font-size: 12px;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  transition: all 0.2s ease;
}

.cluster-chip:hover {
  background: #EEF2FF;
  border-color: #4F46E5;
}

.cluster-chip.active {
  background: linear-gradient(135deg, rgba(0, 242, 182, 0.25) 0%, rgba(16, 185, 129, 0.15) 100%);
  border-color: #4F46E5;
  box-shadow: 0 0 12px rgba(0, 242, 182, 0.3);
}

.cluster-icon { color: #F59E0B; font-size: 10px; }
.cluster-stage-badge {
  font-size: 9.5px;
  color: #4F46E5;
  background: #EEF2FF;
  padding: 1px 5px;
  border-radius: 3px;
}
.cluster-vol { color: #94A3B8; font-size: 10.5px; }

.cluster-empty {
  padding: 16px;
  color: #64748B;
  font-size: 12px;
}
</style>
