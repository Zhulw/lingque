<template>
  <main class="platform-articles">
    <!-- 页头 -->
    <header class="page-header">
      <div>
        <h1>用户内容管理</h1>
        <p class="subtitle">参考主流厂商（阿里云内容安全、微信公众平台）设计，统一管控全平台各租户的内容生产、审核与发布状态</p>
        <div v-if="authorId" class="author-filter-bar">
          <span class="author-filter-tag">
            正在查看用户「{{ filterAuthorName }}」(ID: {{ authorId }}) 的内容
            <button class="clear-author-btn" @click="clearAuthorFilter">清除筛选</button>
          </span>
        </div>
      </div>
    </header>

    <!-- 统计卡片 -->
    <section class="metrics-grid">
      <div class="metric-card">
        <div class="metric-icon total-icon">📄</div>
        <div class="metric-info">
          <span class="label">文章总数</span>
          <span class="value">{{ stats.totalArticles }}</span>
        </div>
      </div>
      <div class="metric-card">
        <div class="metric-icon pub-icon">📢</div>
        <div class="metric-info">
          <span class="label">已发布文章</span>
          <span class="value text-success">{{ stats.publishedArticles }}</span>
        </div>
      </div>
      <div class="metric-card">
        <div class="metric-icon review-icon">⏳</div>
        <div class="metric-info">
          <span class="label">待审核</span>
          <span class="value text-warning">{{ stats.pendingReviewArticles }}</span>
        </div>
      </div>
      <div class="metric-card">
        <div class="metric-icon tenant-icon">🏢</div>
        <div class="metric-info">
          <span class="label">活跃租户数</span>
          <span class="value text-primary">{{ stats.totalTenants }}</span>
        </div>
      </div>
      <div class="metric-card">
        <div class="metric-icon author-icon">👤</div>
        <div class="metric-info">
          <span class="label">内容创作者数</span>
          <span class="value">{{ stats.totalAuthors }}</span>
        </div>
      </div>
      <div class="metric-card">
        <div class="metric-icon today-icon">📅</div>
        <div class="metric-info">
          <span class="label">今日新增</span>
          <span class="value text-info">{{ stats.todayArticles }}</span>
        </div>
      </div>
    </section>

    <!-- 筛选栏 -->
    <section class="filter-bar">
      <div class="search-input-wrap">
        <input
          v-model="filters.keyword"
          type="text"
          placeholder="搜索文章标题或摘要..."
          @keyup.enter="handleSearch"
        />
        <button class="search-btn" @click="handleSearch">搜索</button>
      </div>

      <div class="filter-options">
        <select v-model="filters.sourceType" @change="handleSearch" class="select-filter">
          <option value="">全部来源</option>
          <option value="ai">AI生成</option>
          <option value="manual">人工撰写</option>
          <option value="crawler">AI收录</option>
          <option value="upload">上传导入</option>
        </select>

        <select v-model="filters.reviewStatus" @change="handleSearch" class="select-filter">
          <option value="">全部审核状态</option>
          <option value="not_submitted">未提交</option>
          <option value="pending">待审核</option>
          <option value="approved">已通过</option>
          <option value="rejected">已驳回</option>
        </select>

        <select v-model="filters.publishStatus" @change="handleSearch" class="select-filter">
          <option value="">全部发布状态</option>
          <option value="published">已发布</option>
          <option value="unpublished">未发布</option>
        </select>

        <button class="refresh-icon-btn" @click="loadArticles" title="刷新列表">🔄</button>
      </div>
    </section>

    <!-- 数据表格 -->
    <section class="table-container">
      <div v-if="loading" class="loading-state">加载中...</div>

      <table v-else class="article-table">
        <thead>
          <tr>
            <th style="width:50px">ID</th>
            <th style="width:160px">文章标题</th>
            <th style="width:100px">所属租户</th>
            <th style="width:80px">创建者</th>
            <th style="width:72px">来源</th>
            <th style="width:72px">审核</th>
            <th style="width:72px">发布</th>
            <th style="width:72px">质量分</th>
            <th style="width:100px">创建时间</th>
            <th style="width:80px">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="articles.length === 0">
            <td colspan="10" class="empty-state">暂无内容数据</td>
          </tr>
          <tr v-for="article in articles" :key="article.id">
            <td class="mono">{{ article.id }}</td>
            <td class="title-cell">
              <span class="title-text" :title="article.title">{{ article.title }}</span>
            </td>
            <td>
              <span class="tenant-badge">{{ article.tenantName || '—' }}</span>
            </td>
            <td>{{ article.authorName || '—' }}</td>
            <td>
              <span :class="['source-pill', article.sourceType || '']">
                {{ sourceLabel(article.sourceType) }}
              </span>
            </td>
            <td>
              <span :class="['status-pill', article.reviewStatus || '']">
                {{ reviewLabel(article.reviewStatus) }}
              </span>
            </td>
            <td>
              <span :class="['status-pill', article.publishStatus === 'published' ? 'published' : 'unpublished']">
                {{ publishLabel(article.publishStatus) }}
              </span>
            </td>
            <td>
              <span v-if="article.qualityScore != null" :class="scoreClass(article.qualityScore)">
                {{ article.qualityScore.toFixed(1) }}
              </span>
              <span v-else class="no-score">—</span>
            </td>
            <td class="mono">{{ formatDate(article.createdAt) }}</td>
            <td>
              <button class="action-link" @click="openDetail(article)">查看详情</button>
            </td>
          </tr>
        </tbody>
      </table>

      <!-- 分页 -->
      <div class="pagination-bar" v-if="totalCount > pageSize">
        <button :disabled="currentPage <= 1" @click="goPage(currentPage - 1)">上一页</button>
        <span class="page-info">第 {{ currentPage }} / {{ totalPages }} 页（共 {{ totalCount }} 条）</span>
        <button :disabled="currentPage >= totalPages" @click="goPage(currentPage + 1)">下一页</button>
      </div>
    </section>

    <!-- 详情弹窗 -->
    <div v-if="detailVisible" class="modal-overlay" @click.self="detailVisible = false">
      <div class="modal-content detail-modal">
        <h2>文章详情</h2>
        <div class="detail-grid">
          <div class="detail-field">
            <label>ID</label>
            <span>{{ currentArticle?.id }}</span>
          </div>
          <div class="detail-field">
            <label>标题</label>
            <span>{{ currentArticle?.title }}</span>
          </div>
          <div class="detail-field">
            <label>所属租户</label>
            <span>{{ currentArticle?.tenantName || '—' }}</span>
          </div>
          <div class="detail-field">
            <label>创建者</label>
            <span>{{ currentArticle?.authorName || '—' }}</span>
          </div>
          <div class="detail-field">
            <label>来源类型</label>
            <span>{{ sourceLabel(currentArticle?.sourceType) }}</span>
          </div>
          <div class="detail-field">
            <label>内容类型</label>
            <span>{{ currentArticle?.contentType || '—' }}</span>
          </div>
          <div class="detail-field">
            <label>审核状态</label>
            <span>{{ reviewLabel(currentArticle?.reviewStatus) }}</span>
          </div>
          <div class="detail-field">
            <label>发布状态</label>
            <span>{{ publishLabel(currentArticle?.publishStatus) }}</span>
          </div>
          <div class="detail-field">
            <label>质量评分</label>
            <span>{{ currentArticle?.qualityScore != null ? currentArticle.qualityScore.toFixed(1) : '—' }}</span>
          </div>
          <div class="detail-field">
            <label>发布平台数</label>
            <span>{{ currentArticle?.publishedPlatformCount ?? 0 }}</span>
          </div>
          <div class="detail-field">
            <label>标签</label>
            <span>{{ currentArticle?.tags || '—' }}</span>
          </div>
          <div class="detail-field">
            <label>关键词</label>
            <span>{{ currentArticle?.keywords || '—' }}</span>
          </div>
          <div class="detail-field">
            <label>创建时间</label>
            <span>{{ currentArticle?.createdAt ? new Date(currentArticle.createdAt).toLocaleString('zh-CN') : '—' }}</span>
          </div>
          <div class="detail-field full-width">
            <label>摘要</label>
            <p class="summary-text">{{ currentArticle?.summary || '—' }}</p>
          </div>
          <div class="detail-field full-width">
            <label>正文</label>
            <div class="content-preview" v-html="truncateContent(currentArticle?.content || '')"></div>
          </div>
        </div>
        <button class="close-btn" @click="detailVisible = false">关闭</button>
      </div>
    </div>
  </main>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  getPlatformArticleStats,
  getPlatformArticles,
  getPlatformArticleCount,
  getPlatformArticle,
  sourceTypeLabels,
  reviewStatusLabels,
  publishStatusLabels,
  type PlatformArticle,
  type PlatformArticleStats
} from '@/api/platform'

const route = useRoute()
const router = useRouter()

// Stats
const stats = ref<PlatformArticleStats>({
  totalArticles: 0, publishedArticles: 0, pendingReviewArticles: 0,
  totalTenants: 0, totalAuthors: 0, todayArticles: 0
})

// Filters
const filters = ref({
  keyword: '',
  sourceType: '',
  reviewStatus: '',
  publishStatus: ''
})

const authorId = ref<number | null>(null)
const filterAuthorName = ref('')

// Pagination
const pageSize = 20
const currentPage = ref(1)
const totalCount = ref(0)
const totalPages = computed(() => Math.max(1, Math.ceil(totalCount.value / pageSize)))

// Data
const articles = ref<PlatformArticle[]>([])
const loading = ref(false)

// Detail
const detailVisible = ref(false)
const currentArticle = ref<PlatformArticle | null>(null)

function sourceLabel(val: string | null | undefined): string {
  return sourceTypeLabels[val || ''] || val || '—'
}

function reviewLabel(val: string | null | undefined): string {
  return reviewStatusLabels[val || ''] || val || '—'
}

function publishLabel(val: string | null | undefined): string {
  return publishStatusLabels[val || ''] || val || '—'
}

function formatDate(val: string | null | undefined): string {
  if (!val) return '—'
  const d = new Date(val)
  return d.toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' })
}

function scoreClass(score: number): string {
  if (score >= 80) return 'score-high'
  if (score >= 60) return 'score-mid'
  return 'score-low'
}

function truncateContent(content: string): string {
  if (!content) return '—'
  // 保留 HTML，截断到 2000 字
  return content.length > 2000 ? content.substring(0, 2000) + '...' : content
}

async function loadStats() {
  try {
    stats.value = await getPlatformArticleStats()
  } catch { /* ignore */ }
}

async function loadArticles() {
  loading.value = true
  try {
    const params: any = { ...filters.value }
    if (authorId.value) params.authorId = authorId.value
    const [data, count] = await Promise.all([
      getPlatformArticles({
        ...params,
        offset: (currentPage.value - 1) * pageSize,
        limit: pageSize
      }),
      getPlatformArticleCount(params)
    ])
    articles.value = data
    totalCount.value = count
  } catch {
    articles.value = []
    totalCount.value = 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  currentPage.value = 1
  loadArticles()
}

function goPage(page: number) {
  currentPage.value = page
  loadArticles()
}

function clearAuthorFilter() {
  authorId.value = null
  filterAuthorName.value = ''
  router.replace({ query: {} })
  currentPage.value = 1
  loadArticles()
}

async function openDetail(article: PlatformArticle) {
  try {
    currentArticle.value = await getPlatformArticle(article.id)
    detailVisible.value = true
  } catch {
    currentArticle.value = article
    detailVisible.value = true
  }
}

onMounted(() => {
  const qAuthorId = route.query.authorId
  const qAuthorName = route.query.authorName
  if (qAuthorId) {
    authorId.value = Number(qAuthorId)
    filterAuthorName.value = (qAuthorName as string) || ''
  }
  loadStats()
  loadArticles()
})
</script>

<style scoped>
.platform-articles {
  padding: 28px 32px;
  max-width: 1440px;
  margin: 0 auto;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 24px;
}

.page-header h1 {
  font-size: 26px;
  font-weight: 800;
  color: #0f172a;
  margin: 0;
}

.subtitle {
  margin: 6px 0 0;
  color: #64748b;
  font-size: 14px;
  line-height: 1.5;
}

/* Metric cards */
.metrics-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 14px;
  margin-bottom: 22px;
}

.metric-card {
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 16px;
  padding: 18px;
  display: flex;
  align-items: center;
  gap: 14px;
  box-shadow: 0 4px 16px rgba(0,0,0,0.04);
}

.metric-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  flex-shrink: 0;
}

.metric-icon.total-icon { background: #eef2ff; }
.metric-icon.pub-icon { background: #dcfce7; }
.metric-icon.review-icon { background: #fef9c3; }
.metric-icon.tenant-icon { background: #e0e7ff; }
.metric-icon.author-icon { background: #fce7f3; }
.metric-icon.today-icon { background: #e0f2fe; }

.metric-info { display: flex; flex-direction: column; }

.metric-info .label {
  font-size: 12px;
  color: #64748b;
  font-weight: 500;
}

.metric-info .value {
  font-size: 22px;
  font-weight: 800;
  color: #0f172a;
}

.text-success { color: #16a34a !important; }
.text-warning { color: #ca8a04 !important; }
.text-primary { color: #2563eb !important; }
.text-info { color: #0891b2 !important; }
.text-danger { color: #dc2626 !important; }

/* Filter bar */
.filter-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-bottom: 18px;
  flex-wrap: wrap;
}

.search-input-wrap {
  display: flex;
  flex: 1;
  max-width: 360px;
}

.search-input-wrap input {
  flex: 1;
  padding: 10px 14px;
  border: 1px solid #e2e8f0;
  border-radius: 10px 0 0 10px;
  font-size: 14px;
  outline: none;
  transition: border-color .2s;
}

.search-input-wrap input:focus { border-color: #2563eb; }

.search-btn {
  padding: 10px 18px;
  background: #1e293b;
  color: #fff;
  border: none;
  border-radius: 0 10px 10px 0;
  cursor: pointer;
  font-weight: 600;
  font-size: 13px;
}

.filter-options {
  display: flex;
  gap: 10px;
  align-items: center;
}

.select-filter {
  padding: 9px 12px;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  font-size: 13px;
  background: #fff;
  color: #334155;
  cursor: pointer;
  outline: none;
}

.refresh-icon-btn {
  padding: 8px 10px;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  background: #fff;
  cursor: pointer;
  font-size: 15px;
}

/* Table */
.table-container {
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 4px 16px rgba(0,0,0,0.04);
}

.loading-state {
  text-align: center;
  padding: 48px;
  color: #64748b;
  font-size: 15px;
}

.article-table {
  width: 100%;
  border-collapse: collapse;
}

.article-table th {
  background: #f8fafc;
  padding: 12px 14px;
  font-size: 12px;
  font-weight: 700;
  color: #64748b;
  text-transform: uppercase;
  letter-spacing: 0.5px;
  border-bottom: 1px solid #e2e8f0;
  text-align: left;
}

.article-table td {
  padding: 12px 14px;
  font-size: 13px;
  color: #334155;
  border-bottom: 1px solid #f1f5f9;
  vertical-align: middle;
}

.title-cell { max-width: 160px; }

.title-text {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-weight: 600;
}

.mono { font-family: 'SF Mono', monospace; font-size: 12px; color: #64748b; }

.tenant-badge {
  display: inline-block;
  padding: 3px 8px;
  background: #f1f5f9;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 600;
  max-width: 100px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.source-pill, .status-pill {
  display: inline-block;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 700;
}

.source-pill.ai { background: #e0f2fe; color: #0369a1; }
.source-pill.manual { background: #fce7f3; color: #be185d; }
.source-pill.crawler { background: #fef3c7; color: #92400e; }
.source-pill.upload { background: #e0e7ff; color: #3730a3; }

.status-pill.not_submitted { background: #f1f5f9; color: #64748b; }
.status-pill.pending { background: #fef9c3; color: #a16207; }
.status-pill.approved { background: #dcfce7; color: #166534; }
.status-pill.rejected { background: #fee2e2; color: #b91c1c; }
.status-pill.published { background: #dcfce7; color: #166534; }
.status-pill.unpublished { background: #f1f5f9; color: #64748b; }

.score-high { color: #16a34a; font-weight: 800; }
.score-mid { color: #ca8a04; font-weight: 800; }
.score-low { color: #dc2626; font-weight: 800; }
.no-score { color: #94a3b8; }

.action-link {
  background: none;
  border: 1px solid #e2e8f0;
  padding: 5px 12px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 12px;
  color: #2563eb;
  font-weight: 600;
  transition: all .2s;
}

.action-link:hover { background: #eff6ff; border-color: #93c5fd; }

.empty-state {
  text-align: center;
  padding: 48px;
  color: #94a3b8;
  font-size: 14px;
}

/* Pagination */
.pagination-bar {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 16px;
  padding: 14px;
  border-top: 1px solid #f1f5f9;
}

.pagination-bar button {
  padding: 7px 16px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #fff;
  cursor: pointer;
  font-size: 13px;
  font-weight: 600;
  color: #334155;
}

.pagination-bar button:disabled { opacity: 0.4; cursor: not-allowed; }

.page-info { font-size: 13px; color: #64748b; }

/* Detail modal */
.modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(15,23,42,0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  backdrop-filter: blur(4px);
}

.modal-content {
  background: #fff;
  border-radius: 20px;
  padding: 28px;
  width: 750px;
  max-height: 86vh;
  overflow-y: auto;
  box-shadow: 0 24px 64px rgba(0,0,0,0.2);
}

.modal-content h2 {
  margin: 0 0 20px;
  font-size: 20px;
  font-weight: 800;
}

.detail-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.detail-field { display: flex; flex-direction: column; gap: 4px; }

.detail-field.full-width { grid-column: 1 / -1; }

.detail-field label {
  font-size: 11px;
  font-weight: 700;
  color: #94a3b8;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.detail-field span {
  font-size: 14px;
  color: #0f172a;
  font-weight: 500;
}

.summary-text {
  margin: 0;
  font-size: 14px;
  color: #334155;
  line-height: 1.6;
  background: #f8fafc;
  padding: 12px;
  border-radius: 8px;
  max-height: 120px;
  overflow-y: auto;
}

.content-preview {
  font-size: 13px;
  color: #334155;
  line-height: 1.7;
  background: #f8fafc;
  padding: 14px;
  border-radius: 8px;
  max-height: 280px;
  overflow-y: auto;
}

.close-btn {
  margin-top: 20px;
  width: 100%;
  padding: 11px;
  background: #1e293b;
  color: #fff;
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 700;
  font-size: 14px;
}

@media (max-width: 1200px) {
  .metrics-grid { grid-template-columns: repeat(3, 1fr); }
}

@media (max-width: 768px) {
  .metrics-grid { grid-template-columns: repeat(2, 1fr); }
  .modal-content { width: 92vw; }
  .detail-grid { grid-template-columns: 1fr; }
}

.author-filter-bar {
  margin-top: 12px;
}

.author-filter-tag {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  background: #eff6ff;
  border: 1px solid #93c5fd;
  border-radius: 10px;
  padding: 8px 14px;
  font-size: 13px;
  color: #1e40af;
  font-weight: 600;
}

.clear-author-btn {
  background: #2563eb;
  color: #fff;
  border: none;
  border-radius: 6px;
  padding: 4px 12px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: background .2s;
}

.clear-author-btn:hover {
  background: #1d4ed8;
}
</style>
