<template>
  <div class="content-page">
    <section class="hero">
      <div>
        <div class="eyebrow">CONTENT STUDIO</div>
        <h1>内容工坊</h1>
        <p>统一管理 AI 创作、上传文章、审核与版本，沉淀可被 AI 引用的 GEO 内容资产。</p>
      </div>

      <div class="hero-actions">
        <button class="secondary-btn" type="button">上传文章</button>
        <button class="primary-btn" type="button" @click="openCreatePanel">AI 创作文章</button>
      </div>
    </section>

    <section class="stats-grid">
      <div class="stat-card">
        <span>全部文章</span>
        <strong>{{ stats.total }}</strong>
      </div>
      <div class="stat-card">
        <span>AI 自动化</span>
        <strong>{{ stats.ai }}</strong>
      </div>
      <div class="stat-card">
        <span>待审核</span>
        <strong>{{ stats.pending }}</strong>
      </div>
      <div class="stat-card">
        <span>已发布</span>
        <strong>{{ stats.published }}</strong>
      </div>
    </section>

    <section v-if="showCreatePanel" class="create-panel">
      <div class="panel-header">
        <div>
          <div class="eyebrow">AI CONTENT GENERATION</div>
          <h2>AI 创作文章</h2>
          <p>围绕品牌知识、关键词、用户问题和可见度风险，生成可沉淀为内容资产的 GEO 文章。</p>
        </div>
        <button class="ghost-btn" type="button" @click="showCreatePanel = false">收起</button>
      </div>

      <div class="form-grid">
        <label>
          <span>模型供应商</span>
          <select v-model="form.provider">
            <option value="deepseek">DeepSeek</option>
            <option value="doubao">豆包</option>
            <option value="qwen">通义千问</option>
          </select>
        </label>

        <label>
          <span>内容类型</span>
          <select v-model="form.contentType">
            <option value="ARTICLE">GEO 优化文章</option>
            <option value="FAQ">FAQ 内容</option>
            <option value="CASE">案例文章</option>
            <option value="NEWS">新闻稿</option>
          </select>
        </label>

        <label>
          <span>内容长度</span>
          <select v-model="form.options.length">
            <option value="short">短文</option>
            <option value="standard">标准文章</option>
            <option value="long">深度文章</option>
          </select>
        </label>

        <label>
          <span>语气风格</span>
          <select v-model="form.options.tone">
            <option value="professional">专业可信</option>
            <option value="concise">简洁直接</option>
            <option value="educational">科普解释</option>
            <option value="business">商务转化</option>
          </select>
        </label>
      </div>

      <label class="full-field">
        <span>创作主题</span>
        <input v-model="form.manualTopic" placeholder="例如：企业如何提升 AI 搜索结果中的品牌可见度" />
      </label>

      <label class="full-field">
        <span>创作要求</span>
        <textarea
          v-model="form.prompt"
          rows="5"
          placeholder="请说明文章目标、发布场景、内容结构、需要包含的 FAQ/CTA 等。"
        />
      </label>

      <div class="form-grid">
        <label>
          <span>目标关键词，逗号分隔</span>
          <input v-model="keywordInput" placeholder="GEO优化, AI可见度, AI搜索优化" />
        </label>

        <label>
          <span>目标读者</span>
          <input v-model="form.targetAudience" placeholder="中小企业老板、市场负责人" />
        </label>
      </div>

      <div class="option-row">
        <label><input v-model="form.options.includeSummary" type="checkbox" /> 生成摘要</label>
        <label><input v-model="form.options.includeFaq" type="checkbox" /> 生成 FAQ</label>
        <label><input v-model="form.options.includeCta" type="checkbox" /> 生成 CTA</label>
        <label><input v-model="form.options.avoidCompetitorAttack" type="checkbox" /> 避免攻击竞品</label>
      </div>

      <div class="panel-actions">
        <button class="primary-btn" type="button" :disabled="generating" @click="handleGenerate">
          {{ generating ? '生成中...' : '开始生成' }}
        </button>
        <span v-if="generationStatusText" class="success-text">{{ generationStatusText }}</span>
        <span v-if="generateError" class="error-text">{{ generateError }}</span>
      </div>
    </section>

    <section v-if="generationResult" class="result-panel">
      <div class="result-header">
        <div>
          <div class="eyebrow">GENERATED RESULT</div>
          <h2>{{ generationResult.title }}</h2>
          <p>{{ generationResult.summary }}</p>
        </div>
        <div class="score-card">
          <span>质量评分</span>
          <strong>{{ generationResult.quality?.overallScore ?? '-' }}</strong>
        </div>
      </div>

      <div class="meta-row">
        <span>{{ generationResult.provider }}</span>
        <span>{{ generationResult.model }}</span>
        <span>Tokens {{ generationResult.tokensUsed }}</span>
        <span>{{ durationText }}</span>
      </div>

      <div class="tag-row">
        <span v-for="tag in generationResult.tags" :key="tag">{{ tag }}</span>
      </div>

      <article class="markdown-preview">
        <pre>{{ generationResult.content }}</pre>
      </article>

      <div v-if="generationResult.faq?.length" class="faq-block">
        <h3>FAQ</h3>
        <div v-for="item in generationResult.faq" :key="item.question" class="faq-item">
          <strong>{{ item.question }}</strong>
          <p>{{ item.answer }}</p>
        </div>
      </div>

      <div v-if="generationResult.cta" class="cta-block">
        <strong>CTA</strong>
        <p>{{ generationResult.cta }}</p>
      </div>

      <div class="quality-grid">
        <div>
          <span>品牌一致性</span>
          <strong>{{ generationResult.quality.brandConsistencyScore }}</strong>
        </div>
        <div>
          <span>关键词覆盖</span>
          <strong>{{ generationResult.quality.keywordCoverageScore }}</strong>
        </div>
        <div>
          <span>结构完整性</span>
          <strong>{{ generationResult.quality.structureScore }}</strong>
        </div>
        <div>
          <span>GEO 适配</span>
          <strong>{{ generationResult.quality.geoRelevanceScore }}</strong>
        </div>
        <div>
          <span>风险控制</span>
          <strong>{{ generationResult.quality.riskScore }}</strong>
        </div>
      </div>

      <div class="panel-actions">
        <button class="secondary-btn" type="button" @click="handleGenerate" :disabled="generating">
          重新生成
        </button>
        <button class="primary-btn" type="button" @click="handleSaveDraft" :disabled="saving || !!savedArticleId">
          {{ savedArticleId ? '已保存草稿' : saving ? '保存中...' : '保存为草稿' }}
        </button>
        <span v-if="savedArticleId" class="success-text">文章 ID：{{ savedArticleId }}</span>
        <span v-if="saveError" class="error-text">{{ saveError }}</span>
      </div>
    </section>

    <section class="table-card">
      <div class="table-header">
        <div>
          <h2>文章资产</h2>
          <p>AI 生成、上传和人工创建的内容统一进入这里管理。</p>
        </div>
        <button class="ghost-btn" type="button" @click="loadArticles">刷新</button>
      </div>

      <div class="filters">
        <input v-model="filters.keyword" placeholder="按标题筛选" />
        <select v-model="filters.sourceType">
          <option value="">全部来源</option>
          <option value="AI_GENERATION">AI 自动化文章</option>
          <option value="UPLOAD">上传的文章</option>
          <option value="MANUAL">手动创建</option>
        </select>
        <select v-model="filters.reviewStatus">
          <option value="">全部审核状态</option>
          <option value="not_submitted">未提交</option>
          <option value="pending">待审核</option>
          <option value="approved">已审核</option>
          <option value="rejected">已驳回</option>
        </select>
        <button class="secondary-btn" type="button" @click="loadArticles">查询</button>
      </div>

      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>文章标题</th>
              <th>来源</th>
              <th>审核评分</th>
              <th>审核状态</th>
              <th>发布状态</th>
              <th>回测状态</th>
              <th>创建时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="articles.length === 0">
              <td colspan="8" class="empty-cell">
                暂无文章列表数据。AI 创文保存成功后，后续会统一接入文章列表接口展示。
              </td>
            </tr>
            <tr v-for="item in articles" :key="item.id">
              <td>
                <div class="article-title">{{ item.title }}</div>
                <div class="article-tags">
                  <span v-for="tag in item.tags || []" :key="tag">{{ tag }}</span>
                </div>
              </td>
              <td>{{ sourceLabel(item.sourceType) }}</td>
              <td>{{ item.qualityScore ?? '-' }}</td>
              <td>{{ reviewLabel(item.reviewStatus) }}</td>
              <td>{{ publishLabel(item.publishStatus) }}</td>
              <td>{{ recheckLabel(item.visibilityRecheckStatus) }}</td>
              <td>{{ item.createdAt || '-' }}</td>
              <td>
                <button class="link-btn" type="button" @click="openArticleDrawer(item.id, 'view')">查看</button>
                <button class="link-btn" type="button" @click="openArticleDrawer(item.id, 'edit')">编辑</button>
                <button class="link-btn" type="button">发布</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>

    <div v-if="articleDrawerVisible" class="drawer-mask" @click.self="closeArticleDrawer">
      <aside class="article-drawer">
        <div class="drawer-header">
          <div>
            <div class="eyebrow">{{ drawerMode === 'edit' ? 'EDIT ARTICLE' : 'ARTICLE PREVIEW' }}</div>
            <h2>{{ drawerMode === 'edit' ? '编辑文章' : '查看文章' }}</h2>
          </div>
          <button class="ghost-btn" type="button" @click="closeArticleDrawer">关闭</button>
        </div>

        <div v-if="articleLoading" class="drawer-loading">文章加载中...</div>

        <template v-else>
          <div v-if="drawerMode === 'view' && currentArticle" class="article-view">
            <h1>{{ currentArticle.title }}</h1>
            <p v-if="currentArticle.summary" class="article-summary">{{ currentArticle.summary }}</p>

            <div class="meta-row">
              <span>{{ sourceLabel(currentArticle.sourceType) }}</span>
              <span>{{ reviewLabel(currentArticle.reviewStatus) }}</span>
              <span>{{ publishLabel(currentArticle.publishStatus) }}</span>
              <span>评分 {{ currentArticle.qualityScore ?? '-' }}</span>
            </div>

            <div class="tag-row">
              <span v-for="tag in currentArticle.tags" :key="tag">{{ tag }}</span>
            </div>

            <article class="article-content-preview">
              <pre>{{ currentArticle.content }}</pre>
            </article>

            <div class="drawer-actions">
              <button class="secondary-btn" type="button" @click="switchToEdit">编辑文章</button>
            </div>
          </div>

          <div v-if="drawerMode === 'edit'" class="article-edit">
            <label class="full-field">
              <span>文章标题</span>
              <input v-model="editor.title" placeholder="请输入文章标题" />
            </label>

            <label class="full-field">
              <span>文章摘要</span>
              <textarea v-model="editor.summary" rows="3" placeholder="请输入文章摘要" />
            </label>

            <label class="full-field">
              <span>正文内容</span>
              <textarea v-model="editor.content" rows="16" placeholder="请输入正文内容，支持 Markdown 文本" />
            </label>

            <div class="form-grid">
              <label>
                <span>标签，逗号分隔</span>
                <input v-model="editor.tagsInput" placeholder="GEO, AI搜索, 品牌可见度" />
              </label>

              <label>
                <span>关键词，逗号分隔</span>
                <input v-model="editor.keywordsInput" placeholder="GEO优化, AI可见度" />
              </label>
            </div>

            <label class="full-field">
              <span>文章状态</span>
              <select v-model="editor.status">
                <option value="DRAFT">草稿</option>
                <option value="READY">准备发布</option>
                <option value="ARCHIVED">归档</option>
              </select>
            </label>

            <div class="drawer-actions">
              <button class="secondary-btn" type="button" @click="drawerMode = 'view'" :disabled="!currentArticle">
                返回预览
              </button>
              <button class="primary-btn" type="button" @click="handleUpdateArticle" :disabled="articleSaving">
                {{ articleSaving ? '保存中...' : '保存修改' }}
              </button>
              <span v-if="articleSaveMessage" class="success-text">{{ articleSaveMessage }}</span>
              <span v-if="articleSaveError" class="error-text">{{ articleSaveError }}</span>
            </div>
          </div>
        </template>
      </aside>
    </div>

</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import {
  getArticleList,
  getContentArticle,
  getContentGenerationTask,
  saveGeneratedArticle,
  startContentGeneration,
  updateContentArticle,
  type ArticleListItem,
  type ContentArticleDetail,
  type ContentGenerationRequest,
  type ContentGenerationResponse
} from '@/api/content'

const DRAFT_KEY = 'lingque_content_generation_draft'
const TASK_KEY = 'lingque_content_generation_task'

const showCreatePanel = ref(false)
const generating = ref(false)
const saving = ref(false)
const generateError = ref('')
const saveError = ref('')
const generationStatusText = ref('')
const generationResult = ref<ContentGenerationResponse | null>(null)
const savedArticleId = ref('')
const activeRecordId = ref('')

let pollingTimer: number | undefined

const keywordInput = ref('GEO优化, AI可见度, AI搜索优化')

const form = reactive<ContentGenerationRequest>({
  provider: 'deepseek',
  scene: 'GEO_ARTICLE',
  contentType: 'ARTICLE',
  sourceType: 'manual',
  manualTopic: '企业如何提升 AI 搜索结果中的品牌可见度',
  prompt: '请围绕企业如何提升 AI 搜索结果中的品牌可见度，写一篇适合发布在官网知识库的 GEO 优化文章。内容要专业、可信、结构清晰，并包含 FAQ 和行动引导。',
  targetKeywords: [],
  targetAudience: '中小企业老板、市场负责人',
  options: {
    length: 'standard',
    tone: 'professional',
    structure: 'guide',
    includeSummary: true,
    includeFaq: true,
    includeCta: true,
    avoidCompetitorAttack: true
  }
})

const filters = reactive({
  keyword: '',
  sourceType: '',
  reviewStatus: ''
})

const articles = ref<ArticleListItem[]>([])

const articleDrawerVisible = ref(false)
const articleLoading = ref(false)
const articleSaving = ref(false)
const articleSaveMessage = ref('')
const articleSaveError = ref('')
const drawerMode = ref<'view' | 'edit'>('view')
const currentArticle = ref<ContentArticleDetail | null>(null)

const editor = reactive({
  id: '',
  title: '',
  summary: '',
  content: '',
  tagsInput: '',
  keywordsInput: '',
  status: 'DRAFT'
})

const stats = computed(() => {
  const total = articles.value.length
  const ai = articles.value.filter(item => item.sourceType === 'AI_GENERATION').length
  const pending = articles.value.filter(item => item.reviewStatus === 'pending').length
  const published = articles.value.filter(item => item.publishStatus === 'published').length

  return {
    total,
    ai,
    pending,
    published
  }
})

const durationText = computed(() => {
  const value = Number(generationResult.value?.durationMs || 0)
  if (!value) return ''
  return `${Math.round(value / 1000)} 秒`
})

function openCreatePanel() {
  showCreatePanel.value = true
  saveDraftToLocal()
}

function parseKeywords() {
  return keywordInput.value
    .split(/[,，]/)
    .map(item => item.trim())
    .filter(Boolean)
}

function saveDraftToLocal() {
  const draft = {
    showCreatePanel: showCreatePanel.value,
    keywordInput: keywordInput.value,
    form: {
      provider: form.provider,
      scene: form.scene,
      contentType: form.contentType,
      sourceType: form.sourceType,
      manualTopic: form.manualTopic,
      prompt: form.prompt,
      targetAudience: form.targetAudience,
      options: { ...form.options }
    }
  }

  localStorage.setItem(DRAFT_KEY, JSON.stringify(draft))
}

function restoreDraftFromLocal() {
  const raw = localStorage.getItem(DRAFT_KEY)
  if (!raw) return

  try {
    const draft = JSON.parse(raw)
    if (typeof draft.showCreatePanel === 'boolean') {
      showCreatePanel.value = draft.showCreatePanel
    }
    if (typeof draft.keywordInput === 'string') {
      keywordInput.value = draft.keywordInput
    }
    if (draft.form) {
      Object.assign(form, {
        ...form,
        ...draft.form,
        options: {
          ...form.options,
          ...(draft.form.options || {})
        }
      })
    }
  } catch {
    localStorage.removeItem(DRAFT_KEY)
  }
}

function clearPolling() {
  if (pollingTimer) {
    window.clearInterval(pollingTimer)
    pollingTimer = undefined
  }
}

async function pollGeneration(recordId: string) {
  try {
    const task = await getContentGenerationTask(recordId)

    if (task.status === 'success' && task.result) {
      generationResult.value = task.result
      generating.value = false
      generationStatusText.value = '生成完成，可以预览并保存为草稿'
      activeRecordId.value = ''
      localStorage.removeItem(TASK_KEY)
      clearPolling()
      return
    }

    if (task.status === 'failed') {
      generating.value = false
      generateError.value = task.message || '生成失败，请稍后重试'
      generationStatusText.value = ''
      activeRecordId.value = ''
      localStorage.removeItem(TASK_KEY)
      clearPolling()
      return
    }

    generationStatusText.value = 'AI 正在生成内容，页面可保持打开，也可以稍后返回查看'
  } catch (error: any) {
    generateError.value = error?.message || '查询生成状态失败'
    generating.value = false
    generationStatusText.value = ''
    clearPolling()
  }
}

function startPolling(recordId: string) {
  clearPolling()
  activeRecordId.value = recordId
  localStorage.setItem(TASK_KEY, recordId)
  generating.value = true
  generationStatusText.value = '生成任务已提交，正在等待模型返回结果'

  pollGeneration(recordId)
  pollingTimer = window.setInterval(() => {
    pollGeneration(recordId)
  }, 3000)
}

async function handleGenerate() {
  generateError.value = ''
  saveError.value = ''
  generationStatusText.value = ''
  savedArticleId.value = ''
  generationResult.value = null
  generating.value = true

  try {
    const payload: ContentGenerationRequest = {
      ...form,
      targetKeywords: parseKeywords(),
      options: { ...form.options }
    }

    saveDraftToLocal()

    const task = await startContentGeneration(payload)
    startPolling(task.recordId)
  } catch (error: any) {
    generateError.value = error?.message || '生成任务提交失败，请稍后重试'
    generating.value = false
    generationStatusText.value = ''
  }
}

async function handleSaveDraft() {
  if (!generationResult.value?.recordId) return

  saveError.value = ''
  saving.value = true

  try {
    const result = await saveGeneratedArticle({
      generationRecordId: generationResult.value.recordId,
      title: generationResult.value.title,
      summary: generationResult.value.summary,
      content: generationResult.value.content,
      contentType: generationResult.value.contentType,
      keywords: generationResult.value.keywords,
      tags: generationResult.value.tags,
      status: 'DRAFT'
    })

    savedArticleId.value = result.articleId

    articles.value.unshift({
      id: result.articleId,
      title: generationResult.value.title,
      status: result.status,
      sourceType: 'AI_GENERATION',
      generationRecordId: result.generationRecordId,
      reviewStatus: 'not_submitted',
      publishStatus: 'unpublished',
      visibilityRecheckStatus: 'not_checked',
      qualityScore: generationResult.value.quality?.overallScore,
      tags: generationResult.value.tags,
      keywords: generationResult.value.keywords,
      createdAt: '刚刚'
    })
  } catch (error: any) {
    saveError.value = error?.message || '保存草稿失败，请稍后重试'
  } finally {
    saving.value = false
  }
}


function splitInput(value: string) {
  return value
    .split(/[,，]/)
    .map(item => item.trim())
    .filter(Boolean)
}

function fillEditor(article: ContentArticleDetail) {
  editor.id = article.id
  editor.title = article.title || ''
  editor.summary = article.summary || ''
  editor.content = article.content || ''
  editor.tagsInput = (article.tags || []).join(', ')
  editor.keywordsInput = (article.keywords || []).join(', ')
  editor.status = article.status || 'DRAFT'
}

async function openArticleDrawer(id: string, mode: 'view' | 'edit') {
  articleDrawerVisible.value = true
  drawerMode.value = mode
  articleLoading.value = true
  articleSaveMessage.value = ''
  articleSaveError.value = ''

  try {
    const article = await getContentArticle(id)
    currentArticle.value = article
    fillEditor(article)
  } catch (error: any) {
    articleSaveError.value = error?.message || '文章加载失败'
  } finally {
    articleLoading.value = false
  }
}

function closeArticleDrawer() {
  articleDrawerVisible.value = false
  articleSaveMessage.value = ''
  articleSaveError.value = ''
}

function switchToEdit() {
  if (currentArticle.value) {
    fillEditor(currentArticle.value)
  }
  drawerMode.value = 'edit'
}

async function handleUpdateArticle() {
  if (!editor.id) return

  articleSaving.value = true
  articleSaveMessage.value = ''
  articleSaveError.value = ''

  try {
    const updated = await updateContentArticle(editor.id, {
      title: editor.title,
      summary: editor.summary,
      content: editor.content,
      tags: splitInput(editor.tagsInput),
      keywords: splitInput(editor.keywordsInput),
      status: editor.status
    })

    currentArticle.value = updated
    fillEditor(updated)
    articleSaveMessage.value = '修改已保存'
    drawerMode.value = 'view'

    const index = articles.value.findIndex(item => item.id === updated.id)
    if (index >= 0) {
      articles.value[index] = {
        ...articles.value[index],
        title: updated.title,
        status: updated.status,
        tags: updated.tags,
        keywords: updated.keywords,
        qualityScore: updated.qualityScore,
        reviewStatus: updated.reviewStatus,
        publishStatus: updated.publishStatus,
        visibilityRecheckStatus: updated.visibilityRecheckStatus,
        createdAt: updated.createdAt || articles.value[index].createdAt
      }
    }
  } catch (error: any) {
    articleSaveError.value = error?.message || '文章保存失败'
  } finally {
    articleSaving.value = false
  }
}

async function loadArticles() {
  try {
    const data = await getArticleList({
      keyword: filters.keyword || undefined,
      sourceType: filters.sourceType || undefined,
      reviewStatus: filters.reviewStatus || undefined
    })

    if (Array.isArray(data)) {
      articles.value = normalizeArticles(data)
      return
    }

    if (Array.isArray(data?.records)) {
      articles.value = normalizeArticles(data.records)
      return
    }

    if (Array.isArray(data?.list)) {
      articles.value = normalizeArticles(data.list)
      return
    }

    if (Array.isArray(data?.items)) {
      articles.value = normalizeArticles(data.items)
      return
    }
  } catch {
    // 旧文章列表接口如果暂未适配，不影响 AI 创作主链路。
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
    publishStatus: item.publishStatus || item.publish_status,
    visibilityRecheckStatus: item.visibilityRecheckStatus || item.visibility_recheck_status,
    qualityScore: Number(item.qualityScore ?? item.quality_score ?? 0) || undefined,
    createdAt: item.createdAt || item.created_at || '',
    tags: item.tags || [],
    keywords: item.keywords || []
  }))
}

function sourceLabel(value?: string) {
  const map: Record<string, string> = {
    AI_GENERATION: 'AI 自动化文章',
    UPLOAD: '上传的文章',
    MANUAL: '手动创建'
  }
  return map[value || ''] || value || '-'
}

function reviewLabel(value?: string) {
  const map: Record<string, string> = {
    not_submitted: '未提交',
    pending: '待审核',
    approved: '已审核',
    rejected: '已驳回'
  }
  return map[value || ''] || value || '-'
}

function publishLabel(value?: string) {
  const map: Record<string, string> = {
    unpublished: '未发布',
    partial_published: '部分发布',
    published: '已发布'
  }
  return map[value || ''] || value || '-'
}

function recheckLabel(value?: string) {
  const map: Record<string, string> = {
    not_checked: '未回测',
    checking: '回测中',
    checked: '已回测',
    failed: '回测异常'
  }
  return map[value || ''] || value || '-'
}

watch(
  () => ({
    showCreatePanel: showCreatePanel.value,
    keywordInput: keywordInput.value,
    provider: form.provider,
    scene: form.scene,
    contentType: form.contentType,
    sourceType: form.sourceType,
    manualTopic: form.manualTopic,
    prompt: form.prompt,
    targetAudience: form.targetAudience,
    options: { ...form.options }
  }),
  () => {
    saveDraftToLocal()
  },
  { deep: true }
)

onMounted(() => {
  restoreDraftFromLocal()
  loadArticles()

  const unfinishedTask = localStorage.getItem(TASK_KEY)
  if (unfinishedTask) {
    showCreatePanel.value = true
    startPolling(unfinishedTask)
  }
})

onBeforeUnmount(() => {
  clearPolling()
})
</script>

<style scoped>
.content-page {
  min-height: 100%;
  padding: 28px;
  background: #f6f7fb;
  color: #111827;
}

.hero,
.create-panel,
.result-panel,
.table-card {
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.06);
}

.hero {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  padding: 30px;
}

.eyebrow {
  margin-bottom: 8px;
  font-size: 12px;
  letter-spacing: 0.12em;
  color: #6b7280;
  font-weight: 700;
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

h2 {
  font-size: 22px;
}

.hero p,
.panel-header p,
.table-header p {
  margin-top: 10px;
  color: #6b7280;
  line-height: 1.7;
}

.hero-actions,
.panel-actions {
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
  font-weight: 700;
}

.primary-btn {
  padding: 12px 18px;
  background: #111827;
  color: #ffffff;
}

.primary-btn:disabled {
  cursor: not-allowed;
  opacity: 0.55;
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
  margin-right: 8px;
  background: transparent;
  color: #2563eb;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(160px, 1fr));
  gap: 16px;
  margin: 18px 0;
}

.stat-card {
  padding: 20px;
  background: #ffffff;
  border: 1px solid #e5e7eb;
  border-radius: 18px;
}

.stat-card span,
.score-card span,
.quality-grid span {
  display: block;
  color: #6b7280;
  font-size: 13px;
}

.stat-card strong {
  display: block;
  margin-top: 8px;
  font-size: 28px;
}

.create-panel,
.result-panel,
.table-card {
  margin-top: 18px;
  padding: 24px;
}

.panel-header,
.result-header,
.table-header {
  display: flex;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 22px;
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
  color: #374151;
  font-size: 14px;
  font-weight: 700;
}

input,
select,
textarea {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #d1d5db;
  border-radius: 12px;
  padding: 12px 14px;
  background: #ffffff;
  color: #111827;
  font: inherit;
}

textarea {
  resize: vertical;
  line-height: 1.7;
}

.option-row {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin: 18px 0;
  color: #374151;
}

.option-row label {
  display: flex;
  align-items: center;
  gap: 8px;
}

.option-row input {
  width: auto;
}

.error-text {
  color: #dc2626;
  font-weight: 700;
}

.success-text {
  color: #059669;
  font-weight: 700;
}

.score-card {
  min-width: 110px;
  height: 90px;
  border-radius: 18px;
  background: #f9fafb;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  border: 1px solid #e5e7eb;
}

.score-card strong {
  margin-top: 6px;
  font-size: 30px;
}

.meta-row,
.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 14px;
}

.meta-row span,
.tag-row span,
.article-tags span {
  padding: 6px 10px;
  border-radius: 999px;
  background: #f3f4f6;
  color: #374151;
  font-size: 12px;
}

.markdown-preview {
  margin-top: 16px;
  border-radius: 16px;
  background: #0f172a;
  color: #f8fafc;
  overflow: auto;
}

.markdown-preview pre {
  margin: 0;
  padding: 22px;
  white-space: pre-wrap;
  line-height: 1.8;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
}

.faq-block,
.cta-block {
  margin-top: 18px;
  padding: 18px;
  border-radius: 16px;
  background: #f9fafb;
  border: 1px solid #e5e7eb;
}

.faq-item {
  margin-top: 14px;
}

.faq-item p,
.cta-block p {
  margin-top: 8px;
  color: #4b5563;
  line-height: 1.7;
}

.quality-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(120px, 1fr));
  gap: 12px;
  margin-top: 18px;
}

.quality-grid div {
  padding: 14px;
  border-radius: 14px;
  background: #f9fafb;
  border: 1px solid #e5e7eb;
}

.quality-grid strong {
  display: block;
  margin-top: 6px;
  font-size: 20px;
}

.filters {
  display: grid;
  grid-template-columns: 1.4fr 1fr 1fr auto;
  gap: 12px;
  margin-bottom: 16px;
}

.table-wrap {
  overflow: auto;
}

table {
  width: 100%;
  border-collapse: collapse;
  background: #ffffff;
}

th,
td {
  padding: 14px 12px;
  border-bottom: 1px solid #e5e7eb;
  text-align: left;
  vertical-align: top;
  font-size: 14px;
}

th {
  color: #6b7280;
  font-size: 13px;
  background: #f9fafb;
}

.article-title {
  font-weight: 800;
}

.article-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 8px;
}

.empty-cell {
  padding: 34px;
  text-align: center;
  color: #6b7280;
}

@media (max-width: 900px) {
  .hero,
  .panel-header,
  .result-header,
  .table-header {
    flex-direction: column;
  }

  .stats-grid,
  .form-grid,
  .quality-grid,
  .filters {
    grid-template-columns: 1fr;
  }
}

/* ===== Content studio wide-screen refinement ===== */
.content-page {
  width: 100%;
  box-sizing: border-box;
  padding: 24px 32px 40px;
}

.hero,
.create-panel,
.result-panel,
.table-card {
  width: 100%;
  box-sizing: border-box;
}

.create-panel {
  overflow: hidden;
}

.table-card {
  min-height: 320px;
}

@media (min-width: 1440px) {
  .content-page {
    padding-left: 40px;
    padding-right: 40px;
  }

  .form-grid {
    grid-template-columns: repeat(2, minmax(320px, 1fr));
  }

  .filters {
    grid-template-columns: minmax(360px, 1.4fr) minmax(220px, 1fr) minmax(220px, 1fr) auto;
  }
}

@media (min-width: 1680px) {
  .content-page {
    padding-left: 48px;
    padding-right: 48px;
  }
}


/* ===== Article drawer ===== */
.drawer-mask {
  position: fixed;
  inset: 0;
  z-index: 100;
  display: flex;
  justify-content: flex-end;
  background: rgba(15, 23, 42, 0.36);
  backdrop-filter: blur(4px);
}

.article-drawer {
  width: min(860px, 88vw);
  height: 100vh;
  overflow: auto;
  background: #ffffff;
  box-shadow: -24px 0 60px rgba(15, 23, 42, 0.22);
  padding: 26px;
  box-sizing: border-box;
}

.drawer-header,
.drawer-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.drawer-header {
  padding-bottom: 18px;
  border-bottom: 1px solid #e5e7eb;
  margin-bottom: 20px;
}

.drawer-loading {
  padding: 40px;
  text-align: center;
  color: #6b7280;
}

.article-view h1 {
  font-size: 28px;
  line-height: 1.35;
  margin-bottom: 12px;
}

.article-summary {
  color: #4b5563;
  line-height: 1.8;
  margin-bottom: 18px;
}

.article-content-preview {
  margin-top: 18px;
  border-radius: 16px;
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  overflow: auto;
}

.article-content-preview pre {
  margin: 0;
  padding: 22px;
  white-space: pre-wrap;
  line-height: 1.85;
  font-family: inherit;
  color: #111827;
}

.article-edit .full-field {
  margin-top: 16px;
}

.article-edit textarea {
  line-height: 1.75;
}

.drawer-actions {
  justify-content: flex-start;
  margin-top: 20px;
  padding-top: 18px;
  border-top: 1px solid #e5e7eb;
}


/* ===== Knowledge enhanced generation badge ===== */
.knowledge-usage-card {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  align-items: center;
  margin: 16px 0;
  padding: 16px 18px;
  border: 1px solid #bbf7d0;
  border-radius: 16px;
  background: #f0fdf4;
}

.knowledge-usage-card strong {
  display: block;
  color: #166534;
  font-size: 15px;
  margin-bottom: 4px;
}

.knowledge-usage-card span {
  color: #166534;
  font-size: 13px;
}

.knowledge-usage-metrics {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: flex-end;
}

.knowledge-usage-metrics span {
  padding: 6px 10px;
  border-radius: 999px;
  background: #dcfce7;
  font-weight: 800;
}

@media (max-width: 900px) {
  .knowledge-usage-card {
    flex-direction: column;
    align-items: flex-start;
  }

  .knowledge-usage-metrics {
    justify-content: flex-start;
  }
}

</style>
