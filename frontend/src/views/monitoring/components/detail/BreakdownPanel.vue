<template>
  <section class="panel breakdown-panel">
    <div class="panel-head">
      <div>
        <h3>地区与模型分群</h3>
        <p>按目标地区与模型角色拆分可见度表现，定位短板集中在哪类场景。</p>
      </div>
    </div>

    <div class="breakdown-tabs" role="tablist" aria-label="分群维度">
      <button
        v-for="tab in tabs"
        :key="tab.key"
        type="button"
        :class="{ active: activeTab === tab.key }"
        @click="activeTab = tab.key"
      >
        {{ tab.label }}
      </button>
    </div>

    <div v-if="breakdown.length === 0" class="breakdown-empty">
      暂无分群数据，完成检测后可按地区与模型查看表现差异。
    </div>

    <div v-else class="breakdown-table-wrap">
      <table class="breakdown-table">
        <thead>
          <tr>
            <th>{{ activeTab === 'region' ? '地区' : '模型' }}</th>
            <th>回答数</th>
            <th>提及</th>
            <th>推荐</th>
            <th>首推</th>
            <th>提及率</th>
            <th>推荐率</th>
            <th>平均分</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in breakdown" :key="item.dimension + item.label">
            <td class="dim-name">{{ item.label }}</td>
            <td>{{ item.answerCount }}</td>
            <td>{{ item.mentionedCount }}</td>
            <td>{{ item.recommendedCount }}</td>
            <td>{{ item.firstPlaceCount }}</td>
            <td>
              <span class="rate-bar"><span :style="{ width: `${Math.min(item.mentionRate, 100)}%` }"></span></span>
              {{ formatRate(item.mentionRate) }}%
            </td>
            <td>{{ formatRate(item.recommendRate) }}%</td>
            <td><b :class="scoreClass(item.avgScore)">{{ formatScore(item.avgScore) }}</b></td>
          </tr>
        </tbody>
      </table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import type { BreakdownItem } from '@/api/visibility'

const props = defineProps<{
  regionBreakdown: BreakdownItem[]
  modelBreakdown: BreakdownItem[]
}>()

const activeTab = ref<'region' | 'model'>('region')
const tabs = [
  { key: 'region' as const, label: '按地区分群' },
  { key: 'model' as const, label: '按模型分群' }
]

const breakdown = computed(() =>
  activeTab.value === 'region' ? props.regionBreakdown : props.modelBreakdown
)

function formatRate(value?: number) {
  return Number(value || 0).toFixed(2)
}

function formatScore(value?: number) {
  return Number(value || 0).toFixed(1)
}

function scoreClass(score?: number) {
  const value = Number(score || 0)
  if (value >= 70) return 'score-good'
  if (value >= 50) return 'score-mid'
  return 'score-bad'
}
</script>

<style scoped>
.breakdown-panel { margin: 18px 0; }
.breakdown-tabs { display: flex; gap: 6px; margin-bottom: 14px; }
.breakdown-tabs button {
  border: 1px solid #e4e9f2;
  background: #fff;
  color: #657087;
  border-radius: 8px;
  padding: 7px 13px;
  cursor: pointer;
}
.breakdown-tabs button.active { color: #2563eb; border-color: #bfdbfe; background: #eff6ff; }
.breakdown-table-wrap { overflow-x: auto; }
.breakdown-table { width: 100%; border-collapse: collapse; font-size: 13px; }
.breakdown-table th,
.breakdown-table td {
  padding: 11px 12px;
  border-bottom: 1px solid #edf0f5;
  text-align: left;
}
.breakdown-table th { color: #8490a4; font-weight: 500; background: #fafbfc; }
.dim-name { color: #1e293b; font-weight: 600; }
.rate-bar {
  display: inline-block;
  width: 56px;
  height: 5px;
  margin-right: 8px;
  border-radius: 5px;
  background: #e8edf5;
  vertical-align: middle;
  overflow: hidden;
}
.rate-bar span { display: block; height: 100%; background: #4f7cff; }
.score-good { color: #047857; }
.score-mid { color: #d97706; }
.score-bad { color: #dc2626; }
.breakdown-empty {
  padding: 18px;
  text-align: center;
  color: #8490a4;
  background: #fafbfc;
  border-radius: 8px;
}
</style>
