<template>
  <div class="article-list">
    <article v-for="item in articles" :key="item.id" class="article-item" :class="{ published: item.publishStatus === 'published' }">
      <div class="checkbox-wrap">
        <input
          type="checkbox"
          :checked="selectedIds.has(item.id)"
          :disabled="item.publishStatus === 'published'"
          @change="$emit('toggleSelect', item.id)"
        />
      </div>

      <div class="item-body">
        <div class="item-top">
          <span>{{ sourceLabel(item.sourceType) }}</span>
          <span>{{ publishLabel(item.publishStatus) }}</span>
          <span>评分 {{ item.qualityScore ?? '-' }}</span>
        </div>
        <h3>{{ item.title }}</h3>
        <div class="tags">
          <span v-for="tag in item.tags" :key="tag">{{ tag }}</span>
        </div>
      </div>

      <div class="actions">
        <a
          v-if="item.publishStatus === 'published'"
          class="secondary-btn"
          :href="`/article/${item.id}`"
          target="_blank"
        >
          查看公开页
        </a>
        <button
          v-else
          class="secondary-btn"
          type="button"
          :disabled="publishingId === item.id"
          @click="$emit('predict', item)"
        >
          发布前预测
        </button>
        <button
          v-if="item.publishStatus !== 'published'"
          class="matrix-btn"
          type="button"
          :disabled="publishingId === item.id"
          @click="$emit('matrixPublish', item)"
        >
          矩阵发布
        </button>
        <button
          class="primary-btn"
          type="button"
          :disabled="publishingId === item.id || item.publishStatus === 'published'"
          @click="$emit('publish', item)"
        >
          {{ item.publishStatus === 'published' ? '已发布' : publishingId === item.id ? '发布中...' : '发布到站内' }}
        </button>
      </div>
    </article>
  </div>
</template>

<script setup lang="ts">
import type { ArticleListItem } from '@/api/content'
import { publishLabel, sourceLabel } from '../utils'

defineProps<{
  articles: ArticleListItem[]
  publishingId: string
  selectedIds: Set<string>
}>()

defineEmits<{
  (event: 'publish', item: ArticleListItem): void
  (event: 'matrixPublish', item: ArticleListItem): void
  (event: 'predict', item: ArticleListItem): void
  (event: 'toggleSelect', id: string): void
}>()
</script>

<style scoped>
.article-list {
  display: grid;
  gap: 14px;
}

.article-item {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
  display: flex;
  gap: 16px;
  padding: 18px;
}

.article-item.published {
  opacity: 0.75;
}

.checkbox-wrap {
  display: flex;
  align-items: flex-start;
  padding-top: 4px;
  flex-shrink: 0;
}

.checkbox-wrap input[type="checkbox"] {
  width: 18px;
  height: 18px;
  cursor: pointer;
  accent-color: #2a1a12;
}

.checkbox-wrap input[type="checkbox"]:disabled {
  cursor: not-allowed;
  opacity: 0.4;
}

.item-body {
  flex: 1;
  min-width: 0;
}

.item-top,
.tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.item-top span,
.tags span {
  padding: 6px 10px;
  border-radius: 999px;
  background: #f1f5f9;
  color: #475569;
  font-size: 12px;
  font-weight: 800;
}

.article-item h3 {
  margin-top: 12px;
  font-size: 18px;
  line-height: 1.5;
}

.tags {
  margin-top: 12px;
}

.actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.primary-btn,
.secondary-btn,
.matrix-btn {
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
  background: #2a1a12;
  color: #ffffff;
}

.primary-btn:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.secondary-btn {
  padding: 12px 18px;
  background: #fde9ec;
  color: #1f2937;
}

.matrix-btn {
  padding: 12px 15px;
  border: 1px solid #d9dcfb;
  background: #f5f5ff;
  color: #5148c9;
}

h3 {
  margin: 0;
}

@media (max-width: 900px) {
  .article-item {
    flex-direction: column;
  }

  .actions {
    justify-content: flex-start;
  }
}
</style>
