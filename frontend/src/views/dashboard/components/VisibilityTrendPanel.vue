<template>
  <section class="panel panel-large">
    <div class="section-head">
      <div>
        <span class="eyebrow">VISIBILITY SIGNAL</span>
        <h2>AI 可见度趋势</h2>
        <p>用于观察品牌在 AI 回答中的提及、推荐和语义占位变化。</p>
      </div>
      <div class="legend">
        <span><i class="teal"></i>提及率</span>
        <span><i class="gold"></i>推荐率</span>
      </div>
    </div>

    <VChart :option="chartOption" autoresize style="height: 260px" />
  </section>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { LineChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent } from 'echarts/components'

use([CanvasRenderer, LineChart, GridComponent, TooltipComponent, LegendComponent])

const props = defineProps<{
  mentionPoints: string
  recommendPoints: string
  trendDates: string[]
}>()

function parseValues(points: string): number[] {
  if (!points) return []
  return points.split(' ').map(p => {
    const parts = p.split(',')
    return parts.length >= 2 ? parseFloat(parts[1]) : 0
  })
}

const chartOption = computed(() => {
  const mentionValues = parseValues(props.mentionPoints)
  const recommendValues = parseValues(props.recommendPoints)
  const maxVal = Math.max(...mentionValues, ...recommendValues, 100)
  const minVal = Math.min(...mentionValues, ...recommendValues, 0)
  const range = maxVal - minVal || 1

  // Convert pixel y-coords to real values (inverted: higher pixel = lower value)
  const toReal = (pixelY: number) => Math.round(maxVal - ((pixelY - 24) / (220 - 48)) * range)
  const mentionReal = mentionValues.map(toReal)
  const recommendReal = recommendValues.map(toReal)

  return {
    tooltip: {
      trigger: 'axis',
      backgroundColor: '#fff',
      borderColor: '#e2e8f0',
      textStyle: { color: '#334155', fontSize: 12 },
      formatter(params: any) {
        let html = `<b>${params[0].axisValue}</b><br/>`
        params.forEach((p: any) => {
          html += `<span style="color:${p.color}">\u25CF</span> ${p.seriesName}: <b>${p.value}%</b><br/>`
        })
        return html
      }
    },
    grid: { top: 12, right: 16, bottom: 8, left: 44, containLabel: false },
    xAxis: {
      type: 'category',
      data: props.trendDates,
      axisLine: { lineStyle: { color: '#e2e8f0' } },
      axisTick: { show: false },
      axisLabel: { color: '#94a3b8', fontSize: 11 }
    },
    yAxis: {
      type: 'value',
      min: 0,
      max: 100,
      splitLine: { lineStyle: { color: '#f1f5f9', type: 'dashed' } },
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: '#94a3b8', fontSize: 11, formatter: '{value}%' }
    },
    series: [
      {
        name: '提及率',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 6,
        data: mentionReal,
        lineStyle: { width: 3, color: '#0f766e' },
        itemStyle: { color: '#0f766e' },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0, y: 0, x2: 0, y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(15, 118, 110, 0.18)' },
              { offset: 1, color: 'rgba(15, 118, 110, 0.02)' }
            ]
          }
        }
      },
      {
        name: '推荐率',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 6,
        data: recommendReal,
        lineStyle: { width: 3, color: '#f59e0b' },
        itemStyle: { color: '#f59e0b' },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0, y: 0, x2: 0, y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(245, 158, 11, 0.15)' },
              { offset: 1, color: 'rgba(245, 158, 11, 0.02)' }
            ]
          }
        }
      }
    ]
  }
})
</script>

<style scoped>
.panel {
  padding: 22px;
  border-radius: 26px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  box-shadow: 0 14px 36px rgba(15, 23, 42, 0.04);
}

.panel-large {
  min-height: 320px;
}

.section-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
  margin-bottom: 18px;
}

.section-head h2 {
  margin: 5px 0 0;
  color: #0f172a;
  font-size: 20px;
}

.section-head p {
  margin: 8px 0 0;
  color: #64748b;
  line-height: 1.6;
}

.eyebrow {
  font-size: 12px;
  letter-spacing: 0.16em;
  font-weight: 800;
  color: #0f766e;
}

.legend {
  display: flex;
  gap: 14px;
  color: #64748b;
  font-size: 13px;
}

.legend i {
  display: inline-block;
  width: 18px;
  height: 4px;
  margin-right: 6px;
  border-radius: 999px;
  vertical-align: middle;
}

.legend .teal {
  background: #0f766e;
}

.legend .gold {
  background: #f59e0b;
}
</style>
