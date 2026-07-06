<template>
  <div class="publish-page">
    <section class="hero-card">
      <div>
        <div class="eyebrow">SITE PUBLISH</div>
        <h1>发布文章</h1>
        <p>将内容工坊中的文章发布为公开站内文章页，形成可访问、可引用、可回测的 GEO 内容资产。</p>
      </div>
      <button class="secondary-btn" type="button" @click="loadArticles">刷新文章</button>
    </section>

    <section class="publish-card">
      <div class="card-head">
        <div>
          <h2>待发布文章</h2>
          <p>优先发布知识增强生成、质量评分较高、已人工检查过的文章。</p>
        </div>
      </div>

      <div class="filters">
        <input v-model="keyword" placeholder="搜索文章标题" @keyup.enter="loadArticles" />
        <button class="secondary-btn" type="button" @click="loadArticles">查询</button>
      </div>

      <div v-if="loading" class="empty">加载中...</div>
      <div v-else-if="articles.length === 0" class="empty">暂无文章。请先在内容工坊生成并保存文章草稿。</div>

      <div v-else class="article-list">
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
              @click="publishArticle(item)"
            >
              {{ item.publishStatus === 'published' ? '已发布' : publishingId === item.id ? '发布中...' : '发布到站内' }}
            </button>
          </div>
        </article>
      </div>

      <p v-if="message" class="success-text">{{ message }}</p>
      <p v-if="errorText" class="error-text">{{ errorText }}</p>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import {
  getArticleList,
  publishSiteArticle,
  type ArticleListItem
} from '@/api/content'

const articles = ref<ArticleListItem[]>([])
const keyword = ref('')
const loading = ref(false)
const publishingId = ref('')
const message = ref('')
const errorText = ref('')

onMounted(() => {
  loadArticles()
})

async function loadArticles() {
  loading.value = true
  message.value = ''
  errorText.value = ''

  try {
    const data = await getArticleList({
      keyword: keyword.value || undefined
    })
    articles.value = Array.isArray(data)
      ? normalizeArticles(data)
      : normalizeArticles(data?.records || data?.items || [])
  } catch (error: any) {
    errorText.value = error?.message || '文章加载失败'
    articles.value = []
  } finally {
    loading.value = false
  }
}

async function publishArticle(item: ArticleListItem) {
  publishingId.value = item.id
  message.value = ''
  errorText.value = ''

  try {
    const result = await publishSiteArticle(item.id)
    item.publishStatus = result.publishStatus
    item.status = 'PUBLISHED'
    message.value = `发布成功：${result.publicPath}`
  } catch (error: any) {
    errorText.value = error?.message || '发布失败'
  } finally {
    publishingId.value = ''
  }
}

function normalizeArticles(list: any[]): ArticleListItem[] {
  return list.map(item => ({
    id: String(item.id),
    title: item.title || '未命名文章',
    status: item.status || 'DRAFT',
    sourceType: item.sourceType || item.source_type || '',
    generationRecordId: item.generationRecordId || item.generation_record_id,
    reviewStatus: item.reviewStatus || item.review_status,
    publishStatus: item.publishStatus || item.publish_status || 'unpublished',
    visibilityRecheckStatus: item.visibilityRecheckStatus || item.visibility_recheck_status,
    qualityScore: Number(item.qualityScore ?? item.quality_score ?? 0) || undefined,
    createdAt: item.createdAt || item.created_at || '',
    tags: item.tags || [],
    keywords: item.keywords || []
  }))
}

function sourceLabel(value?: string) {
  const map: Record<string, string> = {
    AI_GENERATION: 'AI 知识增强生成',
    MANUAL: '手动文章',
    UPLOAD: '上传文章'
  }
  return map[value || ''] || value || '-'
}

function publishLabel(value?: string) {
  return value === 'published' ? '已发布' : '未发布'
}
</script>

<style scoped>
.publish-page {
  min-height: 100%;
  padding: 24px 32px 40px;
  background: #f6f7fb;
  box-sizing: border-box;
  color: #0f172a;
}

.hero-card,
.publish-card,
.article-item {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
}

.hero-card {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  padding: 30px;
}

.eyebrow {
  margin-bottom: 8px;
  font-size: 12px;
  letter-spacing: 0.12em;
  color: #64748b;
  font-weight: 900;
}

h1,
h2,
h3,
p {
  margin: 0;
}

h1 {
  font-size: 32px;
}

.hero-card p,
.card-head p {
  margin-top: 10px;
  color: #64748b;
  line-height: 1.7;
}

.publish-card {
  margin-top: 18px;
  padding: 24px;
}

.card-head {
  margin-bottom: 18px;
}

.filters {
  display: grid;
  grid-template-columns: minmax(260px, 1fr) auto;
  gap: 12px;
  margin-bottom: 18px;
}

input {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #d1d5db;
  border-radius: 12px;
  padding: 12px 14px;
  font: inherit;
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

.article-list {
  display: grid;
  gap: 14px;
}

.article-item {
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
  .hero-card,
  .article-item {
    flex-direction: column;
  }

  .filters {
    grid-template-columns: 1fr;
  }

  .actions {
    justify-content: flex-start;
  }
}
</style>
