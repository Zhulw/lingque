<template>
  <div class="keywords-page">
    <section class="hero-card">
      <div>
        <div class="eyebrow">QUESTION INTELLIGENCE</div>
        <h1>关键词与问题库</h1>
        <p>沉淀核心词、长尾词、用户问题和主题簇，为 AI 可见度诊断、内容生成和回测提供问题资产。</p>
      </div>
      <div class="hero-actions">
        <button class="secondary-btn" type="button">CSV 导入</button>
        <button class="secondary-btn" type="button">智能扩词</button>
        <button class="primary-btn" type="button" @click="openCreateDialog">新增问题 / 关键词</button>
      </div>
    </section>

    <section class="stats-grid">
      <div class="stat-card">
        <span>全部资产</span>
        <strong>{{ summary.total }}</strong>
      </div>
      <div class="stat-card">
        <span>核心词</span>
        <strong>{{ summary.coreCount }}</strong>
      </div>
      <div class="stat-card">
        <span>长尾词</span>
        <strong>{{ summary.longTailCount }}</strong>
      </div>
      <div class="stat-card">
        <span>用户问题</span>
        <strong>{{ summary.questionCount }}</strong>
      </div>
      <div class="stat-card">
        <span>主题簇</span>
        <strong>{{ summary.clusterCount }}</strong>
      </div>
    </section>

    <section class="cluster-card">
      <div class="card-head">
        <div>
          <h2>问题主题簇</h2>
          <p>将用户问题聚合到同一主题下，后续可直接驱动文章选题和诊断问题集。</p>
        </div>
      </div>

      <div v-if="summary.topClusters.length === 0" class="cluster-empty">
        暂无主题簇。新增问题时填写“主题簇”，即可在这里聚合展示。
      </div>

      <div v-else class="cluster-list">
        <button
          v-for="cluster in summary.topClusters"
          :key="cluster"
          type="button"
          :class="{ active: filters.keyword === cluster }"
          @click="filterByCluster(cluster)"
        >
          {{ cluster }}
        </button>
      </div>
    </section>

    <section class="library-card">
      <div class="card-head">
        <div>
          <h2>关键词与问题资产</h2>
          <p>建议优先补充“用户真实问题”和“GEO 内容创作场景”相关条目。</p>
        </div>
        <button class="ghost-btn" type="button" @click="loadAll">刷新</button>
      </div>

      <div class="filters">
        <input v-model="filters.keyword" placeholder="搜索关键词、问题或主题簇" @keyup.enter="loadItems" />

        <select v-model="filters.itemType" @change="loadItems">
          <option value="">全部类型</option>
          <option value="keyword">关键词</option>
          <option value="question">用户问题</option>
        </select>

        <select v-model="filters.keywordType" @change="loadItems">
          <option value="">全部词类</option>
          <option value="core">核心词</option>
          <option value="long_tail">长尾词</option>
          <option value="brand">品牌词</option>
          <option value="product">产品词</option>
          <option value="industry">行业词</option>
          <option value="question">问题词</option>
        </select>

        <select v-model="filters.status" @change="loadItems">
          <option value="">全部状态</option>
          <option value="active">启用</option>
          <option value="inactive">停用</option>
        </select>

        <button class="secondary-btn" type="button" @click="loadItems">查询</button>
      </div>

      <div v-if="loading" class="empty">加载中...</div>

      <div v-else-if="items.length === 0" class="empty">
        暂无关键词或问题。点击“新增问题 / 关键词”，先录入一批核心问题。
      </div>

      <div v-else class="item-grid">
        <article v-for="item in items" :key="item.id" class="question-item">
          <div class="item-top">
            <span class="pill">{{ itemTypeLabel(item.itemType) }}</span>
            <span class="pill soft">{{ keywordTypeLabel(item.keywordType) }}</span>
            <span class="priority">P{{ item.priority }}</span>
          </div>

          <h3>{{ item.text }}</h3>

          <div class="item-info">
            <span>意图：{{ item.intent || '-' }}</span>
            <span>主题簇：{{ item.clusterName || '-' }}</span>
            <span>场景：{{ item.scenario || '-' }}</span>
          </div>

          <div class="metrics">
            <span>搜索量 {{ item.searchVolume || 0 }}</span>
            <span>竞争度 {{ formatNumber(item.competition) }}</span>
            <span>趋势 {{ formatTrend(item.trend) }}</span>
          </div>

          <div class="item-actions">
            <button class="link-btn" type="button" @click="openEditDialog(item)">编辑</button>
            <button class="link-btn danger" type="button" @click="handleDelete(item)">删除</button>
          </div>
        </article>
      </div>
    </section>

    <div v-if="showDialog" class="dialog-mask" @click.self="closeDialog">
      <section class="dialog">
        <div class="dialog-head">
          <div>
            <div class="eyebrow">{{ editingItem ? 'EDIT QUESTION' : 'NEW QUESTION' }}</div>
            <h2>{{ editingItem ? '编辑问题 / 关键词' : '新增问题 / 关键词' }}</h2>
          </div>
          <button class="ghost-btn" type="button" @click="closeDialog">关闭</button>
        </div>

        <div class="form-grid">
          <label>
            <span>资产类型</span>
            <select v-model="form.itemType">
              <option value="keyword">关键词</option>
              <option value="question">用户问题</option>
            </select>
          </label>

          <label>
            <span>词类</span>
            <select v-model="form.keywordType">
              <option value="core">核心词</option>
              <option value="long_tail">长尾词</option>
              <option value="brand">品牌词</option>
              <option value="product">产品词</option>
              <option value="industry">行业词</option>
              <option value="question">问题词</option>
            </select>
          </label>
        </div>

        <label class="full-field">
          <span>关键词 / 用户问题</span>
          <textarea
            v-model="form.text"
            rows="3"
            placeholder="例如：企业如何提升 AI 搜索结果中的品牌可见度？"
          />
        </label>

        <div class="form-grid">
          <label>
            <span>用户意图</span>
            <input v-model="form.intent" placeholder="例如：解决方案咨询 / 竞品对比 / 价格评估" />
          </label>

          <label>
            <span>主题簇</span>
            <input v-model="form.clusterName" placeholder="例如：AI可见度提升" />
          </label>

          <label>
            <span>应用场景</span>
            <input v-model="form.scenario" placeholder="例如：GEO内容创作 / 可见度诊断" />
          </label>

          <label>
            <span>优先级</span>
            <select v-model.number="form.priority">
              <option :value="1">P1 最高</option>
              <option :value="2">P2 较高</option>
              <option :value="3">P3 常规</option>
              <option :value="4">P4 观察</option>
              <option :value="5">P5 暂缓</option>
            </select>
          </label>

          <label>
            <span>搜索量</span>
            <input v-model.number="form.searchVolume" type="number" min="0" />
          </label>

          <label>
            <span>竞争度</span>
            <input v-model.number="form.competition" type="number" step="0.01" min="0" max="1" />
          </label>

          <label>
            <span>趋势</span>
            <input v-model.number="form.trend" type="number" step="0.1" />
          </label>

          <label>
            <span>状态</span>
            <select v-model="form.status">
              <option value="active">启用</option>
              <option value="inactive">停用</option>
            </select>
          </label>
        </div>

        <div class="dialog-actions">
          <button class="secondary-btn" type="button" @click="closeDialog">取消</button>
          <button class="primary-btn" type="button" :disabled="saving" @click="handleSave">
            {{ saving ? '保存中...' : '保存' }}
          </button>
          <span v-if="errorText" class="error-text">{{ errorText }}</span>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  createKeywordQuestionItem,
  deleteKeywordQuestionItem,
  getKeywordQuestionItems,
  getKeywordQuestionSummary,
  updateKeywordQuestionItem,
  type KeywordQuestionItem,
  type KeywordQuestionItemRequest,
  type KeywordQuestionSummary
} from '@/api/knowledge'

const emptySummary: KeywordQuestionSummary = {
  total: '0',
  coreCount: '0',
  longTailCount: '0',
  questionCount: '0',
  clusterCount: '0',
  typeCounts: {},
  topClusters: []
}

const summary = ref<KeywordQuestionSummary>({ ...emptySummary })
const items = ref<KeywordQuestionItem[]>([])
const loading = ref(false)
const saving = ref(false)
const showDialog = ref(false)
const editingItem = ref<KeywordQuestionItem | null>(null)
const errorText = ref('')

const filters = reactive({
  keyword: '',
  itemType: '',
  keywordType: '',
  status: ''
})

const form = reactive<KeywordQuestionItemRequest>({
  itemType: 'question',
  keywordType: 'question',
  text: '',
  intent: '',
  clusterName: '',
  scenario: 'GEO内容创作',
  priority: 3,
  searchVolume: 0,
  competition: 0,
  trend: 0,
  status: 'active',
  sourceType: 'manual'
})

onMounted(() => {
  loadAll()
})

async function loadAll() {
  await Promise.all([loadSummary(), loadItems()])
}

async function loadSummary() {
  try {
    summary.value = await getKeywordQuestionSummary()
  } catch {
    summary.value = { ...emptySummary }
  }
}

async function loadItems() {
  loading.value = true
  try {
    items.value = await getKeywordQuestionItems({
      keyword: filters.keyword || undefined,
      itemType: filters.itemType || undefined,
      keywordType: filters.keywordType || undefined,
      status: filters.status || undefined
    })
  } catch {
    items.value = []
  } finally {
    loading.value = false
  }
}

function filterByCluster(cluster: string) {
  filters.keyword = filters.keyword === cluster ? '' : cluster
  loadItems()
}

function openCreateDialog() {
  editingItem.value = null
  errorText.value = ''
  Object.assign(form, {
    itemType: 'question',
    keywordType: 'question',
    text: '',
    intent: '',
    clusterName: '',
    scenario: 'GEO内容创作',
    priority: 3,
    searchVolume: 0,
    competition: 0,
    trend: 0,
    status: 'active',
    sourceType: 'manual'
  })
  showDialog.value = true
}

function openEditDialog(item: KeywordQuestionItem) {
  editingItem.value = item
  errorText.value = ''
  Object.assign(form, {
    itemType: item.itemType || 'keyword',
    keywordType: item.keywordType || 'core',
    text: item.text || '',
    normalizedText: item.normalizedText || '',
    intent: item.intent || '',
    clusterName: item.clusterName || '',
    scenario: item.scenario || '',
    priority: item.priority || 3,
    searchVolume: Number(item.searchVolume || 0),
    competition: Number(item.competition || 0),
    trend: Number(item.trend || 0),
    status: item.status || 'active',
    sourceType: item.sourceType || 'manual'
  })
  showDialog.value = true
}

function closeDialog() {
  showDialog.value = false
  errorText.value = ''
}

async function handleSave() {
  if (!form.text.trim()) {
    errorText.value = '关键词或问题不能为空'
    return
  }

  saving.value = true
  errorText.value = ''

  try {
    if (editingItem.value) {
      await updateKeywordQuestionItem(editingItem.value.id, { ...form })
    } else {
      await createKeywordQuestionItem({ ...form })
    }
    showDialog.value = false
    await loadAll()
  } catch (error: any) {
    errorText.value = error?.message || '保存失败'
  } finally {
    saving.value = false
  }
}

async function handleDelete(item: KeywordQuestionItem) {
  if (!confirm(`确定删除「${item.text}」吗？`)) return
  await deleteKeywordQuestionItem(item.id)
  await loadAll()
}

function itemTypeLabel(value: string) {
  const map: Record<string, string> = {
    keyword: '关键词',
    question: '用户问题'
  }
  return map[value] || value
}

function keywordTypeLabel(value?: string) {
  const map: Record<string, string> = {
    core: '核心词',
    long_tail: '长尾词',
    brand: '品牌词',
    product: '产品词',
    industry: '行业词',
    question: '问题词'
  }
  return map[value || ''] || value || '-'
}

function formatNumber(value?: number) {
  if (value === undefined || value === null) return '-'
  return Number(value).toFixed(2)
}

function formatTrend(value?: number) {
  if (value === undefined || value === null) return '-'
  const num = Number(value)
  if (Number.isNaN(num)) return '-'
  return `${num >= 0 ? '↑' : '↓'} ${Math.abs(num).toFixed(1)}%`
}
</script>

<style scoped>
.keywords-page {
  min-height: 100%;
  padding: 24px 32px 40px;
  background: #f6f7fb;
  color: #0f172a;
  box-sizing: border-box;
}

.hero-card,
.library-card,
.cluster-card,
.stat-card {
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
  font-weight: 800;
}

h1,
h2,
h3,
p {
  margin: 0;
}

h1 {
  font-size: 32px;
  line-height: 1.2;
}

.hero-card p,
.card-head p {
  margin-top: 10px;
  color: #64748b;
  line-height: 1.7;
}

.hero-actions,
.dialog-actions,
.item-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.primary-btn,
.secondary-btn,
.ghost-btn,
.link-btn {
  border: none;
  border-radius: 12px;
  cursor: pointer;
  font-weight: 800;
}

.primary-btn {
  padding: 12px 18px;
  background: #111827;
  color: #ffffff;
}

.secondary-btn {
  padding: 12px 18px;
  background: #eef2ff;
  color: #1f2937;
}

.ghost-btn {
  padding: 10px 14px;
  background: #f3f4f6;
  color: #374151;
}

.link-btn {
  background: transparent;
  color: #2563eb;
}

.link-btn.danger {
  color: #dc2626;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(150px, 1fr));
  gap: 16px;
  margin: 18px 0;
}

.stat-card {
  padding: 20px;
}

.stat-card span {
  color: #64748b;
  font-size: 13px;
  font-weight: 700;
}

.stat-card strong {
  display: block;
  margin-top: 8px;
  font-size: 28px;
}

.cluster-card,
.library-card {
  padding: 24px;
  margin-top: 18px;
}

.card-head {
  display: flex;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 18px;
}

.cluster-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.cluster-list button {
  border: 1px solid #d1d5db;
  border-radius: 999px;
  background: #f9fafb;
  padding: 9px 13px;
  cursor: pointer;
  font-weight: 700;
  color: #334155;
}

.cluster-list button.active {
  background: #ecfdf5;
  color: #047857;
  border-color: #0f766e;
}

.cluster-empty,
.empty {
  padding: 28px;
  text-align: center;
  color: #64748b;
}

.filters {
  display: grid;
  grid-template-columns: minmax(280px, 1.4fr) 150px 170px 150px auto;
  gap: 12px;
  margin-bottom: 18px;
}

input,
select,
textarea {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #d1d5db;
  border-radius: 12px;
  padding: 12px 14px;
  font: inherit;
  background: #ffffff;
  color: #111827;
}

textarea {
  resize: vertical;
  line-height: 1.75;
}

.item-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(280px, 1fr));
  gap: 16px;
}

.question-item {
  padding: 18px;
  border: 1px solid #e5e7eb;
  border-radius: 18px;
  background: #f9fafb;
}

.item-top,
.item-info,
.metrics {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.pill,
.priority {
  padding: 6px 10px;
  border-radius: 999px;
  background: #dcfce7;
  color: #166534;
  font-size: 12px;
  font-weight: 800;
}

.pill.soft {
  background: #eef2ff;
  color: #3730a3;
}

.priority {
  background: #fff7ed;
  color: #c2410c;
}

.question-item h3 {
  margin-top: 14px;
  font-size: 18px;
  line-height: 1.5;
}

.item-info,
.metrics {
  margin-top: 14px;
  color: #64748b;
  font-size: 13px;
}

.item-actions {
  margin-top: 14px;
}

.dialog-mask {
  position: fixed;
  inset: 0;
  z-index: 100;
  display: flex;
  justify-content: flex-end;
  background: rgba(15, 23, 42, 0.36);
  backdrop-filter: blur(4px);
}

.dialog {
  width: min(760px, 88vw);
  height: 100vh;
  overflow: auto;
  background: #ffffff;
  padding: 26px;
  box-sizing: border-box;
  box-shadow: -24px 0 60px rgba(15, 23, 42, 0.22);
}

.dialog-head {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  padding-bottom: 18px;
  border-bottom: 1px solid #e5e7eb;
  margin-bottom: 18px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(220px, 1fr));
  gap: 16px;
}

.full-field {
  display: block;
  margin-top: 16px;
}

label span {
  display: block;
  margin-bottom: 8px;
  font-size: 14px;
  font-weight: 800;
  color: #334155;
}

.dialog-actions {
  margin-top: 20px;
  padding-top: 18px;
  border-top: 1px solid #e5e7eb;
}

.error-text {
  color: #dc2626;
  font-weight: 800;
}

@media (max-width: 1100px) {
  .hero-card,
  .card-head {
    flex-direction: column;
  }

  .stats-grid,
  .filters,
  .item-grid,
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
