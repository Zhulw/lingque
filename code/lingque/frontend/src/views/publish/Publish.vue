<template>
  <div class="publish-page">
    <PublishHero @refresh="loadArticles" />

    <div v-if="stats.total > 0" class="stats-panel">
      <div class="stat-item">
        <span class="stat-value">{{ stats.total }}</span>
        <span class="stat-label">全部文章</span>
      </div>
      <div class="stat-item pending">
        <span class="stat-value">{{ stats.pending }}</span>
        <span class="stat-label">待发布</span>
      </div>
      <div class="stat-item success">
        <span class="stat-value">{{ stats.published }}</span>
        <span class="stat-label">已发布</span>
      </div>
      <div class="stat-item">
        <span class="stat-value">{{ stats.aiGenerated }}</span>
        <span class="stat-label">AI 生成</span>
      </div>
      <div class="stat-item">
        <span class="stat-value">{{ stats.avgQuality }}</span>
        <span class="stat-label">平均质量分</span>
      </div>
    </div>

    <section class="publish-card">
      <div class="card-head">
        <div>
          <h2>待发布文章</h2>
          <p>优先发布知识增强生成、质量评分较高、已人工检查过的文章。</p>
        </div>
        <div class="card-actions">
          <label class="select-all-label" v-if="selectableArticles.length > 0">
            <input
              type="checkbox"
              :checked="allSelected"
              @change="toggleSelectAll"
            />
            全选 {{ selectableArticles.length }} 篇
          </label>
          <button
            v-if="selectedIds.size > 0"
            class="batch-btn"
            type="button"
            :disabled="batchPublishing"
            @click="batchPublish"
          >
            {{ batchPublishing ? '批量发布中...' : `批量发布 (${selectedIds.size})` }}
          </button>
        </div>
      </div>

      <PublishFilterBar
        v-model="keyword"
        v-model:publish-status="publishStatus"
        @search="loadArticles"
      />

      <div v-if="loading" class="empty">加载中...</div>
      <div v-else-if="filteredArticles.length === 0" class="empty">暂无文章。请先在内容工坊生成并保存文章草稿。</div>

      <PublishArticleList
        v-else
        :articles="filteredArticles"
        :publishing-id="publishingId"
        :selected-ids="selectedIds"
        @publish="publishArticle"
        @toggle-select="toggleSelect"
      />

      <p v-if="message" class="success-text">{{ message }}</p>
      <p v-if="errorText" class="error-text">{{ errorText }}</p>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'

import PublishArticleList from './components/PublishArticleList.vue'
import PublishFilterBar from './components/PublishFilterBar.vue'
import PublishHero from './components/PublishHero.vue'
import { usePublishPage } from './composables/usePublishPage'

const {
  filteredArticles,
  keyword,
  publishStatus,
  loading,
  publishingId,
  batchPublishing,
  selectedIds,
  allSelected,
  selectableArticles,
  stats,
  message,
  errorText,
  loadArticles,
  publishArticle,
  toggleSelect,
  toggleSelectAll,
  batchPublish
} = usePublishPage()

onMounted(loadArticles)
</script>

<style scoped>
.publish-page {
  min-height: 100%;
  padding: 24px 32px 40px;
  background: #f6f7fb;
  box-sizing: border-box;
  color: #0f172a;
}

.publish-card {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
  margin-top: 18px;
  padding: 24px;
}

.stats-panel {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 14px;
  margin-top: 18px;
}

.stat-item {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  padding: 16px 18px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.04);
}

.stat-item .stat-value {
  font-size: 26px;
  font-weight: 800;
  color: #0f172a;
}

.stat-item .stat-label {
  font-size: 12px;
  font-weight: 700;
  color: #64748b;
}

.stat-item.pending .stat-value {
  color: #d97706;
}

.stat-item.success .stat-value {
  color: #047857;
}

@media (max-width: 900px) {
  .stats-panel {
    grid-template-columns: repeat(2, 1fr);
  }
}

.card-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 18px;
  gap: 16px;
}

.card-actions {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-shrink: 0;
}

.select-all-label {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 800;
  color: #475569;
  cursor: pointer;
}

.select-all-label input[type="checkbox"] {
  width: 18px;
  height: 18px;
  cursor: pointer;
  accent-color: #111827;
}

.batch-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 900;
  padding: 12px 18px;
  background: #111827;
  color: #ffffff;
}

.batch-btn:disabled {
  opacity: 0.55;
  cursor: not-allowed;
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

.success-text {
  margin-top: 16px;
  color: #047857;
  font-weight: 900;
}

.error-text {
  margin-top: 16px;
  color: #dc2626;
  font-weight: 900;
}

@media (max-width: 900px) {
  .card-head {
    flex-direction: column;
  }

  .card-actions {
    flex-wrap: wrap;
  }
}
</style>
