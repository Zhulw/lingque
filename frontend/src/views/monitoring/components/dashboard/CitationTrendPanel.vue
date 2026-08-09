<template>
  <section class="trend-panel">
    <div class="trend-head">
      <div>
        <span>IMPACT TREND</span>
        <h3>可见度与引用增量</h3>
        <p>按有效检测批次比较，避免只凭单次回答判断 GEO 优化效果。</p>
      </div>
      <div class="metric-switch" aria-label="趋势指标">
        <button type="button" :class="{ active: metric === 'visibility' }" @click="metric = 'visibility'">可见度</button>
        <button type="button" :class="{ active: metric === 'citation' }" @click="metric = 'citation'">自有引用份额</button>
      </div>
    </div>

    <div v-if="trend.points.length" class="trend-body">
      <div class="trend-chart">
        <svg viewBox="0 0 720 220" role="img" :aria-label="`${metricLabel}批次趋势图`">
          <line v-for="line in gridLines" :key="line.y" x1="46" x2="704" :y1="line.y" :y2="line.y" class="grid-line" />
          <text v-for="line in gridLines" :key="`text-${line.y}`" x="38" :y="line.y + 4" text-anchor="end" class="axis-text">{{ line.label }}</text>
          <polyline v-if="chartPoints.length > 1" :points="polyline" class="trend-line" />
          <g v-for="point in chartPoints" :key="point.runId">
            <circle :cx="point.x" :cy="point.y" r="5" class="trend-dot"><title>{{ point.name }}：{{ point.value.toFixed(2) }}{{ metricSuffix }}</title></circle>
            <text :x="point.x" y="211" text-anchor="middle" class="date-text">{{ point.label }}</text>
          </g>
        </svg>
      </div>

      <aside class="trend-summary">
        <article>
          <small>较上一批可见度</small>
          <strong :class="deltaClass(trend.visibilityDelta)">{{ deltaText(trend.visibilityDelta, ' 分') }}</strong>
        </article>
        <article>
          <small>较上一批自有引用</small>
          <strong :class="deltaClass(trend.ownedCitationShareDelta)">{{ deltaText(trend.ownedCitationShareDelta, ' pp') }}</strong>
        </article>
        <article>
          <small>最新引用域名变化</small>
          <strong :class="deltaClass(trend.domainDelta)">{{ deltaText(trend.domainDelta, ' 个') }}</strong>
        </article>
        <p>{{ interpretation }}</p>
      </aside>
    </div>

    <div v-else class="trend-empty">完成至少一次可见度检测后生成引用趋势。</div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import type { VisibilityTrend } from '@/api/visibility'

const props = defineProps<{ trend: VisibilityTrend }>()
const metric = ref<'visibility' | 'citation'>('citation')
const metricLabel = computed(() => metric.value === 'visibility' ? '可见度' : '自有引用份额')
const metricSuffix = computed(() => metric.value === 'visibility' ? ' 分' : '%')
const values = computed(() => props.trend.points.map(point => Number(
  metric.value === 'visibility' ? point.visibilityScore || 0 : point.ownedCitationShare || 0
)))
const maxValue = computed(() => Math.max(100, Math.ceil(Math.max(...values.value, 0) / 10) * 10))
const chartPoints = computed(() => props.trend.points.map((point, index) => {
  const width = 658
  const x = 46 + (props.trend.points.length === 1 ? width / 2 : index * width / (props.trend.points.length - 1))
  const value = values.value[index] || 0
  const y = 190 - value / maxValue.value * 160
  return {
    runId: point.runId, name: point.runName, value, x, y,
    label: point.completedAt ? point.completedAt.slice(5, 10) : `#${index + 1}`
  }
}))
const polyline = computed(() => chartPoints.value.map(point => `${point.x},${point.y}`).join(' '))
const gridLines = computed(() => [0, 25, 50, 75, 100].map(percent => ({
  y: 190 - percent / 100 * 160,
  label: `${(maxValue.value * percent / 100).toFixed(0)}${metric.value === 'citation' ? '%' : ''}`
})))
const interpretation = computed(() => {
  if (props.trend.points.length < 2) return '当前只有一个有效批次，继续使用相同问题和模型检测后才能判断增量。'
  const citationDelta = Number(props.trend.ownedCitationShareDelta || 0)
  const visibilityDelta = Number(props.trend.visibilityDelta || 0)
  if (citationDelta > 0 && visibilityDelta > 0) return '品牌曝光与自有内容引用同步提升，当前优化方向产生了正向信号。'
  if (visibilityDelta > 0 && citationDelta <= 0) return '品牌提及有所提升，但内容权威性尚未转化为自有域名引用。'
  if (citationDelta > 0 && visibilityDelta <= 0) return '自有内容更常被引用，但品牌名称与推荐表达仍需加强。'
  return '可见度与引用尚未形成正向增量，建议检查风险问题和高频第三方来源。'
})

function deltaText(value?: number, suffix = '') {
  if (value == null) return '待形成基线'
  const number = Number(value)
  return `${number > 0 ? '+' : ''}${number.toFixed(2)}${suffix}`
}
function deltaClass(value?: number) {
  if (value == null || Number(value) === 0) return ''
  return Number(value) > 0 ? 'positive' : 'negative'
}
</script>

<style scoped>
.trend-panel { margin: 18px 0; padding: 22px; border: 1px solid #e1e8f3; border-radius: 18px; background: #fff; }
.trend-head { display: flex; justify-content: space-between; gap: 20px; }
.trend-head span { color: #7c3aed; font-size: 11px; font-weight: 800; letter-spacing: .12em; }
.trend-head h3 { margin: 5px 0; color: #0f172a; }
.trend-head p { margin: 0; color: #64748b; font-size: 13px; }
.metric-switch { display: flex; align-self: flex-start; padding: 3px; border-radius: 9px; background: #f1f5f9; }
.metric-switch button { padding: 7px 11px; border: 0; border-radius: 7px; background: transparent; color: #64748b; cursor: pointer; }
.metric-switch button.active { background: #fff; color: #5b21b6; box-shadow: 0 1px 4px rgba(15,23,42,.12); }
.trend-body { display: grid; grid-template-columns: minmax(0, 1fr) 230px; gap: 22px; margin-top: 18px; }
.trend-chart { min-width: 0; overflow-x: auto; }
.trend-chart svg { display: block; min-width: 620px; width: 100%; height: 220px; }
.grid-line { stroke: #e9edf4; stroke-width: 1; }
.axis-text, .date-text { fill: #94a3b8; font-size: 10px; }
.trend-line { fill: none; stroke: #7c3aed; stroke-width: 3; stroke-linecap: round; stroke-linejoin: round; }
.trend-dot { fill: #fff; stroke: #7c3aed; stroke-width: 3; }
.trend-summary { display: flex; flex-direction: column; gap: 9px; }
.trend-summary article { padding: 11px 13px; border-radius: 10px; background: #f8fafc; }
.trend-summary small { display: block; color: #64748b; }
.trend-summary strong { display: block; margin-top: 4px; color: #334155; font-size: 17px; }
.trend-summary strong.positive { color: #047857; } .trend-summary strong.negative { color: #dc2626; }
.trend-summary p { margin: 2px 0 0; color: #64748b; font-size: 12px; line-height: 1.6; }
.trend-empty { margin-top: 18px; padding: 24px; text-align: center; color: #94a3b8; background: #f8fafc; border-radius: 10px; }
@media (max-width: 860px) { .trend-body { grid-template-columns: 1fr; } .trend-summary { display: grid; grid-template-columns: repeat(3, 1fr); } .trend-summary p { grid-column: 1 / -1; } }
@media (max-width: 600px) { .trend-head { flex-direction: column; } .trend-summary { grid-template-columns: 1fr; } .trend-summary p { grid-column: auto; } }
</style>
