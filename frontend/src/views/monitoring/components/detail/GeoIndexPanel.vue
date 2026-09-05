<template>
  <section class="geo-index">
    <header class="geo-index__head">
      <div class="geo-index__title-wrap">
        <h3 class="geo-index__title lq-gradient-text">灵雀 GEO 指数</h3>
        <span class="geo-index__pill">五维综合可见度</span>
      </div>
      <span class="geo-index__verified" title="数据来自对各 AI 引擎的真实 API 查询，非建模估算">
        <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 12l2 2 4-4"/><circle cx="12" cy="12" r="9"/></svg>
        真实可证
      </span>
    </header>

    <div class="geo-index__score">
      <span class="geo-index__score-num">{{ composite }}</span>
      <span class="geo-index__score-unit">/ 100</span>
      <span class="geo-index__score-cap">综合评分 · 越高越优</span>
    </div>

    <ul class="geo-index__dims">
      <li
        v-for="dim in dims"
        :key="dim.label"
        class="geo-index__dim"
      >
        <div class="geo-index__dim-top">
          <span class="geo-index__dim-label">
            {{ dim.label }}
            <em v-if="dim.invert" class="geo-index__dim-flag" :title="dim.hint">↓ 越低越优</em>
            <em v-else class="geo-index__dim-flag geo-index__dim-flag--up" :title="dim.hint">↑ 越高越优</em>
          </span>
          <span class="geo-index__dim-val" :style="{ color: dim.color }">{{ dim.value.toFixed(1) }}%</span>
        </div>
        <div class="geo-index__track">
          <div
            class="geo-index__fill"
            :style="{ width: dim.value + '%', background: dim.color }"
          />
        </div>
      </li>
    </ul>

    <footer class="geo-index__foot">
      <span>基于 <strong>{{ queryCount }}</strong> 次真实引擎查询</span>
      <span class="geo-index__dot">·</span>
      <span>完成于 {{ completedAtText }}</span>
      <span class="geo-index__dot">·</span>
      <span class="geo-index__note">数据来自对各 AI 引擎的真实 API 查询，非建模估算</span>
    </footer>
  </section>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { VisibilityRunReport } from '@/api/visibility'
import { formatDate } from '../../utils'

const props = defineProps<{
  report: VisibilityRunReport
}>()

const overview = computed(() => props.report.overview)
const citations = computed(() => props.report.citations)

const mention = computed(() => (overview.value.brandMentionRate ?? 0) * 100)
const recommend = computed(() => (overview.value.recommendRate ?? 0) * 100)
const firstPlace = computed(() => (overview.value.firstPlaceRate ?? 0) * 100)
const owned = computed(() => (citations.value?.ownedCitationRate ?? 0) * 100)
const pressure = computed(() => (overview.value.competitorPressureRate ?? 0) * 100)

// 竞品压力为"越低越优"，逆向计入综合指数，使 composite 始终"越高越优"
const composite = computed(() =>
  Math.round((mention.value + recommend.value + firstPlace.value + owned.value + (100 - pressure.value)) / 5)
)

const dims = computed(() => [
  { label: '品牌提及率', value: mention.value, color: 'var(--lq-chart-cinnabar)', hint: '品牌在 AI 答案中被提及的频次', invert: false },
  { label: 'AI 推荐率', value: recommend.value, color: 'var(--lq-chart-jade)', hint: '品牌被列入首选服务商的比例', invert: false },
  { label: '首位占位率', value: firstPlace.value, color: 'var(--lq-chart-sky)', hint: '品牌进入推荐前三位的场景占比', invert: false },
  { label: '自有引用率', value: owned.value, color: 'var(--lq-chart-gold)', hint: '被引来源中自有域名的占比', invert: false },
  { label: '竞品压力', value: pressure.value, color: 'var(--lq-chart-violet)', hint: '竞品在主战场中的压制强度', invert: true }
])

const queryCount = computed(() => overview.value.totalJobs ?? overview.value.completedJobs ?? 0)
const completedAtText = computed(() => formatDate(overview.value.completedAt) || '—')
</script>

<style scoped>
.geo-index {
  background: var(--lq-color-surface);
  border: 1px solid var(--lq-color-border);
  border-radius: 16px;
  padding: 20px 22px;
  box-shadow: 0 4px 16px rgba(6, 78, 67, 0.04);
  position: relative;
  overflow: hidden;
}

.geo-index::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 3px;
  background: var(--lq-gradient-primary);
}

.geo-index__head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
}

.geo-index__title-wrap {
  display: flex;
  align-items: center;
  gap: 10px;
}

.geo-index__title {
  font-family: var(--lq-font-serif);
  font-size: 18px;
  font-weight: 800;
  margin: 0;
}

.geo-index__pill {
  font-size: 11px;
  font-weight: 600;
  color: var(--lq-color-text-muted);
  background: var(--lq-color-surface-soft, #f6f1e6);
  border: 1px solid var(--lq-color-border-subtle, #ece3d2);
  border-radius: 999px;
  padding: 2px 10px;
}

.geo-index__verified {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  font-weight: 700;
  color: var(--lq-color-jade);
  background: color-mix(in srgb, var(--lq-color-jade) 10%, #fff);
  border-radius: 999px;
  padding: 3px 9px;
}

.geo-index__score {
  display: flex;
  align-items: baseline;
  gap: 6px;
  margin-bottom: 18px;
}

.geo-index__score-num {
  font-size: 44px;
  font-weight: 900;
  line-height: 1;
  letter-spacing: -0.03em;
  background: var(--lq-gradient-primary);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
}

.geo-index__score-unit {
  font-size: 15px;
  font-weight: 700;
  color: var(--lq-color-text-muted);
}

.geo-index__score-cap {
  margin-left: auto;
  align-self: flex-end;
  font-size: 11.5px;
  color: var(--lq-color-text-muted);
}

.geo-index__dims {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.geo-index__dim-top {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  margin-bottom: 5px;
}

.geo-index__dim-label {
  font-size: 13px;
  font-weight: 600;
  color: var(--lq-color-text);
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.geo-index__dim-flag {
  font-size: 10px;
  font-style: normal;
  font-weight: 600;
  color: var(--lq-chart-violet);
  background: color-mix(in srgb, var(--lq-chart-violet) 10%, #fff);
  border-radius: 4px;
  padding: 1px 5px;
}

.geo-index__dim-flag--up {
  color: var(--lq-color-jade);
  background: color-mix(in srgb, var(--lq-color-jade) 10%, #fff);
}

.geo-index__dim-val {
  font-size: 14px;
  font-weight: 800;
  font-variant-numeric: tabular-nums;
}

.geo-index__track {
  height: 8px;
  border-radius: 999px;
  background: var(--lq-color-border-subtle, #ece3d2);
  overflow: hidden;
}

.geo-index__fill {
  height: 100%;
  border-radius: 999px;
  transition: width 0.5s cubic-bezier(0.22, 1, 0.36, 1);
}

.geo-index__foot {
  margin-top: 18px;
  padding-top: 12px;
  border-top: 1px solid var(--lq-color-border-subtle, #ece3d2);
  font-size: 11.5px;
  color: var(--lq-color-text-muted);
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px;
}

.geo-index__foot strong {
  color: var(--lq-color-text);
}

.geo-index__dot {
  opacity: 0.5;
}

.geo-index__note {
  color: var(--lq-color-jade);
  font-weight: 600;
}
</style>
