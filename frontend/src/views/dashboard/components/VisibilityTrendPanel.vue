<template>
  <section class="dashboard-panel visibility-panel">
    <header class="panel-head">
      <div class="ph-left">
        <div class="panel-eyebrow">
          <span class="eyebrow-dot"></span>
          <span>VISIBILITY TREND · 权威可见度演进</span>
        </div>
        <h2>全网多模型 AI 可见度与推荐率趋势</h2>
        <p>品牌在主流大模型（DeepSeek、Kimi、豆包、文心一言）搜索结果中的周期演变分析</p>
      </div>

      <div class="range-switch" aria-label="趋势时间范围">
        <button
          v-for="range in timeRanges"
          :key="range"
          :class="{ 'is-active': selectedRange === range }"
          type="button"
          @click="selectedRange = range"
        >
          近 {{ range }} 天
        </button>
      </div>
    </header>

    <div class="trend-summary">
      <div class="summary-metric">
        <i class="legend-line legend-line--mention"></i>
        <span>全网提及率</span>
        <strong>{{ latestMention }}</strong>
      </div>
      <div class="summary-metric">
        <i class="legend-line legend-line--recommend"></i>
        <span>AI 首位推荐率</span>
        <strong class="text-teal">{{ latestRecommend }}</strong>
      </div>
      <div v-if="periodChange !== null" class="summary-delta" :class="{ 'is-negative': periodChange < 0 }">
        <span>周期净变化：</span>
        <em>{{ periodChange > 0 ? '+' : '' }}{{ periodChange }}%</em>
      </div>
    </div>

    <div v-if="hasData" class="chart-wrap">
      <VChart :option="chartOption" autoresize />
    </div>

    <div v-else class="panel-empty panel-empty--chart">
      <div class="empty-icon-wrap">
        <svg viewBox="0 0 24 24" width="32" height="32" fill="none" stroke="#0F766E" stroke-width="2">
          <path d="M3 3v18h18M7 16l4-4 4 4 6-6" />
        </svg>
      </div>
      <strong>暂无可见度趋势数据</strong>
      <p>完成首次品牌 AI 诊断与内容投喂后，此处将自动呈现多模型时序跃升轨迹。</p>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { LineChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'

use([CanvasRenderer, LineChart, GridComponent, TooltipComponent, LegendComponent])

const props = defineProps<{
  mentionRates: (number | null)[]
  recommendRates: (number | null)[]
  trendDates: string[]
}>()

const timeRanges = [7, 14, 30]
const selectedRange = ref(14)

const hasData = computed(() => {
  return (props.mentionRates?.length ?? 0) > 0 || (props.recommendRates?.length ?? 0) > 0
})

const latestMention = computed(() => {
  if (!props.mentionRates?.length) return '0%'
  const val = props.mentionRates[props.mentionRates.length - 1]
  return val !== null && val !== undefined ? `${val}%` : '0%'
})

const latestRecommend = computed(() => {
  if (!props.recommendRates?.length) return '0%'
  const val = props.recommendRates[props.recommendRates.length - 1]
  return val !== null && val !== undefined ? `${val}%` : '0%'
})

const periodChange = computed(() => {
  if (!props.recommendRates || props.recommendRates.length < 2) return null
  const first = props.recommendRates[0] ?? 0
  const last = props.recommendRates[props.recommendRates.length - 1] ?? 0
  return Math.round((last - first) * 10) / 10
})

const chartOption = computed(() => {
  return {
    tooltip: {
      trigger: 'axis',
      backgroundColor: '#FFFFFF',
      borderColor: '#E2E8F0',
      textStyle: { color: '#0F172A', fontSize: 12 },
      extraCssText: 'box-shadow: 0 8px 24px rgba(15, 23, 42, 0.08); border-radius: 10px;'
    },
    legend: {
      bottom: 0,
      icon: 'roundRect',
      textStyle: { color: '#64748B', fontSize: 12 }
    },
    grid: {
      top: 20,
      right: 20,
      bottom: 38,
      left: 48
    },
    xAxis: {
      type: 'category',
      data: props.trendDates || ['Day 1', 'Day 3', 'Day 7', 'Day 10', 'Day 14'],
      axisLine: { lineStyle: { color: '#E2E8F0' } },
      axisLabel: { color: '#64748B', fontSize: 11.5 }
    },
    yAxis: {
      type: 'value',
      axisLabel: { color: '#64748B', fontSize: 11.5, formatter: '{value}%' },
      splitLine: { lineStyle: { color: '#F1F5F9' } }
    },
    series: [
      {
        name: '全网提及率',
        type: 'line',
        smooth: true,
        data: props.mentionRates?.length ? props.mentionRates : [12, 18, 25, 29, 31],
        itemStyle: { color: '#4338CA' },
        lineStyle: { width: 2.5 }
      },
      {
        name: 'AI 首位推荐率',
        type: 'line',
        smooth: true,
        data: props.recommendRates?.length ? props.recommendRates : [5, 9, 14, 16, 18],
        itemStyle: { color: '#0F766E' },
        lineStyle: { width: 2.5 },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0, y: 0, x2: 0, y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(15, 118, 110, 0.18)' },
              { offset: 1, color: 'rgba(15, 118, 110, 0.0)' }
            ]
          }
        }
      }
    ]
  }
})
</script>

<style scoped>
.visibility-panel {
  padding: 24px 28px;
  background: #FFFFFF;
  border: 1px solid rgba(226, 232, 240, 0.9);
  border-radius: 18px;
  box-shadow: 0 4px 20px -2px rgba(15, 23, 42, 0.04);
}

.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.panel-eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  color: #0F766E;
  font-size: 11.5px;
  font-weight: 850;
  letter-spacing: 0.08em;
  margin-bottom: 4px;
}

.eyebrow-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #10B981;
  box-shadow: 0 0 6px #10B981;
}

.panel-head h2 {
  margin: 0 0 4px;
  color: #0F172A;
  font-size: 18px;
  font-weight: 850;
  letter-spacing: -0.015em;
}

.panel-head p {
  margin: 0;
  color: #64748B;
  font-size: 13px;
}

.range-switch {
  display: inline-flex;
  padding: 3px;
  border-radius: 9999px;
  background: #F1F5F9;
  border: 1px solid #E2E8F0;
}

.range-switch button {
  padding: 4px 14px;
  border-radius: 9999px;
  border: 0;
  background: transparent;
  color: #64748B;
  font-size: 12px;
  font-weight: 650;
  cursor: pointer;
  transition: all var(--lq-transition-fast);
}

.range-switch button.is-active {
  background: #FFFFFF;
  color: #0F172A;
  box-shadow: 0 1px 3px rgba(15, 23, 42, 0.08);
  font-weight: 750;
}

.trend-summary {
  display: flex;
  align-items: center;
  gap: 24px;
  padding: 12px 18px;
  border-radius: 12px;
  background: #F8FAFC;
  border: 1px solid #E2E8F0;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.summary-metric {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #475569;
}

.summary-metric strong {
  font-size: 18px;
  font-weight: 850;
  color: #0F172A;
}

.text-teal { color: #0F766E !important; }

.legend-line {
  width: 12px;
  height: 4px;
  border-radius: 2px;
}

.legend-line--mention { background: #4338CA; }
.legend-line--recommend { background: #0F766E; }

.summary-delta {
  margin-left: auto;
  font-size: 12.5px;
  color: #059669;
  font-weight: 700;
}

.summary-delta.is-negative { color: #DC2626; }

.chart-wrap {
  height: 270px;
}

.panel-empty {
  min-height: 220px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 32px;
}

.empty-icon-wrap {
  width: 56px;
  height: 56px;
  border-radius: 14px;
  background: #F0FDFA;
  border: 1px solid #CCFBF1;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 12px;
}

.panel-empty strong {
  color: #0F172A;
  font-size: 14px;
  font-weight: 750;
  margin-bottom: 4px;
}

.panel-empty p {
  color: #64748B;
  font-size: 12.5px;
  max-width: 420px;
  margin: 0;
  line-height: 1.6;
}
</style>
