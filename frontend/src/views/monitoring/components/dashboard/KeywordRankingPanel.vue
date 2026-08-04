<template>
  <section class="panel">
    <div class="panel-head">
      <div>
        <h3>关键词排名</h3>
        <p>按 AI 提问追踪品牌提及率、推荐率与平均顺位，识别可见度缺口。</p>
      </div>

      <button v-if="!loading" class="text-btn" type="button" @click="load">
        刷新
      </button>
    </div>

    <StateView
      v-if="errorMessage"
      state="error"
      title="关键词排名加载失败"
      :description="errorMessage"
      action-text="重试"
      @action="load"
    />

    <div v-if="loading" class="rank-skeleton" aria-busy="true">
      <div v-for="i in 5" :key="i" class="rank-skeleton-row">
        <AppSkeleton variant="text" width="55%" />
        <AppSkeleton variant="text" width="18%" />
        <AppSkeleton variant="text" width="12%" />
        <AppSkeleton variant="text" width="10%" />
        <AppSkeleton variant="text" width="14%" />
      </div>
    </div>

    <StateView
      v-else-if="items.length === 0"
      state="empty"
      title="暂无关键词数据"
      description="运行一次可见度检测后，即可看到各 AI 提问的品牌提及率、推荐率与排名变化。"
    />

    <div v-else class="rank-table-wrap">
      <table class="rank-table">
        <thead>
          <tr>
            <th>AI 提问</th>
            <th>提及率</th>
            <th>推荐率</th>
            <th>平均顺位</th>
            <th>可见度</th>
            <th>变化</th>
            <th>最近批次</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in items" :key="item.question">
            <td class="rank-question" :title="item.question">{{ item.question }}</td>
            <td>
              <div class="rate-cell">
                <span class="rate-bar">
                  <i :style="{ width: item.mentionRate + '%' }"></i>
                </span>
                <b>{{ item.mentionRate.toFixed(0) }}%</b>
                <small>{{ item.brandMentionCount }}/{{ item.answeredCount }}</small>
              </div>
            </td>
            <td>{{ item.recommendRate.toFixed(0) }}%</td>
            <td>{{ item.avgRankPosition ?? '-' }}</td>
            <td>{{ item.visibilityScore ?? '-' }}</td>
            <td>
              <span
                class="badge"
                :class="deltaClass(item.deltaDirection)"
                :title="deltaTitle(item)"
              >
                {{ deltaText(item) }}
              </span>
            </td>
            <td class="rank-run">{{ item.latestRunName }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { getKeywordRanking, type KeywordRankingItem } from '@/api/visibility'
import AppSkeleton from '@/components/common/AppSkeleton.vue'
import StateView from '@/components/common/StateView.vue'

const items = ref<KeywordRankingItem[]>([])
const loading = ref(false)
const errorMessage = ref('')

async function load() {
  loading.value = true
  errorMessage.value = ''
  try {
    const data = await getKeywordRanking(20)
    items.value = data.items || []
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '关键词排名加载失败'
  } finally {
    loading.value = false
  }
}

function deltaClass(direction: KeywordRankingItem['deltaDirection']) {
  if (direction === 'up') return 'success'
  if (direction === 'down') return 'danger'
  return 'neutral'
}

function deltaText(item: KeywordRankingItem) {
  if (item.deltaDirection === 'new') return '新收录'
  if (item.deltaDirection === 'up') return `+${item.mentionRateDelta ?? 0}%`
  if (item.deltaDirection === 'down') return `${item.mentionRateDelta ?? 0}%`
  return '持平'
}

function deltaTitle(item: KeywordRankingItem) {
  if (item.deltaDirection === 'new') return '该提问首次进入批次统计'
  return `提及率较上一批次变化 ${deltaText(item)}`
}

onMounted(load)
</script>

<style scoped>
.rank-skeleton {
  display: flex;
  flex-direction: column;
  gap: 18px;
  padding: 6px 2px;
}

.rank-skeleton-row {
  display: grid;
  grid-template-columns: 1fr 0.4fr 0.3fr 0.3fr 0.5fr;
  gap: 14px;
  align-items: center;
}

.rank-table-wrap {
  overflow-x: auto;
}

.rank-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}

.rank-table th {
  text-align: left;
  padding: 8px 10px;
  color: var(--muted);
  font-weight: 600;
  border-bottom: 1px solid var(--line);
  white-space: nowrap;
}

.rank-table td {
  padding: 9px 10px;
  border-bottom: 1px solid var(--line);
  white-space: nowrap;
}

.rank-table tbody tr:hover {
  background: #f7faf8;
}

.rank-question {
  max-width: 320px;
  overflow: hidden;
  text-overflow: ellipsis;
  font-weight: 600;
}

.rate-cell {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 140px;
}

.rate-bar {
  display: inline-block;
  width: 72px;
  height: 6px;
  border-radius: 999px;
  background: #edf0ec;
  overflow: hidden;
}

.rate-bar i {
  display: block;
  height: 100%;
  border-radius: 999px;
  background: var(--teal, #0f766e);
}

.rate-cell small {
  color: var(--muted);
}

.rank-run {
  color: var(--muted);
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
}
</style>
