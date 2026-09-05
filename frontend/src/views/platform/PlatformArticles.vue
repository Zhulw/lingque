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
      <div class="metric-card" v-for="m in metricCards" :key="m.key">
        <div class="metric-icon" :class="m.key">●</div>
        <div class="metric-info">
          <span class="label">{{ m.label }}</span>
          <span class="value" :class="m.color">{{ m.value }}</span>
        </div>
      </div>
    </section>

    <!-- 数据可视化区域 -->
    <section class="charts-grid" v-if="!authorId">
      <div class="chart-card">
        <h3>近7天内容趋势</h3>
        <VChart v-if="trendOption" :option="trendOption" autoresize class="chart-instance" />
        <div v-else class="chart-empty">暂无趋势数据</div>
      </div>
      <div class="chart-card">
        <h3>来源分布</h3>
        <VChart v-if="sourceOption" :option="sourceOption" autoresize class="chart-instance" />
        <div v-else class="chart-empty">暂无来源数据</div>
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
        <select v-model="filters.tenantId" @change="handleSearch" class="select-filter">
          <option value="">全部租户</option>
          <option v-for="t in tenants" :key="t.id" :value="t.id">{{ t.name }}</option>
        </select>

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

        <button class="export-btn" @click="handleExport" title="导出当前筛选结果">导出</button>
        <button class="refresh-icon-btn" @click="loadAll" title="刷新列表">🔄</button>
      </div>
    </section>

    <!-- 批量操作栏 -->
    <div class="batch-bar" :class="{ 'is-active': selectedIds.size > 0 }">
      <span class="batch-count">已选 <strong>{{ selectedIds.size }}</strong> 篇</span>
      <button class="batch-btn approve-btn" @click="batchApprove">批量通过</button>
      <button class="batch-btn reject-btn" @click="batchReject">批量驳回</button>
      <button class="batch-btn clear-btn" @click="selectedIds = new Set()">取消选择</button>
    </div>

    <!-- 数据表格 -->
    <section class="table-container">
      <div v-if="loading" class="loading-state">加载中...</div>

      <table v-else class="article-table">
        <thead>
          <tr>
            <th style="width:36px">
              <input type="checkbox" :checked="allSelected" @change="toggleAll" title="全选" />
            </th>
            <th style="width:50px">ID</th>
            <th style="width:160px">文章标题</th>
            <th style="width:100px">所属租户</th>
            <th style="width:80px">创建者</th>
            <th style="width:72px">来源</th>
            <th style="width:72px">审核</th>
            <th style="width:72px">发布</th>
            <th style="width:80px">状态</th>
            <th style="width:72px">质量分</th>
            <th style="width:100px">创建时间</th>
            <th style="width:140px">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="articles.length === 0">
            <td colspan="12" class="empty-state">暂无内容数据</td>
          </tr>
          <tr v-for="article in articles" :key="article.id" :class="{ 'row-selected': selectedIds.has(article.id) }">
            <td>
              <input type="checkbox" :checked="selectedIds.has(article.id)" @change="toggleOne(article.id)" />
            </td>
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
              <select
                class="status-select"
                :value="article.status"
                @change="changeStatus(article, ($event.target as HTMLSelectElement).value)"
              >
                <option value="DRAFT">草稿</option>
                <option value="PUBLISHED">已发布</option>
                <option value="ARCHIVED">已归档</option>
              </select>
            </td>
            <td>
              <span v-if="article.qualityScore != null" :class="scoreClass(article.qualityScore)">
                {{ article.qualityScore.toFixed(1) }}
              </span>
              <span v-else class="no-score">—</span>
            </td>
            <td class="mono">{{ formatDate(article.createdAt) }}</td>
            <td>
              <div class="action-btns">
                <button class="action-link" @click="openDetail(article)">详情</button>
                <button
                  v-if="article.reviewStatus === 'pending'"
                  class="action-link approve-link"
                  @click="approveArticle(article)"
                >通过</button>
                <button
                  v-if="article.reviewStatus === 'pending'"
                  class="action-link reject-link"
                  @click="rejectArticle(article)"
                >驳回</button>
                <button
                  v-if="article.reviewStatus === 'approved' && article.publishStatus !== 'published'"
                  class="action-link approve-link"
                  @click="reviewArticleDirect(article, 'rejected')"
                >驳回</button>
              </div>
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

    <!-- 通知提示 -->
    <div v-if="toast.visible" :class="['toast', toast.type]">
      {{ toast.message }}
    </div>

    <!-- 详情弹窗 -->
    <div v-if="detailVisible" class="modal-overlay" @click.self="detailVisible = false">
      <div class="modal-content detail-modal">
        <h2>文章详情</h2>
        <div class="detail-grid">
          <div class="detail-field"><label>ID</label><span>{{ currentArticle?.id }}</span></div>
          <div class="detail-field"><label>标题</label><span>{{ currentArticle?.title }}</span></div>
          <div class="detail-field"><label>所属租户</label><span>{{ currentArticle?.tenantName || '—' }}</span></div>
          <div class="detail-field"><label>创建者</label><span>{{ currentArticle?.authorName || '—' }}</span></div>
          <div class="detail-field"><label>来源类型</label><span>{{ sourceLabel(currentArticle?.sourceType) }}</span></div>
          <div class="detail-field"><label>内容类型</label><span>{{ currentArticle?.contentType || '—' }}</span></div>
          <div class="detail-field"><label>审核状态</label><span>{{ reviewLabel(currentArticle?.reviewStatus) }}</span></div>
          <div class="detail-field"><label>发布状态</label><span>{{ publishLabel(currentArticle?.publishStatus) }}</span></div>
          <div class="detail-field"><label>质量评分</label><span>{{ currentArticle?.qualityScore != null ? currentArticle.qualityScore.toFixed(1) : '—' }}</span></div>
          <div class="detail-field"><label>发布平台数</label><span>{{ currentArticle?.publishedPlatformCount ?? 0 }}</span></div>
          <div class="detail-field"><label>标签</label><span>{{ currentArticle?.tags || '—' }}</span></div>
          <div class="detail-field"><label>关键词</label><span>{{ currentArticle?.keywords || '—' }}</span></div>
          <div class="detail-field"><label>创建时间</label><span>{{ currentArticle?.createdAt ? new Date(currentArticle.createdAt).toLocaleString('zh-CN') : '—' }}</span></div>
          <div class="detail-field full-width"><label>摘要</label><p class="summary-text">{{ currentArticle?.summary || '—' }}</p></div>
          <div class="detail-field full-width"><label>正文</label><div class="content-preview" v-html="truncateContent(currentArticle?.content || '')"></div></div>
        </div>
        <div v-if="currentArticle?.reviewStatus === 'pending'" class="detail-actions">
          <button class="detail-approve-btn" @click="approveFromDetail">审核通过</button>
          <button class="detail-reject-btn" @click="rejectFromDetail">审核驳回</button>
        </div>
        <button class="close-btn" @click="detailVisible = false">关闭</button>
      </div>
    </div>
  </main>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, reactive } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import VChart from 'vue-echarts'
import { use } from 'echarts/core'
import { LineChart, PieChart } from 'echarts/charts'
import { TitleComponent, TooltipComponent, LegendComponent, GridComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'

use([LineChart, PieChart, TitleComponent, TooltipComponent, LegendComponent, GridComponent, CanvasRenderer])

import {
  getPlatformArticleStats,
  getPlatformArticles,
  getPlatformArticleCount,
  getPlatformArticle,
  reviewPlatformArticle,
  batchReviewArticles,
  updatePlatformArticleStatus,
  getPlatformTrend,
  getPlatformSourceDistribution,
  exportPlatformArticlesCsv,
  sourceTypeLabels,
  reviewStatusLabels,
  publishStatusLabels,
  statusLabels,
  type PlatformArticle,
  type PlatformArticleStats,
  type TrendItem,
  type SourceDistItem
} from '@/api/platform'
import { getTenants, type CurrentTenant } from '@/api/tenant'
import { renderMarkdown } from '@/views/public-article/utils'

const route = useRoute()
const router = useRouter()

// Stats
const stats = ref<PlatformArticleStats>({
  totalArticles: 0, publishedArticles: 0, pendingReviewArticles: 0,
  totalTenants: 0, totalAuthors: 0, todayArticles: 0
})

const metricCards = computed(() => [
  { key: 'total', label: '文章总数', value: stats.value.totalArticles, color: '' },
  { key: 'pub', label: '已发布', value: stats.value.publishedArticles, color: 'text-success' },
  { key: 'review', label: '待审核', value: stats.value.pendingReviewArticles, color: 'text-warning' },
  { key: 'tenant', label: '活跃租户', value: stats.value.totalTenants, color: 'text-primary' },
  { key: 'author', label: '创作者数', value: stats.value.totalAuthors, color: '' },
  { key: 'today', label: '今日新增', value: stats.value.todayArticles, color: 'text-info' }
])

// Charts
const trendData = ref<TrendItem[]>([])
const sourceData = ref<SourceDistItem[]>([])

const trendOption = computed(() => {
  if (!trendData.value.length) return null
  return {
    tooltip: { trigger: 'axis' },
    legend: { data: ['总量', '通过', '驳回', '待审'], bottom: 0, textStyle: { fontSize: 11 } },
    grid: { left: 40, right: 16, top: 12, bottom: 30 },
    xAxis: { type: 'category', data: trendData.value.map(d => d.day.slice(5)), axisLabel: { fontSize: 10 } },
    yAxis: { type: 'value', minInterval: 1, axisLabel: { fontSize: 10 } },
    series: [
      { name: '总量', type: 'line', data: trendData.value.map(d => d.count), smooth: true, lineStyle: { width: 2 } },
      { name: '通过', type: 'line', data: trendData.value.map(d => d.approved_count), smooth: true, lineStyle: { width: 1, type: 'dashed' } },
      { name: '驳回', type: 'line', data: trendData.value.map(d => d.rejected_count), smooth: true, lineStyle: { width: 1, type: 'dashed' } },
      { name: '待审', type: 'line', data: trendData.value.map(d => d.pending_count), smooth: true, lineStyle: { width: 1, type: 'dashed' } }
    ]
  }
})

const sourceOption = computed(() => {
  if (!sourceData.value.length) return null
  const labelMap: Record<string, string> = { ai: 'AI生成', manual: '人工撰写', crawler: 'AI收录', upload: '上传导入', unknown: '未知' }
  return {
    tooltip: { trigger: 'item' },
    legend: { orient: 'vertical', right: 8, top: 'center', textStyle: { fontSize: 11 } },
    series: [{
      type: 'pie', radius: ['45%', '72%'], center: ['35%', '52%'],
      label: { show: false },
      emphasis: { label: { show: true, fontSize: 14, fontWeight: 'bold' } },
      data: sourceData.value.map(d => ({ name: labelMap[d.source_type] || d.source_type, value: d.count }))
    }]
  }
})

// Tenants
const tenants = ref<CurrentTenant[]>([])

// Filters
const filters = ref({
  keyword: '',
  tenantId: '',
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

// Selection
const selectedIds = ref(new Set<number>())
const allSelected = computed(() =>
  articles.value.length > 0 && articles.value.every(a => selectedIds.value.has(a.id))
)

function toggleOne(id: number) {
  const s = new Set(selectedIds.value)
  if (s.has(id)) s.delete(id)
  else s.add(id)
  selectedIds.value = s
}

function toggleAll() {
  if (allSelected.value) {
    selectedIds.value = new Set()
  } else {
    selectedIds.value = new Set(articles.value.map(a => a.id))
  }
}

// Detail
const detailVisible = ref(false)
const currentArticle = ref<PlatformArticle | null>(null)

// Toast
const toast = reactive({ visible: false, message: '', type: 'success' })
let toastTimer: ReturnType<typeof setTimeout> | null = null

function showToast(message: string, type: 'success' | 'error' = 'success') {
  toast.visible = true
  toast.message = message
  toast.type = type
  if (toastTimer) clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { toast.visible = false }, 3000)
}

// Labels
function sourceLabel(v: string | null | undefined) { return sourceTypeLabels[v || ''] || v || '—' }
function reviewLabel(v: string | null | undefined) { return reviewStatusLabels[v || ''] || v || '—' }
function publishLabel(v: string | null | undefined) { return publishStatusLabels[v || ''] || v || '—' }
function formatDate(v: string | null | undefined) {
  if (!v) return '—'
  const d = new Date(v)
  return d.toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' })
}
function scoreClass(score: number) {
  if (score >= 80) return 'score-high'
  if (score >= 60) return 'score-mid'
  return 'score-low'
}
function truncateContent(content: string) {
  if (!content) return '—'
  const truncated = content.length > 2000 ? content.substring(0, 2000) + '...' : content
  return renderMarkdown(truncated)
}

// Data loading
async function buildQuery(): Promise<any> {
  const p: any = {}
  if (filters.value.keyword) p.keyword = filters.value.keyword
  if (filters.value.tenantId) p.tenantId = Number(filters.value.tenantId)
  if (filters.value.sourceType) p.sourceType = filters.value.sourceType
  if (filters.value.reviewStatus) p.reviewStatus = filters.value.reviewStatus
  if (filters.value.publishStatus) p.publishStatus = filters.value.publishStatus
  if (authorId.value) p.authorId = authorId.value
  return p
}

async function loadStats() {
  try { stats.value = await getPlatformArticleStats() } catch { /* ignore */ }
}

async function loadTenants() {
  try {
    const resp = await getTenants({ pageSize: 200 })
    tenants.value = resp.records || []
  } catch { /* ignore */ }
}

async function loadTrend() {
  try { trendData.value = await getPlatformTrend() } catch { trendData.value = [] }
}

async function loadSourceDist() {
  try { sourceData.value = await getPlatformSourceDistribution() } catch { sourceData.value = [] }
}

async function loadArticles() {
  loading.value = true
  try {
    const params = await buildQuery()
    const [data, count] = await Promise.all([
      getPlatformArticles({ ...params, offset: (currentPage.value - 1) * pageSize, limit: pageSize }),
      getPlatformArticleCount(params)
    ])
    articles.value = data
    totalCount.value = count
    selectedIds.value = new Set()
  } catch {
    articles.value = []
    totalCount.value = 0
  } finally {
    loading.value = false
  }
}

async function loadAll() {
  await Promise.all([loadStats(), loadTrend(), loadSourceDist(), loadArticles()])
}

function handleSearch() { currentPage.value = 1; loadArticles() }
function goPage(page: number) { currentPage.value = page; loadArticles() }

function clearAuthorFilter() {
  authorId.value = null
  filterAuthorName.value = ''
  router.replace({ query: {} })
  currentPage.value = 1
  loadAll()
}

// Review actions
async function approveArticle(article: PlatformArticle) {
  if (!confirm(`确认审核通过文章「${article.title}」?`)) return
  try {
    await reviewPlatformArticle(article.id, 'approved')
    article.reviewStatus = 'approved'
    showToast('审核通过')
    loadStats()
  } catch (e: any) { showToast(e?.message || '操作失败', 'error') }
}

async function rejectArticle(article: PlatformArticle) {
  if (!confirm(`确认驳回文章「${article.title}」?`)) return
  try {
    await reviewPlatformArticle(article.id, 'rejected')
    article.reviewStatus = 'rejected'
    showToast('已驳回')
    loadStats()
  } catch (e: any) { showToast(e?.message || '操作失败', 'error') }
}

async function reviewArticleDirect(article: PlatformArticle, decision: 'approved' | 'rejected') {
  const label = decision === 'approved' ? '通过' : '驳回'
  if (!confirm(`确认${label}文章「${article.title}」?`)) return
  try {
    await reviewPlatformArticle(article.id, decision)
    article.reviewStatus = decision
    showToast(label === '通过' ? '审核通过' : '已驳回')
    loadStats()
  } catch (e: any) { showToast(e?.message || '操作失败', 'error') }
}

async function batchApprove() {
  if (selectedIds.value.size === 0) return
  if (!confirm(`确认批量通过 ${selectedIds.value.size} 篇文章?`)) return
  try {
    await batchReviewArticles([...selectedIds.value], 'approved')
    showToast(`已将 ${selectedIds.value.size} 篇文章审核通过`)
    loadAll()
  } catch (e: any) { showToast(e?.message || '操作失败', 'error') }
}

async function batchReject() {
  if (selectedIds.value.size === 0) return
  if (!confirm(`确认批量驳回 ${selectedIds.value.size} 篇文章?`)) return
  try {
    await batchReviewArticles([...selectedIds.value], 'rejected')
    showToast(`已将 ${selectedIds.value.size} 篇文章驳回`)
    loadAll()
  } catch (e: any) { showToast(e?.message || '操作失败', 'error') }
}

// Status management
async function changeStatus(article: PlatformArticle, newStatus: string) {
  if (newStatus === article.status) return
  try {
    await updatePlatformArticleStatus(article.id, newStatus)
    article.status = newStatus
    showToast(`状态已更新为「${statusLabels[newStatus] || newStatus}」`)
  } catch (e: any) { showToast(e?.message || '操作失败', 'error') }
}

// Export
async function handleExport() {
  try {
    const params = await buildQuery()
    await exportPlatformArticlesCsv(params)
    showToast('导出成功')
  } catch { showToast('导出失败', 'error') }
}

// Detail modal
async function openDetail(article: PlatformArticle) {
  try {
    currentArticle.value = await getPlatformArticle(article.id)
    detailVisible.value = true
  } catch {
    currentArticle.value = article
    detailVisible.value = true
  }
}

async function approveFromDetail() {
  if (!currentArticle.value) return
  await approveArticle(currentArticle.value)
  detailVisible.value = false
}

async function rejectFromDetail() {
  if (!currentArticle.value) return
  await rejectArticle(currentArticle.value)
  detailVisible.value = false
}

// Init
onMounted(() => {
  const qAuthorId = route.query.authorId
  const qAuthorName = route.query.authorName
  if (qAuthorId) {
    authorId.value = Number(qAuthorId)
    filterAuthorName.value = (qAuthorName as string) || ''
  }
  loadTenants()
  loadAll()
})
</script>

<style scoped>
.platform-articles {
  padding: 24px 28px;
  max-width: 1480px;
  margin: 0 auto;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 20px;
}

.page-header h1 {
  font-size: 24px;
  font-weight: 800;
  color: #0f172a;
  margin: 0;
}

.subtitle {
  margin: 4px 0 0;
  color: #64748b;
  font-size: 13px;
}

.author-filter-bar { margin-top: 10px; }

.author-filter-tag {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  background: #fde9ec;
  border: 1px solid #93c5fd;
  border-radius: 10px;
  padding: 8px 14px;
  font-size: 13px;
  color: #1e40af;
  font-weight: 600;
}

.clear-author-btn {
  background: #be123c;
  color: #fff;
  border: none;
  border-radius: 6px;
  padding: 4px 12px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}

.clear-author-btn:hover { background: #1d4ed8; }

/* Metric cards */
.metrics-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 12px;
  margin-bottom: 18px;
}

.metric-card {
  background: #fff;
  border: 1px solid #e6dccb;
  border-radius: 14px;
  padding: 14px 16px;
  display: flex;
  align-items: center;
  gap: 12px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.03);
}

.metric-icon {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  color: #94a3b8;
  flex-shrink: 0;
}

.metric-icon.total { background: #fde9ec; }
.metric-icon.pub { background: #dcfce7; }
.metric-icon.review { background: #fef9c3; }
.metric-icon.tenant { background: #e0e7ff; }
.metric-icon.author { background: #fce7f3; }
.metric-icon.today { background: #fce8ec; }

.metric-info { display: flex; flex-direction: column; min-width: 0; }
.metric-info .label { font-size: 11px; color: #64748b; font-weight: 500; }
.metric-info .value { font-size: 20px; font-weight: 800; color: #0f172a; }

.text-success { color: #16a34a !important; }
.text-warning { color: #ca8a04 !important; }
.text-primary { color: #be123c !important; }
.text-info { color: #0891b2 !important; }

/* Charts */
.charts-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
  margin-bottom: 18px;
}

.chart-card {
  background: #fff;
  border: 1px solid #e6dccb;
  border-radius: 14px;
  padding: 16px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.03);
}

.chart-card h3 {
  margin: 0 0 8px;
  font-size: 14px;
  font-weight: 700;
  color: #0f172a;
}

.chart-instance { width: 100%; height: 240px; }

.chart-empty {
  height: 240px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #94a3b8;
  font-size: 13px;
}

/* Filter bar */
.filter-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.search-input-wrap { display: flex; flex: 1; max-width: 320px; }

.search-input-wrap input {
  flex: 1;
  padding: 8px 12px;
  border: 1px solid #e6dccb;
  border-radius: 8px 0 0 8px;
  font-size: 13px;
  outline: none;
}

.search-input-wrap input:focus { border-color: #be123c; }

.search-btn {
  padding: 8px 16px;
  background: #1e293b;
  color: #fff;
  border: none;
  border-radius: 0 8px 8px 0;
  cursor: pointer;
  font-weight: 600;
  font-size: 12px;
}

.filter-options { display: flex; gap: 8px; align-items: center; }

.select-filter {
  padding: 7px 10px;
  border: 1px solid #e6dccb;
  border-radius: 8px;
  font-size: 12px;
  background: #fff;
  color: #334155;
  cursor: pointer;
  outline: none;
  max-width: 140px;
}

.refresh-icon-btn {
  padding: 7px 9px;
  border: 1px solid #e6dccb;
  border-radius: 8px;
  background: #fff;
  cursor: pointer;
  font-size: 14px;
}

.export-btn {
  padding: 7px 14px;
  border: 1px solid #be123c;
  border-radius: 8px;
  background: #be123c;
  color: #fff;
  cursor: pointer;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
  transition: background .15s;
}

.export-btn:hover { background: #1d4ed8; }

/* Batch bar */
.batch-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0;
  max-height: 0;
  overflow: hidden;
  transition: all 0.25s;
  margin-bottom: 0;
  opacity: 0;
}

.batch-bar.is-active {
  max-height: 48px;
  margin-bottom: 10px;
  opacity: 1;
  padding: 10px 14px;
  background: #fde9ec;
  border: 1px solid #93c5fd;
  border-radius: 12px;
}

.batch-count { font-size: 13px; color: #1e40af; }

.batch-btn {
  padding: 5px 14px;
  border-radius: 7px;
  border: none;
  cursor: pointer;
  font-size: 12px;
  font-weight: 600;
}

.approve-btn { background: #16a34a; color: #fff; }
.approve-btn:hover { background: #15803d; }
.reject-btn { background: #dc2626; color: #fff; }
.reject-btn:hover { background: #b91c1c; }
.clear-btn { background: #e6dccb; color: #475569; }
.clear-btn:hover { background: #cbd5e1; }

/* Table */
.table-container {
  background: #fff;
  border: 1px solid #e6dccb;
  border-radius: 14px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0,0,0,0.03);
}

.loading-state { text-align: center; padding: 40px; color: #64748b; font-size: 14px; }

.article-table { width: 100%; border-collapse: collapse; }

.article-table th {
  background: #f8fafc;
  padding: 10px 10px;
  font-size: 11px;
  font-weight: 700;
  color: #64748b;
  text-transform: uppercase;
  letter-spacing: 0.3px;
  border-bottom: 1px solid #e6dccb;
  text-align: left;
}

.article-table td {
  padding: 10px;
  font-size: 12px;
  color: #334155;
  border-bottom: 1px solid #f1f5f9;
  vertical-align: middle;
}

.row-selected { background: #f0f7ff; }

.title-cell { max-width: 160px; }

.title-text {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-weight: 600;
}

.mono { font-family: 'SF Mono', monospace; font-size: 11px; color: #64748b; }

.tenant-badge {
  display: inline-block;
  padding: 2px 7px;
  background: #f1f5f9;
  border-radius: 5px;
  font-size: 11px;
  font-weight: 600;
  max-width: 100px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.source-pill, .status-pill {
  display: inline-block;
  padding: 3px 8px;
  border-radius: 999px;
  font-size: 10px;
  font-weight: 700;
}

.source-pill.ai { background: #fce8ec; color: #0369a1; }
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

.status-select {
  padding: 4px 6px;
  border: 1px solid #e6dccb;
  border-radius: 6px;
  font-size: 11px;
  background: #fff;
  color: #334155;
  cursor: pointer;
  font-weight: 600;
  outline: none;
  min-width: 72px;
}

.status-select:focus { border-color: #be123c; }

.action-btns { display: flex; gap: 4px; flex-wrap: wrap; }

.action-link {
  background: none;
  border: 1px solid #e6dccb;
  padding: 3px 9px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 11px;
  color: #be123c;
  font-weight: 600;
  transition: all .15s;
  white-space: nowrap;
}

.action-link:hover { background: #fde9ec; border-color: #93c5fd; }

.approve-link { color: #16a34a; border-color: #bbf7d0; }
.approve-link:hover { background: #f0fdf4; }

.reject-link { color: #dc2626; border-color: #fecaca; }
.reject-link:hover { background: #fef2f2; }

.empty-state { text-align: center; padding: 40px; color: #94a3b8; font-size: 13px; }

/* Pagination */
.pagination-bar {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 14px;
  padding: 12px;
  border-top: 1px solid #f1f5f9;
}

.pagination-bar button {
  padding: 6px 14px;
  border: 1px solid #e6dccb;
  border-radius: 7px;
  background: #fff;
  cursor: pointer;
  font-size: 12px;
  font-weight: 600;
  color: #334155;
}

.pagination-bar button:disabled { opacity: 0.4; cursor: not-allowed; }
.page-info { font-size: 12px; color: #64748b; }

/* Toast */
.toast {
  position: fixed;
  top: 20px;
  right: 20px;
  padding: 12px 24px;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 600;
  z-index: 2000;
  animation: toastIn 0.3s ease;
}

.toast.success { background: #dcfce7; color: #166534; border: 1px solid #86efac; }
.toast.error { background: #fee2e2; color: #b91c1c; border: 1px solid #fca5a5; }

@keyframes toastIn {
  from { opacity: 0; transform: translateY(-12px); }
  to { opacity: 1; transform: translateY(0); }
}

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
  border-radius: 18px;
  padding: 24px;
  width: 750px;
  max-height: 86vh;
  overflow-y: auto;
  box-shadow: 0 24px 64px rgba(0,0,0,0.2);
}

.modal-content h2 { margin: 0 0 16px; font-size: 18px; font-weight: 800; }

.detail-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.detail-field { display: flex; flex-direction: column; gap: 3px; }
.detail-field.full-width { grid-column: 1 / -1; }

.detail-field label {
  font-size: 10px;
  font-weight: 700;
  color: #94a3b8;
  text-transform: uppercase;
  letter-spacing: 0.3px;
}

.detail-field span { font-size: 13px; color: #0f172a; font-weight: 500; }

.summary-text {
  margin: 0;
  font-size: 13px;
  color: #334155;
  line-height: 1.6;
  background: #f8fafc;
  padding: 10px;
  border-radius: 8px;
  max-height: 100px;
  overflow-y: auto;
}

.content-preview {
  font-size: 12px;
  color: #334155;
  line-height: 1.7;
  background: #f8fafc;
  padding: 12px;
  border-radius: 8px;
  max-height: 240px;
  overflow-y: auto;
}

.detail-actions {
  display: flex;
  gap: 10px;
  margin-top: 16px;
}

.detail-approve-btn {
  flex: 1;
  padding: 10px;
  background: #16a34a;
  color: #fff;
  border: none;
  border-radius: 10px;
  cursor: pointer;
  font-weight: 700;
  font-size: 14px;
}

.detail-approve-btn:hover { background: #15803d; }

.detail-reject-btn {
  flex: 1;
  padding: 10px;
  background: #dc2626;
  color: #fff;
  border: none;
  border-radius: 10px;
  cursor: pointer;
  font-weight: 700;
  font-size: 14px;
}

.detail-reject-btn:hover { background: #b91c1c; }

.close-btn {
  margin-top: 14px;
  width: 100%;
  padding: 10px;
  background: #1e293b;
  color: #fff;
  border: none;
  border-radius: 10px;
  cursor: pointer;
  font-weight: 700;
  font-size: 13px;
}

@media (max-width: 1200px) {
  .metrics-grid { grid-template-columns: repeat(3, 1fr); }
  .charts-grid { grid-template-columns: 1fr; }
}

@media (max-width: 768px) {
  .metrics-grid { grid-template-columns: repeat(2, 1fr); }
  .modal-content { width: 92vw; }
  .detail-grid { grid-template-columns: 1fr; }
}

/* 内容审核后台视觉升级 */
.platform-articles {
  padding: 30px 32px 44px;
  color: #17223b;
}

.platform-articles .page-header h1 {
  color: #1b2743;
  font-size: 25px;
  letter-spacing: -0.035em;
}

.platform-articles .subtitle {
  color: #7b879d;
}

.platform-articles .author-filter-tag,
.platform-articles .batch-bar.is-active {
  border-color: rgba(91, 85, 232, 0.2);
  border-radius: 12px;
  background: #f0efff;
  color: #4c46cd;
}

.platform-articles .clear-author-btn,
.platform-articles .export-btn {
  border-radius: 10px;
  background: linear-gradient(135deg, #5b55e8 0%, #129c8c 100%);
}

.platform-articles .clear-author-btn:hover,
.platform-articles .export-btn:hover {
  background: linear-gradient(135deg, #4842c8 0%, #08796f 100%);
}

.platform-articles .metric-card,
.platform-articles .chart-card,
.platform-articles .table-container {
  border-color: #e4e9f2;
  border-radius: 17px;
  box-shadow: 0 5px 16px rgba(23, 34, 59, 0.045);
}

.platform-articles .metric-card:hover,
.platform-articles .chart-card:hover {
  border-color: rgba(91, 85, 232, 0.22);
  box-shadow: 0 12px 26px rgba(23, 34, 59, 0.08);
}

.platform-articles .metric-icon.total,
.platform-articles .metric-icon.author,
.platform-articles .metric-icon.today {
  background: #f0efff;
}

.platform-articles .metric-icon.tenant {
  background: #effbf8;
}

.platform-articles .text-primary,
.platform-articles .batch-count,
.platform-articles .action-link {
  color: #5b55e8 !important;
}

.platform-articles .search-input-wrap input,
.platform-articles .select-filter,
.platform-articles .refresh-icon-btn,
.platform-articles .status-select {
  border-color: #e4e9f2;
  border-radius: 10px;
}

.platform-articles .search-input-wrap input:focus,
.platform-articles .status-select:focus {
  border-color: rgba(91, 85, 232, 0.6);
  box-shadow: 0 0 0 4px rgba(91, 85, 232, 0.09);
}

.platform-articles .article-table th {
  color: #7b879d;
  border-bottom-color: #edf1f7;
  background: #f7f8fc;
}

.platform-articles .article-table td {
  color: #53617a;
  border-bottom-color: #edf1f7;
}

.platform-articles .article-table tbody tr:hover {
  background: #f8f9ff;
}

.platform-articles .source-pill.ai,
.platform-articles .source-pill.upload {
  background: #f0efff;
  color: #4c46cd;
}

.platform-articles .source-pill.manual {
  background: #effbf8;
  color: #0e8f82;
}

.platform-articles .action-link:hover {
  border-color: rgba(91, 85, 232, 0.28);
  background: #f0efff;
}

.platform-articles .modal-content {
  border: 1px solid #e4e9f2;
  border-radius: 20px;
  box-shadow: 0 22px 50px rgba(23, 34, 59, 0.14);
}

@media (max-width: 768px) {
  .platform-articles { padding: 18px 16px 32px; }
}
</style>
