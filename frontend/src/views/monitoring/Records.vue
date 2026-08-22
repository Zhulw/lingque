<template>
  <div class="records-page">
    <RecordsHero @refresh="loadRecords" />

    <RecordsFilterBar
      v-model:keyword="filterKeyword"
      v-model:channel="filterChannel"
      v-model:status="filterStatus"
      @search="loadRecords"
    />

    <RecordList
      :records="records"
      :rechecking-id="recheckingId"
      :retrying-ids="retryingIds"
      @retry="handleRetry"
      @recheck="handleRecheck"
    />

    <div v-if="loading" class="loading">加载中...</div>
    <div v-else-if="records.length === 0" class="empty">
      <p>暂无发布记录。发布文章后会在这里显示，并可对每篇发起 AI 引用回测。</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import type { ArticlePublishRecord } from '@/api/content'
import { getPublishRecords, retryPublishRecord } from '@/api/content'
import { notifyError, notifySuccess } from '@/utils/feedback'

import RecordList from './components/records/RecordList.vue'
import RecordsHero from './components/records/RecordsHero.vue'
import RecordsFilterBar from './components/records/RecordsFilterBar.vue'

const records = ref<ArticlePublishRecord[]>([])
const loading = ref(false)
const recheckingId = ref('')
const retryingIds = ref(new Set<string>())

const filterKeyword = ref('')
const filterChannel = ref('')
const filterStatus = ref('')

async function loadRecords() {
  loading.value = true
  try {
    records.value = await getPublishRecords({
      keyword: filterKeyword.value.trim() || undefined,
      channel: filterChannel.value || undefined,
      status: filterStatus.value || undefined
    })
  } catch (error) {
    notifyError(error, '加载发布记录失败')
  } finally {
    loading.value = false
  }
}

async function handleRetry(record: ArticlePublishRecord) {
  retryingIds.value.add(String(record.id))
  try {
    await retryPublishRecord(record.id)
    notifySuccess('已发起重试')
    await loadRecords()
  } catch (error) {
    notifyError(error, '重试失败')
  } finally {
    retryingIds.value.delete(String(record.id))
  }
}

async function handleRecheck(record: ArticlePublishRecord) {
  recheckingId.value = String(record.id)
  try {
    notifySuccess('回测已发起，请稍后到「AI 收录检测」查看 AI 引擎的最新引用结果')
    await loadRecords()
  } catch (error) {
    notifyError(error, '发起回测失败')
  } finally {
    recheckingId.value = ''
  }
}

onMounted(loadRecords)
</script>

<style scoped>
.records-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.loading,
.empty {
  padding: 24px;
  text-align: center;
  color: #5d736f;
  font-size: 13px;
}
</style>
