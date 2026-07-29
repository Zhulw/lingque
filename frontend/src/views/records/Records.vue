<template>
  <div class="records-page">
    <RecordsHero @refresh="loadAll" />

    <section class="records-card">
      <div class="card-head">
        <div>
          <h2>发布流水</h2>
          <p>当前已接入站内知识库发布，后续可扩展公众号、B2B 平台、外部渠道和自动发布。</p>
        </div>
        <button
          v-if="records.length > 0"
          class="export-btn"
          type="button"
          @click="exportCsv"
        >
          导出 CSV
        </button>
      </div>

      <!-- Stats Panel -->
      <div v-if="stats" class="stats-panel">
        <div class="stat-item">
          <span class="stat-value">{{ stats.totalRecords }}</span>
          <span class="stat-label">总记录</span>
        </div>
        <div class="stat-item success">
          <span class="stat-value">{{ stats.successCount }}</span>
          <span class="stat-label">成功</span>
        </div>
        <div class="stat-item failed">
          <span class="stat-value">{{ stats.failedCount }}</span>
          <span class="stat-label">失败</span>
        </div>
        <div class="stat-item">
          <span class="stat-value">{{ stats.successRate }}%</span>
          <span class="stat-label">成功率</span>
        </div>
        <div class="stat-item">
          <span class="stat-value">{{ stats.todayCount }}</span>
          <span class="stat-label">今日发布</span>
        </div>
        <div class="stat-item">
          <span class="stat-value">{{ stats.thisWeekCount }}</span>
          <span class="stat-label">本周发布</span>
        </div>
      </div>

      <hr v-if="stats" class="stats-divider" />

      <RecordsFilterBar
        v-model:keyword="keyword"
        v-model:channel="channel"
        v-model:status="status"
        @search="loadRecords"
      />

      <div v-if="loading" class="empty">加载中...</div>
      <div v-else-if="records.length === 0" class="empty">暂无发布记录。请先在"发布文章"中发布一篇文章。</div>

      <p v-if="errorText" class="error-text">{{ errorText }}</p>

      <RecordList
        v-else
        :records="records"
        :rechecking-id="recheckingId"
        :retrying-ids="retryingIds"
        @recheck="handleStartRecheck"
        @retry="handleRetry"
      />
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import type { ArticlePublishRecord } from '@/api/content'

import RecordList from './components/RecordList.vue'
import RecordsFilterBar from './components/RecordsFilterBar.vue'
import RecordsHero from './components/RecordsHero.vue'
import { usePublishRecords } from './composables/usePublishRecords'

const router = useRouter()
const {
  records,
  stats,
  keyword,
  channel,
  status,
  loading,
  recheckingId,
  retryingIds,
  errorText,
  loadAll,
  loadRecords,
  startRecheck,
  retryRecord,
  exportCsv
} = usePublishRecords()

onMounted(loadAll)

async function handleStartRecheck(record: ArticlePublishRecord) {
  const run = await startRecheck(record)
  if (run) {
    router.push(`/workspace/recheck/${run.runId}`)
  }
}

async function handleRetry(record: ArticlePublishRecord) {
  await retryRecord(record)
}
</script>

<style scoped>
.records-page {
  min-height: 100%;
  padding: 24px 32px 40px;
  background: #f6f7fb;
  box-sizing: border-box;
  color: #0f172a;
}

.records-card {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
  margin-top: 18px;
  padding: 24px;
}

.card-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 18px;
  gap: 16px;
}

.export-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: 1px solid #d1d5db;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 900;
  font: inherit;
  padding: 10px 16px;
  background: #ffffff;
  color: #1f2937;
  flex-shrink: 0;
}

.export-btn:hover {
  background: #f9fafb;
}

.stats-panel {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 14px;
  margin-bottom: 0;
}

.stat-item {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 16px;
  padding: 16px;
  text-align: center;
}

.stat-item.success {
  background: #f0fdf4;
  border-color: #bbf7d0;
}

.stat-item.failed {
  background: #fef2f2;
  border-color: #fecaca;
}

.stat-value {
  display: block;
  font-size: 24px;
  font-weight: 900;
  color: #0f172a;
  line-height: 1.2;
}

.stat-item.success .stat-value {
  color: #166534;
}

.stat-item.failed .stat-value {
  color: #b91c1c;
}

.stat-label {
  display: block;
  margin-top: 4px;
  font-size: 13px;
  font-weight: 800;
  color: #64748b;
}

.stats-divider {
  margin: 18px 0;
  border: none;
  border-top: 1px solid #e5e7eb;
}

h2,
p {
  margin: 0;
}

.card-head p {
  margin-top: 10px;
  color: #64748b;
  line-height: 1.7;
}

.empty {
  padding: 36px;
  text-align: center;
  color: #64748b;
}

.error-text {
  margin-bottom: 16px;
  color: #dc2626;
  font-weight: 900;
}

@media (max-width: 1200px) {
  .stats-panel {
    grid-template-columns: repeat(3, 1fr);
  }
}

@media (max-width: 900px) {
  .card-head {
    flex-direction: column;
  }

  .stats-panel {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
