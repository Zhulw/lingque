<template>
  <section class="insights-panel">
    <div class="insights-head">
      <div>
        <span>DECISION SIGNALS</span>
        <h3>可见度决策信号</h3>
        <p>用趋势、样本与模型覆盖判断结果是否可信，并把检测差距转成下一步动作。</p>
      </div>
      <RouterLink to="/workspace/optimizer">查看优化建议 →</RouterLink>
    </div>

    <div class="signal-grid">
      <article>
        <small>较上次检测</small>
        <strong :class="trendClass">{{ trendText }}</strong>
        <p>{{ trendHint }}</p>
      </article>
      <article>
        <small>有效模型覆盖</small>
        <strong>{{ availableProviders }}/{{ providers.length }}</strong>
        <p>{{ availableProviders >= 3 ? '具备跨模型比较基础' : '建议至少配置 3 个模型，降低单模型偏差' }}</p>
      </article>
      <article>
        <small>本次回答样本</small>
        <strong>{{ latest?.completedJobs ?? 0 }}</strong>
        <p v-if="latest?.failedJobs">{{ latest.failedJobs }} 个任务失败，解读结果时需留意</p>
        <p v-else>已完成的提示词 × 模型回答数</p>
      </article>
      <article>
        <small>提及到推荐差距</small>
        <strong>{{ recommendationGap }}</strong>
        <p>{{ recommendationHint }}</p>
      </article>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { VisibilityRun } from '@/api/visibility'
import type { AiProviderConfig } from '@/api/ai-providers'

const props = defineProps<{
  runs: VisibilityRun[]
  providers: AiProviderConfig[]
}>()

const scoredRuns = computed(() => props.runs.filter((run) => run.visibilityScore != null))
const latest = computed(() => scoredRuns.value[0] || props.runs[0] || null)
const previous = computed(() => scoredRuns.value[1] || null)
const availableProviders = computed(() => props.providers.filter(
  (provider) => provider.enabled && provider.apiKeyStatus === 'configured'
).length)
const trend = computed(() => {
  if (!latest.value || !previous.value) return null
  return Number(latest.value.visibilityScore || 0) - Number(previous.value.visibilityScore || 0)
})
const trendText = computed(() => {
  if (trend.value == null) return '待形成基线'
  const prefix = trend.value > 0 ? '+' : ''
  return `${prefix}${trend.value.toFixed(1)} 分`
})
const trendClass = computed(() => trend.value == null ? '' : trend.value >= 0 ? 'positive' : 'negative')
const trendHint = computed(() => {
  if (trend.value == null) return '至少完成两次检测后显示趋势'
  return trend.value >= 0 ? '可见度较上一有效批次提升' : '建议查看下滑提示词与竞品替代情况'
})
const gapValue = computed(() => {
  if (!latest.value) return null
  return Math.max(0, Number(latest.value.brandMentionRate || 0) - Number(latest.value.recommendRate || 0))
})
const recommendationGap = computed(() => gapValue.value == null ? '—' : `${gapValue.value.toFixed(1)}%`)
const recommendationHint = computed(() => {
  if (gapValue.value == null) return '完成检测后生成'
  return gapValue.value > 15 ? '品牌被提及但未被推荐，优先补强证据与差异化' : '提及与推荐衔接处于可控范围'
})
</script>

<style scoped>
.insights-panel {
  margin: 18px 0;
  padding: 22px;
  border: 1px solid #dbeafe;
  border-radius: 18px;
  background: linear-gradient(135deg, #f8fbff, #f0f9ff);
}

.insights-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 20px; }
.insights-head span { color: #2563eb; font-size: 11px; font-weight: 800; letter-spacing: .12em; }
.insights-head h3 { margin: 5px 0; color: #0f172a; }
.insights-head p { margin: 0; color: #64748b; font-size: 13px; }
.insights-head a { color: #1d4ed8; font-size: 13px; font-weight: 700; text-decoration: none; }
.signal-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 12px; margin-top: 18px; }
.signal-grid article { padding: 16px; border: 1px solid #e2e8f0; border-radius: 14px; background: rgba(255,255,255,.88); }
.signal-grid small { display: block; color: #64748b; }
.signal-grid strong { display: block; margin: 7px 0; color: #0f172a; font-size: 24px; }
.signal-grid strong.positive { color: #047857; }
.signal-grid strong.negative { color: #dc2626; }
.signal-grid p { margin: 0; color: #64748b; font-size: 12px; line-height: 1.5; }
@media (max-width: 900px) { .signal-grid { grid-template-columns: 1fr 1fr; } }
@media (max-width: 560px) { .insights-head { flex-direction: column; } .signal-grid { grid-template-columns: 1fr; } }
</style>
