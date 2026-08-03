<template>
  <div class="schema-page">
    <!-- ===== 页头 ===== -->
    <header class="page-header">
      <div>
        <span class="eyebrow">SCHEMA MARKUP</span>
        <h1>Schema 标记生成器</h1>
        <p class="subtitle">自动生成 JSON-LD 结构化数据，提升内容在 AI 搜索引擎中的可理解性和引用概率</p>
      </div>
    </header>

    <!-- ===== 统计卡片 ===== -->
    <section class="stats-row">
      <div class="stat-card">
        <div class="stat-icon" style="background:#eff6ff;color:#2563eb">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/></svg>
        </div>
        <div><span class="stat-label">已生成模板</span><span class="stat-value">{{ stats.templateCount }}</span></div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background:#d1fae5;color:#059669">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
        </div>
        <div><span class="stat-label">有效模板</span><span class="stat-value green">{{ stats.validTemplateCount }}</span></div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background:#e0e7ff;color:#4338ca">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg>
        </div>
        <div><span class="stat-label">已绑定文章</span><span class="stat-value indigo">{{ stats.articleWithSchemaCount }}</span></div>
      </div>
      <div class="stat-card">
        <div class="stat-icon" style="background:#fce7f3;color:#db2777">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
        </div>
        <div><span class="stat-label">模板有效率</span><span class="stat-value pink">{{ templateValidRate }}%</span></div>
      </div>
    </section>

    <!-- ===== Tab 导航 ===== -->
    <nav class="tab-nav">
      <button v-for="tab in tabs" :key="tab.key" :class="['tab-btn', { active: activeTab === tab.key }]" @click="activeTab = tab.key">
        <component :is="tab.icon" />
        <span>{{ tab.label }}</span>
      </button>
    </nav>

    <!-- ===== Tab: 生成 Schema ===== -->
    <section v-show="activeTab === 'generate'" class="tab-content">
      <div class="gen-layout">
        <!-- 左侧：表单 -->
        <div class="gen-form-panel">
          <h3 class="panel-title">生成 Schema</h3>

          <!-- 可视化类型选择 -->
          <label class="field-label">选择 Schema 类型</label>
          <div class="type-grid">
            <button
              v-for="meta in schemaTypes"
              :key="meta.type"
              :class="['type-card', { selected: genForm.schemaType === meta.type }]"
              @click="selectGenType(meta.type)"
            >
              <span class="type-card-icon" :style="{ background: typeColor(meta.category) }">{{ typeEmoji(meta.type) }}</span>
              <span class="type-card-name">{{ meta.label }}</span>
              <span class="type-card-desc">{{ meta.description }}</span>
              <span v-if="meta.googleSupport" class="type-card-badge">Google</span>
            </button>
          </div>

          <!-- 字段引导 -->
          <div v-if="currentGenMeta" class="field-guide">
            <div class="guide-section">
              <span class="guide-title">必填字段</span>
              <div class="guide-tags">
                <span v-for="f in currentGenMeta.requiredFields" :key="f" class="guide-tag required">{{ f }}</span>
              </div>
            </div>
            <div class="guide-section">
              <span class="guide-title">推荐字段</span>
              <div class="guide-tags">
                <span v-for="f in currentGenMeta.recommendedFields" :key="f" class="guide-tag recommended">{{ f }}</span>
              </div>
            </div>
          </div>

          <div class="form-field">
            <label class="field-label">模板名称</label>
            <input v-model="genForm.name" placeholder="如：首页文章 Schema" />
          </div>
          <div class="form-field">
            <label class="field-label">来源 URL</label>
            <input v-model="genForm.sourceUrl" placeholder="https://example.com/article" />
          </div>
          <div class="form-field">
            <label class="field-label">文章内容</label>
            <textarea v-model="genForm.content" rows="6" placeholder="粘贴文章或页面内容，AI 将根据内容自动生成 JSON-LD..."></textarea>
          </div>
          <button class="btn-primary" :disabled="generating || !genForm.content" @click="handleGenerate">
            <span v-if="generating" class="spinner-sm"></span>
            {{ generating ? 'AI 生成中...' : '生成 JSON-LD' }}
          </button>

          <!-- GEO 最佳实践提示 -->
          <div class="geo-tips">
            <div class="geo-tips-head">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><line x1="12" y1="16" x2="12" y2="12"/><line x1="12" y1="8" x2="12.01" y2="8"/></svg>
              <span>GEO 最佳实践</span>
            </div>
            <ul class="geo-tips-list">
              <li>为每篇文章补充 <b>headline</b>、<b>datePublished</b>、<b>author</b>，AI 更容易提取引用</li>
              <li>FAQPage 需要真实验证的问题，避免填充式内容</li>
              <li>为图片添加 <b>image</b> 字段，可提高在 AI 回答中作为配图被引用的概率</li>
              <li>保持 JSON-LD 与页面可见内容一致，避免 AI 视为不相关</li>
            </ul>
          </div>
        </div>

        <!-- 右侧：结果 + 预览 -->
        <div class="gen-result-panel">
          <div v-if="!result" class="empty-result">
            <svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="#cbd5e1" stroke-width="1.5"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/></svg>
            <p>生成的 JSON-LD 将显示在这里</p>
          </div>
          <template v-else>
            <!-- Google 富文本预览 -->
            <div class="preview-section">
              <span class="preview-label">Google 搜索结果预览</span>
              <div class="google-preview">
                <div class="gp-url">{{ genForm.sourceUrl || 'https://example.com' }}</div>
                <div class="gp-title">{{ genForm.name || '文章标题' }}</div>
                <div class="gp-desc">{{ genForm.content.slice(0, 80) || '文章摘要内容...' }}</div>
                <div v-if="genForm.schemaType === 'FAQPage'" class="gp-faq">
                  <div v-for="i in 2" :key="i" class="gp-faq-item">
                    <span class="gp-faq-q">常见问题 {{ i }}</span>
                    <span class="gp-faq-a">点击展开查看答案...</span>
                  </div>
                </div>
                <div v-else-if="genForm.schemaType === 'HowTo'" class="gp-howto">
                  <span class="gp-howto-steps">步骤 1 → 步骤 2 → 步骤 3</span>
                </div>
                <div v-else-if="genForm.schemaType === 'Product'" class="gp-product">
                  <span class="gp-price">¥99</span>
                  <span class="gp-rating">★★★★☆ 4.0</span>
                </div>
              </div>
            </div>

            <!-- 代码 -->
            <div class="code-section">
              <div class="code-head">
                <span class="code-title">JSON-LD 代码</span>
                <span :class="['valid-badge', result.valid ? 'valid' : 'warn']">
                  {{ result.valid ? '校验通过' : '格式警告' }}
                </span>
                <button class="copy-btn" @click="copyText(result.jsonLd, '代码已复制')">
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/></svg>
                  复制
                </button>
              </div>
              <pre class="code-block"><code>{{ result.jsonLd }}</code></pre>
              <p class="result-msg" :class="result.valid ? 'ok' : 'warn'">{{ result.validationMessage }}</p>
            </div>
          </template>
        </div>
      </div>
    </section>

    <!-- ===== Tab: 校验 Schema ===== -->
    <section v-show="activeTab === 'validate'" class="tab-content">
      <div class="validate-layout">
        <div class="validate-panel">
          <h3 class="panel-title">校验 JSON-LD</h3>
          <p class="panel-desc">粘贴已有的 JSON-LD 代码，系统将检查语法和字段完整性</p>
          <textarea v-model="validateInput" rows="12" class="validate-input" placeholder='{"@context":"https://schema.org","@type":"Article","headline":"..."}'></textarea>
          <button class="btn-primary" :disabled="!validateInput" @click="handleValidate">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
            开始校验
          </button>
        </div>
        <div class="validate-result" v-if="validateResult">
          <div :class="['validate-status', validateResult.valid ? 'pass' : 'fail']">
            <svg v-if="validateResult.valid" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><polyline points="20 6 9 17 4 12"/></svg>
            <svg v-else width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><circle cx="12" cy="12" r="10"/><line x1="15" y1="9" x2="9" y2="15"/><line x1="9" y1="9" x2="15" y2="15"/></svg>
            <span>{{ validateResult.valid ? '校验通过' : '校验未通过' }}</span>
          </div>
          <p class="validate-message">{{ validateResult.message }}</p>

          <div v-if="validateResult.detectedType !== 'unknown'" class="validate-meta">
            检测到类型: <strong>{{ validateResult.detectedType }}</strong>
          </div>

          <div v-if="validateResult.syntaxErrors.length > 0" class="error-group">
            <h4>语法错误</h4>
            <ul><li v-for="e in validateResult.syntaxErrors" :key="e" class="err-item">{{ e }}</li></ul>
          </div>
          <div v-if="validateResult.missingRequiredFields.length > 0" class="error-group">
            <h4 class="text-red">缺少必填字段</h4>
            <div class="tag-list">
              <span v-for="f in validateResult.missingRequiredFields" :key="f" class="err-tag">{{ f }}</span>
            </div>
          </div>
          <div v-if="validateResult.missingRecommendedFields.length > 0" class="error-group">
            <h4 class="text-amber">建议补充字段</h4>
            <div class="tag-list">
              <span v-for="f in validateResult.missingRecommendedFields" :key="f" class="warn-tag">{{ f }}</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- ===== Tab: 模板管理 ===== -->
    <section v-show="activeTab === 'templates'" class="tab-content">
      <div class="templates-toolbar">
        <input v-model="templateSearch" placeholder="搜索模板名称或类型..." class="search-input" />
        <select v-model="templateTypeFilter" class="filter-select">
          <option value="">全部类型</option>
          <option v-for="opt in schemaTypeOptions" :key="opt.value" :value="opt.value">{{ opt.label }}</option>
        </select>
      </div>
      <div v-if="filteredTemplates.length === 0" class="empty-state">暂无模板，去「生成」Tab 创建第一个</div>
      <div v-else class="template-grid">
        <div v-for="t in filteredTemplates" :key="t.id" class="template-item">
          <div class="template-item-head">
            <span class="template-name">{{ t.name }}</span>
            <span class="tag tag-blue">{{ t.schemaType }}</span>
            <span :class="['tag', t.isValid ? 'tag-green' : 'tag-amber']">{{ t.isValid ? '有效' : '警告' }}</span>
          </div>
          <pre class="code-block sm"><code>{{ t.jsonLd }}</code></pre>
          <p v-if="!t.isValid && t.validationMessage" class="template-warn-msg">{{ t.validationMessage }}</p>
          <div class="template-item-foot">
            <span class="template-date">{{ formatDate(t.createdAt) }}</span>
            <div class="template-actions">
              <button class="link-btn" @click="copyText(t.jsonLd, '已复制')">复制</button>
              <button class="link-btn link-danger" @click="handleDeleteTemplate(t.id)">删除</button>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- ===== Tab: 文章绑定 ===== -->
    <section v-show="activeTab === 'articles'" class="tab-content">
      <div class="article-bind-layout">
        <div class="article-bind-panel">
          <h3 class="panel-title">为文章生成 Schema</h3>
          <p class="panel-desc">选择文章和 Schema 类型，AI 将自动读取文章内容并生成绑定</p>
          <div class="form-field">
            <label class="field-label">选择文章</label>
            <select v-model="selectedArticleId" class="article-select">
              <option value="">请选择文章</option>
              <option v-for="a in articles" :key="a.id" :value="a.id">
                {{ a.title }} {{ a.schemaJsonLd ? '✓' : '○' }}
              </option>
            </select>
          </div>
          <div class="form-field">
            <label class="field-label">Schema 类型</label>
            <div class="article-type-row">
              <button
                v-for="opt in articleSchemaTypeOptions"
                :key="opt.value"
                :class="['mini-type-btn', { active: articleSchemaType === opt.value }]"
                @click="articleSchemaType = opt.value"
              >{{ opt.label }}</button>
            </div>
          </div>
          <button class="btn-primary" :disabled="applying || !selectedArticleId" @click="handleApplyToArticle">
            <span v-if="applying" class="spinner-sm"></span>
            {{ applying ? '生成并绑定中...' : '生成并绑定' }}
          </button>
          <p v-if="applyMessage" :class="['apply-msg', applySuccess ? 'ok' : 'err']">{{ applyMessage }}</p>
        </div>

        <!-- 文章 Schema 覆盖率 -->
        <div class="article-coverage-panel">
          <h3 class="panel-title">Schema 覆盖情况</h3>
          <div class="coverage-stats">
            <div class="cov-stat">
              <span class="cov-num green">{{ articlesWithSchema }}</span>
              <span class="cov-label">已绑定</span>
            </div>
            <div class="cov-stat">
              <span class="cov-num red">{{ articlesWithoutSchema }}</span>
              <span class="cov-label">未绑定</span>
            </div>
            <div class="cov-stat">
              <span class="cov-num">{{ articles.length }}</span>
              <span class="cov-label">总文章</span>
            </div>
          </div>
          <div class="coverage-bar">
            <div class="coverage-fill" :style="{ width: coveragePercent + '%' }"></div>
          </div>
          <p class="coverage-text">覆盖率: {{ coveragePercent }}%</p>

          <div class="article-list">
            <div v-for="a in articles.slice(0, 20)" :key="a.id" :class="['article-row', a.schemaJsonLd ? 'has-schema' : 'no-schema']">
              <span class="article-dot"></span>
              <span class="article-title-text">{{ a.title }}</span>
              <span class="article-status-text">{{ a.schemaJsonLd ? '已绑定' : '未绑定' }}</span>
            </div>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref, computed, h } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  generateSchema, validateSchema, getSchemaTemplates, getSchemaStats,
  applySchemaToArticle, getSchemaTypes, deleteSchemaTemplate, schemaTypeOptions,
  type SchemaGenerateResponse, type SchemaTemplate, type SchemaStats,
  type SchemaTypeMeta, type SchemaValidateResponse
} from '@/api/schema'
import { getArticles, type Article } from '@/api/article'
import { notifySuccess, notifyError } from '@/utils/feedback'

// ---------- Tab ----------
const activeTab = ref<'generate' | 'validate' | 'templates' | 'articles'>('generate')
const tabs = [
  { key: 'generate' as const, label: '生成', icon: () => h('svg', { width: 16, height: 16, viewBox: '0 0 24 24', fill: 'none', stroke: 'currentColor', 'stroke-width': 2 }, [h('path', { d: 'M12 5v14M5 12h14' })]) },
  { key: 'validate' as const, label: '校验', icon: () => h('svg', { width: 16, height: 16, viewBox: '0 0 24 24', fill: 'none', stroke: 'currentColor', 'stroke-width': 2 }, [h('path', { d: 'M22 11.08V12a10 10 0 1 1-5.93-9.14' }), h('polyline', { points: '22 4 12 14.01 9 11.01' })]) },
  { key: 'templates' as const, label: '模板', icon: () => h('svg', { width: 16, height: 16, viewBox: '0 0 24 24', fill: 'none', stroke: 'currentColor', 'stroke-width': 2 }, [h('rect', { x: 3, y: 3, width: 7, height: 7 }), h('rect', { x: 14, y: 3, width: 7, height: 7 }), h('rect', { x: 3, y: 14, width: 7, height: 7 }), h('rect', { x: 14, y: 14, width: 7, height: 7 })]) },
  { key: 'articles' as const, label: '文章绑定', icon: () => h('svg', { width: 16, height: 16, viewBox: '0 0 24 24', fill: 'none', stroke: 'currentColor', 'stroke-width': 2 }, [h('path', { d: 'M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z' }), h('polyline', { points: '14 2 14 8 20 8' })]) },
]

// ---------- Generate ----------
const schemaTypes = ref<SchemaTypeMeta[]>([])
const genForm = ref({ schemaType: 'Article', name: '', sourceUrl: '', content: '' })
const generating = ref(false)
const result = ref<SchemaGenerateResponse | null>(null)

const currentGenMeta = computed(() => schemaTypes.value.find(m => m.type === genForm.value.schemaType))

function selectGenType(type: string) {
  genForm.value.schemaType = type
}

// ---------- Validate ----------
const validateInput = ref('')
const validateResult = ref<SchemaValidateResponse | null>(null)

// ---------- Templates ----------
const templates = ref<SchemaTemplate[]>([])
const templateSearch = ref('')
const templateTypeFilter = ref('')

const filteredTemplates = computed(() => {
  return templates.value.filter(t => {
    const matchSearch = !templateSearch.value ||
      t.name.toLowerCase().includes(templateSearch.value.toLowerCase()) ||
      t.schemaType.toLowerCase().includes(templateSearch.value.toLowerCase())
    const matchType = !templateTypeFilter.value || t.schemaType === templateTypeFilter.value
    return matchSearch && matchType
  })
})

// ---------- Articles ----------
const articles = ref<Article[]>([])
const selectedArticleId = ref<number | ''>('')
const articleSchemaType = ref('Article')
const applying = ref(false)
const applyMessage = ref('')
const applySuccess = ref(false)
const articleSchemaTypeOptions = schemaTypeOptions.filter(
  opt => ['Article', 'FAQPage', 'HowTo', 'Product', 'Organization'].includes(opt.value)
)

const articlesWithSchema = computed(() => articles.value.filter(a => a.schemaJsonLd).length)
const articlesWithoutSchema = computed(() => articles.value.filter(a => !a.schemaJsonLd).length)
const coveragePercent = computed(() => {
  if (articles.value.length === 0) return 0
  return Math.round((articlesWithSchema.value / articles.value.length) * 100)
})

// ---------- Stats ----------
const stats = ref<SchemaStats>({ templateCount: 0, validTemplateCount: 0, articleWithSchemaCount: 0 })

const templateValidRate = computed(() => {
  if (!stats.value.templateCount) return 0
  return Math.round((stats.value.validTemplateCount / stats.value.templateCount) * 100)
})

// ---------- Helpers ----------
function typeEmoji(type: string): string {
  const map: Record<string, string> = { Article: '📄', FAQPage: '❓', HowTo: '📋', Organization: '🏢', Product: '📦', BreadcrumbList: '🧭', WebSite: '🌐', LocalBusiness: '📍' }
  return map[type] || '📄'
}
function typeColor(category: string): string {
  const map: Record<string, string> = { '内容': '#dbeafe', '品牌': '#ede9fe', '电商': '#fef3c7', '导航': '#e0e7ff', '本地': '#dcfce7' }
  return map[category] || '#f3f4f6'
}
function formatDate(d: string): string {
  if (!d) return '—'
  return new Date(d).toLocaleDateString('zh-CN')
}
async function copyText(text: string, msg = '已复制') {
  try {
    await navigator.clipboard.writeText(text)
    notifySuccess(msg)
  } catch { notifyError(new Error('复制失败'), '复制失败') }
}

// ---------- Data loading ----------
async function loadAll() {
  try {
    const [types, tmpl, st, arts] = await Promise.all([
      getSchemaTypes().catch(() => []),
      getSchemaTemplates().catch(() => []),
      getSchemaStats().catch(() => stats.value),
      getArticles({ pageNo: 1, pageSize: 100 }).catch(() => ({ records: [] as Article[] }))
    ])
    schemaTypes.value = types
    templates.value = tmpl
    stats.value = st
    articles.value = arts.records
  } catch { /* */ }
}

// ---------- Actions ----------
async function handleGenerate() {
  if (!genForm.value.content) return
  generating.value = true
  try {
    result.value = await generateSchema(genForm.value)
    await loadAll()
  } catch { /* */ }
  generating.value = false
}

async function handleValidate() {
  if (!validateInput.value) return
  try { validateResult.value = await validateSchema(validateInput.value) } catch { /* */ }
}

async function handleDeleteTemplate(id: number) {
  if (!confirm('确定删除该模板？')) return
  try {
    await deleteSchemaTemplate(id)
    templates.value = templates.value.filter(t => t.id !== id)
    stats.value = await getSchemaStats()
    notifySuccess('模板已删除')
  } catch { notifyError(new Error('删除失败'), '删除失败') }
}

async function handleApplyToArticle() {
  if (!selectedArticleId.value) return
  applying.value = true
  applyMessage.value = ''
  try {
    const res = await applySchemaToArticle(selectedArticleId.value, articleSchemaType.value)
    applySuccess.value = res.valid
    applyMessage.value = res.valid ? '已成功生成 Schema 并绑定到文章' : (res.validationMessage || '生成失败')
    await loadAll()
  } catch (e: any) {
    applySuccess.value = false
    applyMessage.value = e?.message || '绑定失败'
  }
  applying.value = false
}

// ---------- Init ----------
const route = useRoute()
const router = useRouter()

onMounted(async () => {
  await loadAll()
  const qArticleId = route.query.articleId
  if (qArticleId) {
    const id = Number(qArticleId)
    if (articles.value.some(a => a.id === id)) {
      selectedArticleId.value = id
      activeTab.value = 'articles'
    }
  }
  if (route.query.action === 'create_schema') {
    activeTab.value = 'generate'
    if (route.query.title) genForm.value.name = route.query.title as string
    if (route.query.prompt) genForm.value.content = route.query.prompt as string
    router.replace({ path: route.path })
  }
})
</script>

<style scoped>
.schema-page { padding: 24px 28px; max-width: 1280px; margin: 0 auto; }

/* HEADER */
.page-header { margin-bottom: 24px; }
.eyebrow { font-size: 11px; font-weight: 700; color: #6b7280; letter-spacing: 1px; }
.page-header h1 { font-size: 22px; font-weight: 700; color: #111827; margin: 4px 0; }
.subtitle { color: #6b7280; font-size: 13px; }

/* STATS */
.stats-row { display: grid; grid-template-columns: repeat(4,1fr); gap: 16px; margin-bottom: 24px; }
.stat-card { background: #fff; border: 1px solid #e5e7eb; border-radius: 12px; padding: 16px 20px; display: flex; align-items: center; gap: 14px; }
.stat-icon { width: 44px; height: 44px; border-radius: 10px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.stat-label { font-size: 12px; color: #6b7280; }
.stat-value { display: block; font-size: 22px; font-weight: 700; color: #111827; }
.green { color: #059669; }
.indigo { color: #4f46e5; }
.pink { color: #db2777; }

/* TABS */
.tab-nav { display: flex; gap: 4px; border-bottom: 1px solid #e5e7eb; margin-bottom: 24px; }
.tab-btn { display: flex; align-items: center; gap: 8px; padding: 10px 20px; border: none; background: none; font-size: 13px; font-weight: 500; color: #6b7280; cursor: pointer; border-bottom: 2px solid transparent; transition: all .15s; }
.tab-btn:hover { color: #111827; }
.tab-btn.active { color: #2563eb; border-bottom-color: #2563eb; font-weight: 600; }

/* GENERATE TAB */
.gen-layout { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; }
@media (max-width: 1024px) { .gen-layout { grid-template-columns: 1fr; } }

.gen-form-panel, .gen-result-panel { background: #fff; border: 1px solid #e5e7eb; border-radius: 12px; padding: 20px; }
.panel-title { font-size: 16px; font-weight: 700; color: #111827; margin: 0 0 4px; }
.panel-desc { font-size: 13px; color: #6b7280; margin: 0 0 16px; }

/* type grid */
.type-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 8px; margin-bottom: 16px; }
.type-card { display: flex; flex-direction: column; align-items: flex-start; gap: 4px; padding: 10px 12px; border: 2px solid #e5e7eb; border-radius: 10px; background: #fff; cursor: pointer; transition: all .15s; text-align: left; position: relative; }
.type-card:hover { border-color: #93c5fd; }
.type-card.selected { border-color: #2563eb; background: #eff6ff; }
.type-card-icon { width: 28px; height: 28px; border-radius: 8px; display: flex; align-items: center; justify-content: center; font-size: 14px; }
.type-card-name { font-size: 13px; font-weight: 600; color: #111827; }
.type-card-desc { font-size: 11px; color: #6b7280; line-height: 1.3; }
.type-card-badge { position: absolute; top: 8px; right: 8px; font-size: 9px; padding: 1px 6px; border-radius: 4px; background: #fef3c7; color: #92400e; font-weight: 600; }

/* field guide */
.field-guide { background: #f9fafb; border: 1px solid #e5e7eb; border-radius: 8px; padding: 12px; margin-bottom: 16px; }
.guide-section { margin-bottom: 8px; }
.guide-section:last-child { margin-bottom: 0; }
.guide-title { font-size: 11px; font-weight: 600; color: #6b7280; display: block; margin-bottom: 6px; }
.guide-tags { display: flex; flex-wrap: wrap; gap: 4px; }
.guide-tag { font-size: 11px; padding: 2px 8px; border-radius: 4px; font-family: ui-monospace, monospace; }
.guide-tag.required { background: #fef2f2; color: #dc2626; }
.guide-tag.recommended { background: #fffbeb; color: #d97706; }

/* form */
.form-field { margin-bottom: 14px; }
.field-label { display: block; font-size: 12px; font-weight: 600; color: #4b5563; margin-bottom: 6px; }
.form-field input, .form-field textarea, .form-field select, .validate-input { width: 100%; padding: 10px 12px; border: 1px solid #e5e7eb; border-radius: 8px; font-size: 13px; box-sizing: border-box; font-family: inherit; outline: none; transition: border-color .15s; }
.form-field input:focus, .form-field textarea:focus, .validate-input:focus { border-color: #2563eb; }

.btn-primary { display: inline-flex; align-items: center; gap: 8px; background: #2563eb; color: #fff; border: none; padding: 10px 20px; border-radius: 8px; font-size: 14px; font-weight: 600; cursor: pointer; transition: background .15s; }
.btn-primary:hover:not(:disabled) { background: #1d4ed8; }
.btn-primary:disabled { opacity: .5; cursor: not-allowed; }

/* GEO tips */
.geo-tips { margin-top: 18px; background: #f0fdf4; border: 1px solid #bbf7d0; border-radius: 10px; padding: 12px 14px; }
.geo-tips-head { display: flex; align-items: center; gap: 6px; font-size: 12px; font-weight: 700; color: #15803d; margin-bottom: 8px; }
.geo-tips-list { margin: 0; padding-left: 16px; }
.geo-tips-list li { font-size: 12px; color: #4b5563; line-height: 1.7; }

.spinner-sm { width: 14px; height: 14px; border: 2px solid rgba(255,255,255,.3); border-top-color: #fff; border-radius: 50%; animation: spin .6s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }

/* result panel */
.empty-result { display: flex; flex-direction: column; align-items: center; justify-content: center; min-height: 300px; color: #9ca3af; }
.empty-result p { font-size: 13px; margin-top: 12px; }

.preview-section { margin-bottom: 16px; }
.preview-label { font-size: 11px; font-weight: 600; color: #6b7280; display: block; margin-bottom: 8px; }
.google-preview { border: 1px solid #e5e7eb; border-radius: 8px; padding: 12px 16px; background: #fff; }
.gp-url { font-size: 12px; color: #059669; margin-bottom: 2px; }
.gp-title { font-size: 16px; color: #1a0dab; margin-bottom: 4px; cursor: pointer; }
.gp-title:hover { text-decoration: underline; }
.gp-desc { font-size: 13px; color: #4b5563; line-height: 1.4; }
.gp-faq { margin-top: 8px; }
.gp-faq-item { padding: 6px 0; border-top: 1px solid #f3f4f6; }
.gp-faq-q { display: block; font-size: 13px; color: #1a0dab; font-weight: 500; }
.gp-faq-a { font-size: 12px; color: #6b7280; }
.gp-howto { margin-top: 6px; }
.gp-howto-steps { font-size: 12px; color: #6b7280; }
.gp-product { margin-top: 6px; display: flex; gap: 12px; align-items: center; }
.gp-price { font-size: 14px; font-weight: 700; color: #111827; }
.gp-rating { font-size: 12px; color: #6b7280; }

/* code */
.code-section { }
.code-head { display: flex; align-items: center; gap: 10px; margin-bottom: 8px; }
.code-title { font-size: 12px; font-weight: 600; color: #4b5563; }
.valid-badge { font-size: 11px; padding: 2px 8px; border-radius: 4px; font-weight: 600; }
.valid-badge.valid { background: #d1fae5; color: #059669; }
.valid-badge.warn { background: #fef3c7; color: #d97706; }
.copy-btn { margin-left: auto; display: flex; align-items: center; gap: 4px; background: none; border: 1px solid #e5e7eb; border-radius: 6px; padding: 4px 10px; font-size: 12px; color: #6b7280; cursor: pointer; transition: all .15s; }
.copy-btn:hover { border-color: #2563eb; color: #2563eb; }
.code-block { background: #1e293b; color: #e2e8f0; padding: 14px; border-radius: 8px; overflow-x: auto; font-size: 12px; line-height: 1.6; max-height: 300px; margin: 0; }
.code-block.sm { font-size: 11px; max-height: 160px; }
.result-msg { font-size: 12px; margin: 8px 0 0; }
.result-msg.ok { color: #059669; }
.result-msg.warn { color: #d97706; }

/* VALIDATE TAB */
.validate-layout { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; }
@media (max-width: 1024px) { .validate-layout { grid-template-columns: 1fr; } }
.validate-panel, .validate-result { background: #fff; border: 1px solid #e5e7eb; border-radius: 12px; padding: 20px; }
.validate-status { display: flex; align-items: center; gap: 10px; font-size: 18px; font-weight: 700; margin-bottom: 8px; }
.validate-status.pass { color: #059669; }
.validate-status.fail { color: #dc2626; }
.validate-message { font-size: 13px; color: #4b5563; margin: 0 0 16px; }
.validate-meta { font-size: 12px; color: #6b7280; margin-bottom: 16px; }
.validate-meta strong { color: #2563eb; }
.error-group { margin-bottom: 16px; }
.error-group h4 { font-size: 12px; font-weight: 600; margin: 0 0 8px; }
.text-red { color: #dc2626; }
.text-amber { color: #d97706; }
.error-group ul { margin: 0; padding-left: 20px; }
.err-item { font-size: 12px; color: #dc2626; }
.tag-list { display: flex; flex-wrap: wrap; gap: 6px; }
.err-tag { font-size: 11px; padding: 3px 10px; border-radius: 4px; background: #fef2f2; color: #dc2626; font-family: ui-monospace, monospace; }
.warn-tag { font-size: 11px; padding: 3px 10px; border-radius: 4px; background: #fffbeb; color: #d97706; font-family: ui-monospace, monospace; }

/* TEMPLATES TAB */
.templates-toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.search-input { flex: 1; max-width: 400px; padding: 9px 12px; border: 1px solid #e5e7eb; border-radius: 8px; font-size: 13px; outline: none; }
.search-input:focus { border-color: #2563eb; }
.filter-select { padding: 9px 28px 9px 12px; border: 1px solid #e5e7eb; border-radius: 8px; font-size: 13px; background: #fff; cursor: pointer; outline: none; appearance: none; }
.empty-state { text-align: center; padding: 60px 20px; color: #9ca3af; font-size: 14px; }
.template-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(380px, 1fr)); gap: 14px; }
.template-item { background: #fff; border: 1px solid #e5e7eb; border-radius: 10px; padding: 16px; }
.template-item-head { display: flex; align-items: center; gap: 8px; margin-bottom: 10px; }
.template-name { font-size: 14px; font-weight: 600; color: #111827; flex: 1; }
.template-item-foot { display: flex; justify-content: space-between; align-items: center; margin-top: 10px; }
.template-date { font-size: 11px; color: #9ca3af; }
.template-actions { display: flex; gap: 12px; }
.link-btn { background: none; border: none; padding: 0; font-size: 12px; font-weight: 500; color: #6b7280; cursor: pointer; }
.link-btn:hover { color: #111827; }
.link-btn.link-danger { color: #dc2626; }
.link-btn.link-danger:hover { color: #991b1b; text-decoration: underline; }

.tag { font-size: 11px; padding: 2px 8px; border-radius: 4px; font-weight: 600; }
.tag-blue { background: #eff6ff; color: #2563eb; }
.tag-green { background: #d1fae5; color: #059669; }
.tag-amber { background: #fef3c7; color: #d97706; }
.template-warn-msg { margin: 8px 0 0; font-size: 11px; color: #d97706; line-height: 1.5; }

/* ARTICLES TAB */
.article-bind-layout { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; }
@media (max-width: 1024px) { .article-bind-layout { grid-template-columns: 1fr; } }
.article-bind-panel, .article-coverage-panel { background: #fff; border: 1px solid #e5e7eb; border-radius: 12px; padding: 20px; }
.article-select { width: 100%; padding: 10px 12px; border: 1px solid #e5e7eb; border-radius: 8px; font-size: 13px; outline: none; }
.article-type-row { display: flex; flex-wrap: wrap; gap: 6px; }
.mini-type-btn { padding: 5px 12px; border: 1px solid #e5e7eb; border-radius: 6px; background: #fff; font-size: 12px; font-weight: 500; color: #6b7280; cursor: pointer; transition: all .15s; }
.mini-type-btn:hover { border-color: #93c5fd; }
.mini-type-btn.active { background: #2563eb; color: #fff; border-color: #2563eb; }
.apply-msg { margin-top: 10px; font-size: 13px; }
.apply-msg.ok { color: #059669; }
.apply-msg.err { color: #dc2626; }

.coverage-stats { display: flex; gap: 24px; margin-bottom: 12px; }
.cov-stat { display: flex; flex-direction: column; }
.cov-num { font-size: 24px; font-weight: 700; }
.cov-label { font-size: 11px; color: #6b7280; }
.coverage-bar { height: 8px; background: #f3f4f6; border-radius: 4px; overflow: hidden; }
.coverage-fill { height: 100%; background: #10b981; border-radius: 4px; transition: width .3s; }
.coverage-text { font-size: 12px; color: #6b7280; margin: 6px 0 16px; }
.article-list { max-height: 400px; overflow-y: auto; }
.article-row { display: flex; align-items: center; gap: 8px; padding: 8px 0; border-bottom: 1px solid #f3f4f6; }
.article-dot { width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0; }
.has-schema .article-dot { background: #10b981; }
.no-schema .article-dot { background: #ef4444; }
.article-title-text { flex: 1; font-size: 12px; color: #374151; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.article-status-text { font-size: 11px; font-weight: 500; }
.has-schema .article-status-text { color: #059669; }
.no-schema .article-status-text { color: #dc2626; }
</style>
