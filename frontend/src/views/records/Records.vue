<template>
  <div class="records-page">
    <RecordsHero @refresh="loadRecords" />

    <section class="records-card">
      <div class="card-head">
        <div>
          <h2>发布流水</h2>
          <p>当前已接入站内知识库发布，后续可扩展公众号、B2B 平台、媒体资源和自动发布。</p>
        </div>
      </div>

      <RecordsFilterBar
        v-model:keyword="keyword"
        v-model:channel="channel"
        v-model:status="status"
        @search="loadRecords"
      />

      <div v-if="loading" class="empty">加载中...</div>
      <div v-else-if="records.length === 0" class="empty">暂无发布记录。请先在“发布文章”中发布一篇文章。</div>

      <p v-if="errorText" class="error-text">{{ errorText }}</p>

      <RecordList
        v-else
        :records="records"
        :rechecking-id="recheckingId"
        @recheck="handleStartRecheck"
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
  keyword,
  channel,
  status,
  loading,
  recheckingId,
  errorText,
  loadRecords,
  startRecheck
} = usePublishRecords()

onMounted(loadRecords)

async function handleStartRecheck(record: ArticlePublishRecord) {
  const run = await startRecheck(record)
  if (run) {
    router.push(`/workspace/recheck/${run.runId}`)
  }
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
  margin-bottom: 18px;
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
</style>
