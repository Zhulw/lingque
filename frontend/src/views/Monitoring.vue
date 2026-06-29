<template>
  <div>
    <div class="page-head">
      <div>
        <span>AI VISIBILITY</span>
        <h1>AI 可见度监测</h1>
        <p>追踪品牌在各平台的 AI 推荐表现</p>
      </div>
    </div>

    <div class="metric-grid" v-if="summary">
      <article class="metric">
        <div class="metric-top">
          <span>
            <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M3 3v18h18"></path><path d="m19 9-5 5-4-4-3 3"></path>
            </svg>
          </span>
        </div>
        <small>平均提及率</small>
        <strong>{{ formatPercent(summary.mentionRate) }}%</strong>
      </article>
      <article class="metric">
        <div class="metric-top">
          <span>
            <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M20 6 9 17l-5-5"></path>
            </svg>
          </span>
        </div>
        <small>平均推荐率</small>
        <strong>{{ formatPercent(summary.recommendRate) }}%</strong>
      </article>
      <article class="metric">
        <div class="metric-top">
          <span>
            <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M12 2v20"></path><path d="M2 12h20"></path>
            </svg>
          </span>
        </div>
        <small>总提及数</small>
        <strong>{{ summary.totalMentions || 0 }}</strong>
      </article>
      <article class="metric">
        <div class="metric-top">
          <span>
            <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M14 9V5a3 3 0 0 0-6 0v4"></path><rect width="18" height="11" x="3" y="11" rx="2" ry="2"></rect>
            </svg>
          </span>
        </div>
        <small>正面提及</small>
        <strong>{{ summary.positiveMentions || 0 }}</strong>
      </article>
    </div>

    <section class="panel">
      <div class="panel-head">
        <div>
          <h3>监测记录</h3>
          <p>各平台 AI 可见度数据</p>
        </div>
        <div class="page-actions">
          <select v-model="filterPlatform" class="filter-select" @change="loadRecords">
            <option value="">全部平台</option>
            <option value="ChatGPT">ChatGPT</option>
            <option value="Gemini">Gemini</option>
            <option value="Claude">Claude</option>
            <option value="Perplexity">Perplexity</option>
            <option value="文心一言">文心一言</option>
          </select>
        </div>
      </div>
      <div class="responsive-table">
        <table>
          <thead>
            <tr>
              <th>平台</th>
              <th>提及率</th>
              <th>推荐率</th>
              <th>总提及</th>
              <th>正面</th>
              <th>负面</th>
              <th>中性</th>
              <th>记录时间</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="record in records" :key="record.id">
              <td><b>{{ record.platform }}</b></td>
              <td>{{ formatPercent(record.mentionRate) }}%</td>
              <td>{{ formatPercent(record.recommendRate) }}%</td>
              <td>{{ record.totalMentions || 0 }}</td>
              <td><span style="color:#29a78f">{{ record.positiveMentions || 0 }}</span></td>
              <td><span style="color:#dc2626">{{ record.negativeMentions || 0 }}</span></td>
              <td>{{ record.neutralMentions || 0 }}</td>
              <td>{{ formatDate(record.recordedAt) }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-if="loading" class="loading">加载中...</div>
      <div v-if="!loading && records.length === 0" class="empty">暂无监测数据</div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getMonitoringSummary, getMonitoringRecords, type MonitoringRecord } from '@/api/monitoring'

const summary = ref<Record<string, number> | null>(null)
const records = ref<MonitoringRecord[]>([])
const loading = ref(true)
const filterPlatform = ref('')

onMounted(async () => {
  await Promise.all([loadSummary(), loadRecords()])
})

async function loadSummary() {
  try {
    summary.value = await getMonitoringSummary() as Record<string, number>
  } catch {
    summary.value = null
  }
}

async function loadRecords() {
  loading.value = true
  try {
    const result = await getMonitoringRecords({
      pageNo: 1, pageSize: 50,
      platform: filterPlatform.value || undefined
    })
    records.value = result.records
  } catch {
    records.value = []
  } finally {
    loading.value = false
  }
}

function formatPercent(val: number | undefined | null) {
  if (val == null) return '0.00'
  return Number(val).toFixed(2)
}

function formatDate(date: string) {
  if (!date) return '-'
  return date.replace('T', ' ').slice(0, 16)
}
</script>

<style scoped>
.filter-select { border: 1px solid #e7ebe7; border-radius: 8px; padding: 8px 12px; font-size: 13px; background: #fff; }
.loading, .empty { padding: 24px; text-align: center; color: #6d7f7b; }
</style>
