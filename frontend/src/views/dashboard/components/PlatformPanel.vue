<template>
  <section class="panel">
    <div class="section-head compact">
      <div>
        <span class="eyebrow">PLATFORM SIGNAL</span>
        <h2>平台表现</h2>
      </div>
    </div>

    <VChart :option="radarOption" autoresize style="height: 220px; margin-bottom: 14px;" />

    <div class="platform-list">
      <div v-for="platform in platforms" :key="platform.name" class="platform-item">
        <span class="platform-icon">{{ platform.icon }}</span>
        <div>
          <strong>{{ platform.name }}</strong>
          <i><span :style="{ width: platform.score + '%' }"></span></i>
        </div>
        <b>{{ platform.score }}%</b>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { RadarChart } from 'echarts/charts'
import { RadarComponent, TooltipComponent } from 'echarts/components'
import type { DashboardPlatformItem } from '@/api/dashboard'

use([CanvasRenderer, RadarChart, RadarComponent, TooltipComponent])

const props = defineProps<{
  platforms: DashboardPlatformItem[]
}>()

const radarOption = computed(() => ({
  tooltip: {
    trigger: 'item',
    backgroundColor: '#fff',
    borderColor: '#e2e8f0',
    textStyle: { color: '#334155', fontSize: 12 }
  },
  radar: {
    indicator: props.platforms.map(p => ({ name: p.name, max: 100 })),
    radius: '68%',
    center: ['50%', '52%'],
    splitNumber: 4,
    axisName: { color: '#64748b', fontSize: 11 },
    splitLine: { lineStyle: { color: '#f1f5f9' } },
    splitArea: { areaStyle: { color: ['rgba(15, 118, 110, 0.03)', 'rgba(15, 118, 110, 0.06)'] } },
    axisLine: { lineStyle: { color: '#e2e8f0' } }
  },
  series: [
    {
      type: 'radar',
      data: [
        {
          value: props.platforms.map(p => p.score),
          name: '平台得分',
          symbol: 'circle',
          symbolSize: 6,
          lineStyle: { width: 2, color: '#0f766e' },
          itemStyle: { color: '#0f766e' },
          areaStyle: { color: 'rgba(15, 118, 110, 0.15)' }
        }
      ]
    }
  ]
}))
</script>

<style scoped>
.panel {
  padding: 22px;
  border-radius: 26px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  box-shadow: 0 14px 36px rgba(15, 23, 42, 0.04);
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

.section-head.compact {
  margin-bottom: 14px;
}

.eyebrow {
  font-size: 12px;
  letter-spacing: 0.16em;
  font-weight: 800;
  color: #0f766e;
}

.platform-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.platform-item {
  display: grid;
  grid-template-columns: 34px 1fr 48px;
  gap: 12px;
  align-items: center;
}

.platform-icon {
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  border-radius: 12px;
  background: #f0fdfa;
  color: #0f766e;
  font-weight: 900;
}

.platform-item strong {
  color: #0f172a;
}

.platform-item i {
  display: block;
  height: 7px;
  margin-top: 8px;
  border-radius: 999px;
  background: #e2e8f0;
  overflow: hidden;
}

.platform-item i span {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, #0f766e, #14b8a6);
}

.platform-item b {
  color: #0f766e;
}
</style>
