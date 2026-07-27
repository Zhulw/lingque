<template>
  <section class="dashboard-panel visibility-panel">
    <header class="panel-head">
      <div>
        <span class="panel-eyebrow">VISIBILITY TREND</span>
        <h2>AI 可见度趋势</h2>
        <p>提及率与推荐率的周期变化</p>
      </div>

      <div class="range-switch" aria-label="趋势时间范围">
        <button
          v-for="range in timeRanges"
          :key="range"
          :class="{ 'is-active': selectedRange === range }"
          type="button"
          @click="selectedRange = range"
        >
          {{ range }}天
        </button>
      </div>
    </header>

    <div class="trend-summary">
      <span>
        <i class="legend-line legend-line--mention"></i>
        提及率
        <strong>{{ latestMention }}</strong>
      </span>
      <span>
        <i class="legend-line legend-line--recommend"></i>
        推荐率
        <strong>{{ latestRecommend }}</strong>
      </span>
      <em v-if="periodChange !== null" :class="{ 'is-negative': periodChange < 0 }">
        {{ periodChange > 0 ? '+' : '' }}{{ periodChange }} 个百分点
      </em>
    </div>

    <div v-if="hasData" class="chart-wrap">
      <VChart :option="chartOption" autoresize />
    </div>

    <div v-else class="panel-empty panel-empty--chart">
      <span class="empty-visual">
        <i></i>
        <i></i>
        <i></i>
        <svg viewBox="0 0 120 52" aria-hidden="true">
          <path d="M2 43c17-2 21-20 36-18s17 10 30 3 21-22 50-24" />
        </svg>
      </span>
      <strong>暂无可见度趋势</strong>
      <p>完成首次 AI 诊断后，这里将展示真实变化。</p>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { LineChart } from 'echarts/charts'
import { GridComponent, TooltipComponent } from 'echarts/components'

use([CanvasRenderer, LineChart, GridComponent, TooltipComponent])

const props = defineProps<{
  trendDates: string[]
  mentionRates: Array<number | null>
  recommendRates: Array<number | null>
}>()

const timeRanges = [7, 30, 90] as const
const selectedRange = ref<(typeof timeRanges)[number]>(30)

const visibleDates = computed(() => props.trendDates.slice(-selectedRange.value))
const visibleMentionRates = computed(() => props.mentionRates.slice(-selectedRange.value))
const visibleRecommendRates = computed(() => props.recommendRates.slice(-selectedRange.value))

const hasData = computed(() => (
  [...visibleMentionRates.value, ...visibleRecommendRates.value]
    .some(value => value !== null)
))

function lastValue(values: Array<number | null>) {
  for (let index = values.length - 1; index >= 0; index -= 1) {
    if (values[index] !== null) return values[index]
  }
  return null
}

const latestMentionValue = computed(() => lastValue(visibleMentionRates.value))
const latestRecommendValue = computed(() => lastValue(visibleRecommendRates.value))
const latestMention = computed(() => latestMentionValue.value === null ? '--' : `${latestMentionValue.value}%`)
const latestRecommend = computed(() => latestRecommendValue.value === null ? '--' : `${latestRecommendValue.value}%`)

const periodChange = computed(() => {
  const values = visibleMentionRates.value.filter((value): value is number => value !== null)
  if (values.length < 2) return null
  return Number((values[values.length - 1] - values[0]).toFixed(1))
})

const chartOption = computed(() => ({
  animationDuration: 520,
  grid: {
    top: 18,
    right: 18,
    bottom: 24,
    left: 9,
    containLabel: true
  },
  tooltip: {
    trigger: 'axis',
    backgroundColor: 'rgba(255,255,255,0.98)',
    borderColor: '#dfe4ee',
    borderWidth: 1,
    padding: [9, 11],
    textStyle: {
      color: '#374151',
      fontSize: 12
    },
    axisPointer: {
      lineStyle: {
        color: '#c8cfdd',
        type: 'dashed'
      }
    },
    valueFormatter: (value: unknown) => value === null ? '--' : `${value}%`
  },
  xAxis: {
    type: 'category',
    boundaryGap: false,
    data: visibleDates.value,
    axisLine: {
      lineStyle: { color: '#e7ebf2' }
    },
    axisTick: { show: false },
    axisLabel: {
      color: '#919bad',
      fontSize: 11,
      interval: selectedRange.value === 90 ? 14 : selectedRange.value === 30 ? 4 : 0
    }
  },
  yAxis: {
    type: 'value',
    min: 0,
    max: 100,
    interval: 25,
    axisLine: { show: false },
    axisTick: { show: false },
    axisLabel: {
      color: '#9aa3b4',
      fontSize: 11,
      formatter: '{value}%'
    },
    splitLine: {
      lineStyle: {
        color: '#edf0f5',
        type: 'dashed'
      }
    }
  },
  series: [
    {
      name: '提及率',
      type: 'line',
      data: visibleMentionRates.value,
      smooth: 0.32,
      connectNulls: true,
      showSymbol: true,
      symbol: 'circle',
      symbolSize: 7,
      lineStyle: {
        width: 2.5,
        color: '#4f5bff'
      },
      itemStyle: {
        color: '#4f5bff',
        borderColor: '#fff',
        borderWidth: 2
      },
      areaStyle: {
        color: {
          type: 'linear',
          x: 0,
          y: 0,
          x2: 0,
          y2: 1,
          colorStops: [
            { offset: 0, color: 'rgba(79, 91, 255, 0.18)' },
            { offset: 1, color: 'rgba(79, 91, 255, 0.015)' }
          ]
        }
      }
    },
    {
      name: '推荐率',
      type: 'line',
      data: visibleRecommendRates.value,
      smooth: 0.32,
      connectNulls: true,
      showSymbol: true,
      symbol: 'circle',
      symbolSize: 7,
      lineStyle: {
        width: 2.5,
        color: '#16b8d4'
      },
      itemStyle: {
        color: '#16b8d4',
        borderColor: '#fff',
        borderWidth: 2
      }
    }
  ]
}))
</script>

<style scoped>
.dashboard-panel {
  min-width: 0;
  padding: 21px 22px;
  border: 1px solid var(--lq-color-border);
  border-radius: var(--lq-radius-lg);
  background: var(--lq-color-surface);
  box-shadow: var(--lq-shadow-xs);
}

.visibility-panel {
  min-height: 372px;
}

.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
}

.panel-eyebrow {
  color: var(--lq-color-primary);
  font-size: 10px;
  font-weight: 760;
  letter-spacing: 0.14em;
}

.panel-head h2 {
  margin: 5px 0 0;
  color: var(--lq-color-text);
  font-size: 18px;
  line-height: 1.25;
  letter-spacing: -0.015em;
}

.panel-head p {
  margin: 5px 0 0;
  color: var(--lq-color-text-muted);
  font-size: 12px;
}

.range-switch {
  display: flex;
  padding: 3px;
  border: 1px solid var(--lq-color-border);
  border-radius: 10px;
  background: var(--lq-color-surface-soft);
}

.range-switch button {
  min-width: 44px;
  height: 28px;
  padding: 0 8px;
  border: 0;
  border-radius: 7px;
  background: transparent;
  color: var(--lq-color-text-muted);
  font-size: 11px;
  font-weight: 650;
  cursor: pointer;
}

.range-switch button.is-active {
  background: #fff;
  color: var(--lq-color-primary);
  box-shadow: 0 2px 8px rgba(34, 43, 68, 0.08);
}

.trend-summary {
  min-height: 34px;
  display: flex;
  align-items: center;
  gap: 17px;
  margin-top: 17px;
  color: var(--lq-color-text-secondary);
  font-size: 11px;
}

.trend-summary span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.trend-summary strong {
  color: var(--lq-color-text);
  font-size: 13px;
}

.legend-line {
  width: 15px;
  height: 3px;
  border-radius: 999px;
}

.legend-line--mention {
  background: var(--lq-color-primary);
}

.legend-line--recommend {
  background: var(--lq-color-cyan);
}

.trend-summary em {
  margin-left: auto;
  color: var(--lq-color-success);
  font-size: 11px;
  font-style: normal;
  font-weight: 650;
}

.trend-summary em.is-negative {
  color: var(--lq-color-danger);
}

.chart-wrap {
  height: 258px;
}

.chart-wrap > div {
  width: 100%;
  height: 100%;
}

.panel-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  color: var(--lq-color-text-muted);
  text-align: center;
}

.panel-empty--chart {
  min-height: 250px;
}

.panel-empty strong {
  margin-top: 12px;
  color: var(--lq-color-text-secondary);
  font-size: 13px;
}

.panel-empty p {
  margin: 5px 0 0;
  font-size: 12px;
}

.empty-visual {
  position: relative;
  width: 120px;
  height: 52px;
}

.empty-visual svg {
  width: 100%;
  height: 100%;
  color: #c8cdfc;
}

.empty-visual svg path {
  stroke-width: 2.5;
}

.empty-visual i {
  position: absolute;
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #aeb6ff;
}

.empty-visual i:nth-child(1) { left: 33px; top: 21px; }
.empty-visual i:nth-child(2) { left: 68px; top: 24px; }
.empty-visual i:nth-child(3) { right: 7px; top: 1px; }

@media (max-width: 640px) {
  .panel-head {
    flex-direction: column;
  }

  .trend-summary {
    flex-wrap: wrap;
  }

  .trend-summary em {
    width: 100%;
    margin-left: 0;
  }
}
</style>
