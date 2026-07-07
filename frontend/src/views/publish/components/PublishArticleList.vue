<template>
  <div class="article-list">
    <article v-for="item in articles" :key="item.id" class="article-item">
      <div>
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
}>()

defineEmits<{
  (event: 'publish', item: ArticleListItem): void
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
  justify-content: space-between;
  gap: 20px;
  padding: 18px;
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
.secondary-btn {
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
  opacity: 0.55;
  cursor: not-allowed;
}

.secondary-btn {
  padding: 12px 18px;
  background: #eef2ff;
  color: #1f2937;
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
