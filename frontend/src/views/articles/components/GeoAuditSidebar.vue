<template>
  <div class="audit-card">
    <div class="card-header">
      <div>
        <div class="card-title-row">
          <span class="card-dot"></span>
          <div class="card-title">引用分诊断评估</div>
        </div>
        <div class="card-desc">针对大模型索引与推荐算法，深度诊断文章引用潜力</div>
      </div>
      <button class="audit-btn" :disabled="loading" @click="emit('audit')">
        <span v-if="loading" class="spinner"></span>
        {{ loading ? '诊断中...' : '🔍 开始诊断' }}
      </button>
    </div>

    <div v-if="loading" class="state-hint">AI 正在逐维度扫描文章事实链、因果逻辑与结构化实体...</div>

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
        <div class="block-title">✓ 表现优异维度</div>
        <ul class="strength-list">
          <li v-for="(s, i) in result.strengths" :key="i">{{ s }}</li>
        </ul>
      </div>

      <div v-if="result.issues?.length" class="block">
        <div class="block-title">⚡ 待优化与注入项（{{ result.issues.length }}）</div>
        <div v-for="(issue, i) in result.issues" :key="i" class="issue">
          <div class="issue-head">
            <span class="severity" :class="issue.severity">{{ severityText(issue.severity) }}</span>
            <span class="issue-type">{{ typeText(issue.type) }}</span>
            <button class="fix-btn" :disabled="loading" @click="emit('apply-fix', fixType(issue.type))">
              一键修复
            </button>
          </div>
          <div class="issue-title">{{ issue.title }}</div>
          <div v-if="issue.suggestion" class="issue-suggestion">{{ issue.suggestion }}</div>
        </div>
      </div>
    </template>

    <div v-else class="state-hint">
      <div class="hint-icon">📊</div>
      <strong>点击右上角「开始诊断」</strong>
      <p>系统将自动按大模型采纳偏好评估文章引用分、输出待优化问题清单并支持一键修复。</p>
    </div>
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
  const val = (r as any)[key]
  return typeof val === 'number' ? Math.round(val) : 0
}

const overallTone = computed(() => {
  const s = props.result?.overallScore ?? 0
  if (s >= 85) return 'high'
  if (s >= 70) return 'mid'
  return 'low'
})

const barTone = (val: number): string => {
  if (val >= 85) return 'fill-high'
  if (val >= 70) return 'fill-mid'
  return 'fill-low'
}

const severityText = (s?: string): string => {
  if (s === 'high') return '高优先级'
  if (s === 'medium') return '建议优化'
  return '提示'
}

const typeText = (type: string): string => {
  const map: Record<string, string> = {
    CITATION_POTENTIAL: '引用潜力',
    DATA_EVIDENCE: '数据支撑',
    BRAND_MENTION: '品牌提及',
    STRUCTURE: '结构问题',
    ANSWER_DIRECTNESS: '直接回答',
    RISK: '风险'
  }
  return map[type] ?? type
}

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
  gap: 16px;
  height: 100%;
  padding: 22px;
  background: #FFFFFF;
  border: 1px solid rgba(226, 232, 240, 0.9);
  border-radius: 16px;
  box-shadow: 0 4px 20px -2px rgba(15, 23, 42, 0.04);
}

.card-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
}

.card-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.card-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #4338CA;
  box-shadow: 0 0 6px #4338CA;
}

.card-title {
  font-size: 15px;
  font-weight: 850;
  color: #0F172A;
  letter-spacing: -0.015em;
}

.card-desc {
  margin-top: 4px;
  font-size: 12.5px;
  color: #64748B;
}

.audit-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 14px;
  border: 1px solid #C7D2FE;
  border-radius: 8px;
  font-size: 12.5px;
  font-weight: 750;
  color: #4338CA;
  background: #EEF2FF;
  cursor: pointer;
  transition: all var(--lq-transition-fast);
  white-space: nowrap;
}

.audit-btn:hover:not(:disabled) {
  background: #4338CA;
  color: #FFFFFF;
  border-color: #4338CA;
}

.audit-overview {
  display: flex;
  gap: 16px;
  align-items: center;
  padding: 14px 18px;
  background: #F8FAFC;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
}

.overall-ring {
  width: 76px;
  height: 76px;
  border-radius: 50%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: #FFFFFF;
  border: 4px solid #E2E8F0;
  flex-shrink: 0;
}

.overall-ring strong {
  font-size: 24px;
  font-weight: 900;
  color: #0F172A;
  line-height: 1;
}

.overall-ring span {
  font-size: 9.5px;
  color: #64748B;
  margin-top: 2px;
}

.overall-ring.high { border-color: #0F766E; }
.overall-ring.high strong { color: #0F766E; }
.overall-ring.mid { border-color: #4338CA; }
.overall-ring.mid strong { color: #4338CA; }
.overall-ring.low { border-color: #D97706; }
.overall-ring.low strong { color: #D97706; }

.dimension-bars {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.dimension-label {
  display: flex;
  justify-content: space-between;
  font-size: 11.5px;
  color: #475569;
  font-weight: 650;
  margin-bottom: 2px;
}

.dimension-label strong {
  color: #0F172A;
}

.bar-track {
  height: 6px;
  border-radius: 9999px;
  background: #E2E8F0;
  overflow: hidden;
}

.bar-fill {
  height: 100%;
  border-radius: 9999px;
  transition: width 0.3s ease;
}

.fill-high { background: #0F766E; }
.fill-mid { background: #4338CA; }
.fill-low { background: #D97706; }

.summary {
  margin: 0;
  font-size: 13px;
  line-height: 1.65;
  color: #334155;
}

.block {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.block-title {
  font-size: 12.5px;
  font-weight: 800;
  color: #0F172A;
}

.strength-list {
  margin: 0;
  padding-left: 18px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.strength-list li {
  font-size: 12.5px;
  color: #059669;
  line-height: 1.5;
}

.issue {
  padding: 12px 14px;
  border-radius: 10px;
  background: #F8FAFC;
  border: 1px solid #E2E8F0;
}

.issue-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.severity {
  padding: 2px 7px;
  border-radius: 6px;
  font-size: 10.5px;
  font-weight: 750;
}

.severity.high { color: #DC2626; background: #FEF2F2; border: 1px solid #FECACA; }
.severity.medium { color: #D97706; background: #FFFBEB; border: 1px solid #FDE68A; }
.severity.low { color: #059669; background: #ECFDF5; border: 1px solid #A7F3D0; }

.issue-type {
  flex: 1;
  font-size: 11.5px;
  color: #64748B;
  font-weight: 600;
}

.fix-btn {
  padding: 3px 10px;
  border: 1px solid #CCFBF1;
  border-radius: 6px;
  font-size: 11.5px;
  font-weight: 750;
  color: #0F766E;
  background: #F0FDFA;
  cursor: pointer;
  transition: all var(--lq-transition-fast);
}

.fix-btn:hover:not(:disabled) {
  background: #0F766E;
  color: #FFFFFF;
}

.issue-title {
  margin-top: 6px;
  font-size: 13px;
  font-weight: 750;
  color: #0F172A;
}

.issue-suggestion {
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.6;
  color: #64748B;
}

.state-hint {
  padding: 36px 20px;
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.hint-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  background: #F8FAFC;
  border: 1px solid #E2E8F0;
  display: grid;
  place-items: center;
  font-size: 20px;
  margin-bottom: 10px;
}

.state-hint strong {
  font-size: 13.5px;
  color: #0F172A;
  margin-bottom: 4px;
}

.state-hint p {
  color: #64748B;
  font-size: 12px;
  max-width: 320px;
  margin: 0;
  line-height: 1.55;
}

.spinner {
  width: 12px;
  height: 12px;
  border: 2px solid rgba(67, 56, 202, 0.3);
  border-top-color: #4338CA;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}
</style>
