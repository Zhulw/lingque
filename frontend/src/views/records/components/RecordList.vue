<template>
  <div class="record-list">
    <article v-for="record in records" :key="record.id" class="record-item">
      <div class="record-main">
        <div class="item-top">
          <span>{{ record.channelName || channelLabel(record.channel) }}</span>
          <span :class="['status-pill', record.publishStatus === 'success' ? 'success' : 'failed']">
            {{ statusLabel(record.publishStatus) }}
          </span>
          <span>{{ formatDate(record.publishedAt || record.createdAt) }}</span>
        </div>

        <h3>{{ record.articleTitle || '未命名文章' }}</h3>

        <p v-if="record.publicPath" class="path">{{ record.publicPath }}</p>
        <p v-if="record.errorMessage" class="error-line">{{ record.errorMessage }}</p>
      </div>

      <div class="actions">
        <a
          v-if="record.publicPath && record.publishStatus === 'success'"
          class="secondary-btn"
          :href="record.publicPath"
          target="_blank"
        >
          查看公开页
        </a>

        <button
          v-if="record.publishStatus === 'failed'"
          class="retry-btn"
          type="button"
          :disabled="retryingIds.has(record.id)"
          @click="$emit('retry', record)"
        >
          {{ retryingIds.has(record.id) ? '重试中...' : '重试发布' }}
        </button>

        <button
          class="primary-btn"
          type="button"
          :disabled="recheckingId === record.id || record.publishStatus !== 'success'"
          @click="$emit('recheck', record)"
        >
          {{ recheckingId === record.id ? '发起中...' : '发起回测' }}
        </button>
      </div>
    </article>
  </div>
</template>

<script setup lang="ts">
import type { ArticlePublishRecord } from '@/api/content'
import { channelLabel, formatDate, statusLabel } from '../utils'

defineProps<{
  records: ArticlePublishRecord[]
  recheckingId: string
  retryingIds: Set<string>
}>()

defineEmits<{
  (event: 'recheck', record: ArticlePublishRecord): void
  (event: 'retry', record: ArticlePublishRecord): void
}>()
</script>

<style scoped>
.record-list {
  display: grid;
  gap: 14px;
}

.record-item {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
  display: flex;
  justify-content: space-between;
  gap: 20px;
  padding: 18px;
}

.record-main {
  min-width: 0;
}

.item-top {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.item-top span,
.status-pill {
  padding: 6px 10px;
  border-radius: 999px;
  background: #f1f5f9;
  color: #475569;
  font-size: 12px;
  font-weight: 800;
}

.status-pill.success {
  background: #dcfce7;
  color: #166534;
}

.status-pill.failed {
  background: #fee2e2;
  color: #b91c1c;
}

.record-item h3 {
  margin-top: 12px;
  font-size: 18px;
  line-height: 1.5;
}

.path {
  margin-top: 10px;
  color: #2563eb;
  font-size: 13px;
  word-break: break-all;
}

.error-line {
  margin-top: 10px;
  color: #dc2626;
  font-size: 13px;
  word-break: break-all;
}

.actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.primary-btn,
.secondary-btn,
.retry-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 900;
  text-decoration: none;
}

.primary-btn {
  padding: 12px 18px;
  background: #111827;
  color: #ffffff;
}

.primary-btn:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

.secondary-btn {
  padding: 12px 18px;
  background: #eef2ff;
  color: #1f2937;
}

.retry-btn {
  padding: 12px 18px;
  background: #fef3c7;
  color: #92400e;
}

.retry-btn:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

h3,
p {
  margin: 0;
}

@media (max-width: 900px) {
  .record-item {
    flex-direction: column;
  }

  .actions {
    justify-content: flex-start;
  }
}
</style>
