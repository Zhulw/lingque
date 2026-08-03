<template>
  <div class="audit-card">
    <div class="card-header">
      <div>
        <div class="card-title">引用分诊断</div>
        <div class="card-desc">评估文章被大模型引用与推荐的综合竞争力</div>
      </div>
      <button class="audit-btn" :disabled="loading" @click="emit('audit')">
        <span v-if="loading" class="spinner"></span>
        {{ loading ? '诊断中...' : '开始诊断' }}
      </button>
    </div>

    <div v-if="loading" class="state-hint">AI 正在逐维度评估文章引用潜力...</div>

    <template v-else-if="result">
      <div class="audit-overview">
        <div class="overall-ring" :class="overallTone">
          <strong>{{ result.overallScore }}</strong>
          <span>综合引用分</span>
        </div>
        <div class="dimension-bars">
          <div v-for="d in dimensions" :key="d.key" class="dimension">
            <div class="dimension-label">
              <span>{{ d.label }}</span>
              <strong>{{ valueOf(d.key) }}</strong>
            </div>
            <div class="bar-track">
              <div class="bar-fill" :class="barTone(valueOf(d.key))" :style="{ width: valueOf(d.key) + '%' }"></div>
            </div>
          </div>
        </div>
      </div>

      <p class="summary">{{ result.summary }}</p>

      <div v-if="result.strengths?.length" class="block">
        <div class="block-title">做得好的地方</div>
        <ul class="strength-list">
          <li v-for="(s, i) in result.strengths" :key="i">{{ s }}</li>
        </ul>
      </div>

      <div v-if="result.issues?.length" class="block">
        <div class="block-title">待优化问题（{{ result.issues.length }}）</div>
        <div v-for="(issue, i) in result.issues" :key="i" class="issue">
          <div class="issue-head">
            <span class="severity" :class="issue.severity">{{ severityText(issue.severity) }}</span>
            <span class="issue-type">{{ typeText(issue.type) }}</span>
            <button class="fix-btn" :disabled="loading" @click="emit('apply-fix', fixType(issue.type))">修复</button>
          </div>
          <div class="issue-title">{{ issue.title }}</div>
          <div v-if="issue.suggestion" class="issue-suggestion">{{ issue.suggestion }}</div>
        </div>
      </div>
    </template>

    <div v-else class="state-hint">点击「开始诊断」，获取文章的引用分评分、问题清单与改进建议。</div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { GeoEvaluationResult } from '@/api/content'

const props = defineProps<{
  result: GeoEvaluationResult | null
  loading: boolean
}>()
const emit = defineEmits<{ audit: []; 'apply-fix': [fixType: string] }>()

const dimensions = [
  { key: 'citationScore', label: '引用能力' },
  { key: 'mentionScore', label: '品牌提及' },
  { key: 'factualityScore', label: '事实准确' },
  { key: 'structureScore', label: '结构优化' }
]

const valueOf = (key: string): number => {
  const r = props.result
  if (!r) return 0
  return (r as unknown as Record<string, number>)[key] ?? 0
}

const overallTone = computed(() => {
  const s = props.result?.overallScore ?? 0
  return s >= 80 ? 'good' : s >= 60 ? 'mid' : 'low'
})

const barTone = (v: number) => (v >= 80 ? 'good' : v >= 60 ? 'mid' : 'low')

const severityText = (sev: string) => {
  const map: Record<string, string> = { high: '高', medium: '中', low: '低' }
  return map[sev] ?? sev
}

const typeText = (type: string) => {
  const map: Record<string, string> = {
    CITE_SOURCE: '信源引用',
    DATA_EVIDENCE: '数据支撑',
    BRAND_MENTION: '品牌提及',
    STRUCTURE: '结构问题',
    ANSWER_DIRECTNESS: '直接回答',
    RISK: '风险'
  }
  return map[type] ?? type
}

/** 将问题类型映射为可注入的结构化组件类型 */
const fixType = (type: string): string => {
  const t = (type || '').toUpperCase()
  if (t.includes('STRUCTURE') || t.includes('ANSWER')) return 'INJECT_TLDR'
  if (t.includes('DATA') || t.includes('CITE')) return 'INJECT_FACT_TABLE'
  if (t.includes('BRAND')) return 'SCHEMA'
  return 'INJECT_QA'
}
</script>

<style scoped>
.audit-card {
  display: flex;
  flex-direction: column;
  gap: 14px;
  height: 100%;
  padding: 18px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 14px;
}

.card-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.card-title {
  font-size: 15px;
  font-weight: 700;
  color: #f1f5f9;
}

.card-desc {
  margin-top: 4px;
  font-size: 12px;
  color: #94a3b8;
}

.audit-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 8px 14px;
  border: 1px solid rgba(56, 189, 248, 0.5);
  border-radius: 8px;
  font-size: 12px;
  font-weight: 700;
  color: #7dd3fc;
  background: rgba(56, 189, 248, 0.1);
  cursor: pointer;
  transition: background 0.2s;
  white-space: nowrap;
}

.audit-btn:hover:not(:disabled) {
  background: rgba(56, 189, 248, 0.2);
}

.audit-btn:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.state-hint {
  padding: 18px 4px;
  font-size: 12px;
  color: #64748b;
  text-align: center;
  border: 1px dashed rgba(255, 255, 255, 0.12);
  border-radius: 10px;
}

.audit-overview {
  display: flex;
  gap: 16px;
  align-items: center;
}

.overall-ring {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 88px;
  height: 88px;
  border-radius: 50%;
  border: 3px solid #38bdf8;
  background: rgba(56, 189, 248, 0.08);
  flex-shrink: 0;
}

.overall-ring.good {
  border-color: #34d399;
  background: rgba(52, 211, 153, 0.1);
}

.overall-ring.mid {
  border-color: #fbbf24;
  background: rgba(251, 191, 36, 0.1);
}

.overall-ring.low {
  border-color: #f87171;
  background: rgba(248, 113, 113, 0.1);
}

.overall-ring strong {
  font-size: 26px;
  color: #f8fafc;
  line-height: 1;
}

.overall-ring span {
  margin-top: 5px;
  font-size: 10px;
  color: #94a3b8;
}

.dimension-bars {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.dimension {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.dimension-label {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #cbd5e1;
}

.dimension-label strong {
  color: #f1f5f9;
}

.bar-track {
  height: 6px;
  border-radius: 4px;
  background: rgba(255, 255, 255, 0.1);
  overflow: hidden;
}

.bar-fill {
  height: 100%;
  border-radius: 4px;
  transition: width 0.5s ease;
}

.bar-fill.good {
  background: linear-gradient(90deg, #34d399, #38bdf8);
}

.bar-fill.mid {
  background: linear-gradient(90deg, #fbbf24, #fb923c);
}

.bar-fill.low {
  background: linear-gradient(90deg, #f87171, #fb7185);
}

.summary {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: #e2e8f0;
}

.block {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.block-title {
  font-size: 12px;
  font-weight: 700;
  color: #94a3b8;
  letter-spacing: 0.5px;
}

.strength-list {
  margin: 0;
  padding-left: 18px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.strength-list li {
  font-size: 12px;
  line-height: 1.6;
  color: #a7f3d0;
}

.issue {
  padding: 10px 12px;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 10px;
}

.issue-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.severity {
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 10px;
  font-weight: 700;
}

.severity.high {
  color: #450a0a;
  background: #f87171;
}

.severity.medium {
  color: #451a03;
  background: #fbbf24;
}

.severity.low {
  color: #064e3b;
  background: #34d399;
}

.issue-type {
  flex: 1;
  font-size: 11px;
  color: #94a3b8;
}

.fix-btn {
  padding: 3px 10px;
  border: 1px solid rgba(129, 140, 248, 0.5);
  border-radius: 6px;
  font-size: 11px;
  font-weight: 700;
  color: #a5b4fc;
  background: rgba(129, 140, 248, 0.12);
  cursor: pointer;
}

.fix-btn:hover:not(:disabled) {
  background: rgba(129, 140, 248, 0.25);
}

.fix-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.issue-title {
  margin-top: 8px;
  font-size: 12px;
  font-weight: 600;
  color: #e2e8f0;
}

.issue-suggestion {
  margin-top: 4px;
  font-size: 11px;
  line-height: 1.6;
  color: #94a3b8;
}

.spinner {
  width: 12px;
  height: 12px;
  border: 2px solid rgba(125, 211, 252, 0.3);
  border-top-color: #7dd3fc;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
</style>
