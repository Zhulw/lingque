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

    <div class="toolbar">
      <div class="time-range">
        <button 
          v-for="range in timeRanges" 
          :key="range.value"
          :class="['range-btn', { active: selectedRange === range.value }]"
          @click="selectTimeRange(range.value)"
        >
          {{ range.label }}
        </button>
      </div>
      <div class="actions">
        <button class="action-btn" @click="toggleSeries('mention')">
          <span :class="{ hidden: !showMention }">隐藏</span>
          <span v-else>显示</span> 提及率
        </button>
        <button class="action-btn" @click="toggleSeries('recommend')">
          <span :class="{ hidden: !showRecommend }">隐藏</span>
          <span v-else>显示</span> 推荐率
        </button>
        <button class="action-btn primary" @click="exportChart('png')">
          <i>📷</i> 导出图片
        </button>
        <button class="action-btn primary" @click="exportChart('csv')">
          <i>📊</i> 导出数据
        </button>
      </div>
    </div>

    <div class="chart-container">
      <VChart ref="chartRef" :option="chartOption" autoresize style="height: 260px" />
    </div>

    <div v-if="selectedPoint" class="point-detail">
      <h4>数据详情</h4>
      <p><strong>日期:</strong> {{ selectedPoint.date }}</p>
      <p><strong>提及率:</strong> {{ selectedPoint.mention }}%</p>
      <p><strong>推荐率:</strong> {{ selectedPoint.recommend }}%</p>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { LineChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent, ToolboxComponent } from 'echarts/components'

use([CanvasRenderer, LineChart, GridComponent, TooltipComponent, LegendComponent, ToolboxComponent])

const props = defineProps<{
  mentionPoints: string
  recommendPoints: string
  trendDates: string[]
}>()

const emit = defineEmits<{
  (e: 'timeRangeChange', range: string): void
}>()

const chartRef = ref()
const selectedRange = ref('7d')
const showMention = ref(true)
const showRecommend = ref(true)
const selectedPoint = ref<{ date: string; mention: number; recommend: number } | null>(null)

const timeRanges = [
  { label: '7天', value: '7d' },
  { label: '30天', value: '30d' },
  { label: '90天', value: '90d' },
  { label: '全部', value: 'all' }
]

function selectTimeRange(range: string) {
  selectedRange.value = range
  emit('timeRangeChange', range)
}

function toggleSeries(type: string) {
  if (type === 'mention') {
    showMention.value = !showMention.value
  } else {
    showRecommend.value = !showRecommend.value
  }
}

function exportChart(format: string) {
  const chart = chartRef.value?.chart
  if (!chart) return
  
  if (format === 'png') {
    const url = chart.getDataURL({
      type: 'png',
      pixelRatio: 2,
      backgroundColor: '#fff'
    })
    const link = document.createElement('a')
    link.download = `visibility-trend-${new Date().toISOString().slice(0, 10)}.png`
    link.href = url
    link.click()
  } else if (format === 'csv') {
    const mentionValues = parseValues(props.mentionPoints)
    const recommendValues = parseValues(props.recommendPoints)
    const maxVal = Math.max(...mentionValues, ...recommendValues, 100)
    const minVal = Math.min(...mentionValues, ...recommendValues, 0)
    const range = maxVal - minVal || 1
    const toReal = (pixelY: number) => Math.round(maxVal - ((pixelY - 24) / (220 - 48)) * range)
    
    let csv = '日期,提及率(%),推荐率(%)\n'
    props.trendDates.forEach((date, index) => {
      const mention = toReal(mentionValues[index] || 0)
      const recommend = toReal(recommendValues[index] || 0)
      csv += `${date},${mention},${recommend}\n`
    })
    
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.download = `visibility-trend-${new Date().toISOString().slice(0, 10)}.csv`
    link.href = url
    link.click()
    URL.revokeObjectURL(url)
  }
}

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

  const toReal = (pixelY: number) => Math.round(maxVal - ((pixelY - 24) / (220 - 48)) * range)
  const mentionReal = mentionValues.map(toReal)
  const recommendReal = recommendValues.map(toReal)

  const series: any[] = []
  
  if (showMention.value) {
    series.push({
      name: '提及率',
      type: 'line',
      smooth: true,
      symbol: 'circle',
      symbolSize: 8,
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
      },
      emphasis: {
        focus: 'series',
        itemStyle: {
          borderWidth: 3,
          borderColor: '#0f766e'
        }
      }
    })
  }
  
  if (showRecommend.value) {
    series.push({
      name: '推荐率',
      type: 'line',
      smooth: true,
      symbol: 'circle',
      symbolSize: 8,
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
      },
      emphasis: {
        focus: 'series',
        itemStyle: {
          borderWidth: 3,
          borderColor: '#f59e0b'
        }
      }
    })
  }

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
    series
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

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
  padding: 12px 16px;
  background: #f8fafc;
  border-radius: 12px;
}

.time-range {
  display: flex;
  gap: 8px;
}

.range-btn {
  padding: 6px 14px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  font-size: 12px;
  color: #64748b;
  cursor: pointer;
  transition: all 0.2s;
}

.range-btn:hover {
  border-color: #0f766e;
  color: #0f766e;
}

.range-btn.active {
  background: #0f766e;
  border-color: #0f766e;
  color: #fff;
}

.actions {
  display: flex;
  gap: 8px;
}

.action-btn {
  padding: 6px 12px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  font-size: 12px;
  color: #64748b;
  cursor: pointer;
  transition: all 0.2s;
  display: flex;
  align-items: center;
  gap: 4px;
}

.action-btn:hover {
  border-color: #0f766e;
  color: #0f766e;
}

.action-btn.primary {
  background: #0f766e;
  border-color: #0f766e;
  color: #fff;
}

.action-btn.primary:hover {
  background: #0d6b64;
  border-color: #0d6b64;
}

.action-btn i {
  font-size: 14px;
}

.action-btn .hidden {
  display: none;
}

.chart-container {
  position: relative;
}

.point-detail {
  margin-top: 16px;
  padding: 12px 16px;
  background: #f0fdf4;
  border: 1px solid #bbf7d0;
  border-radius: 8px;
}

.point-detail h4 {
  margin: 0 0 8px;
  font-size: 14px;
  color: #065f46;
}

.point-detail p {
  margin: 4px 0;
  font-size: 13px;
  color: #064e3b;
}
</style>