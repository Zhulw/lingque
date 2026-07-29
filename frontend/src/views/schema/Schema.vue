<template>
  <div>
    <div class="page-head">
      <div>
        <span>SCHEMA MARKUP</span>
        <h1>Schema 标记生成器</h1>
        <p>自动生成 JSON-LD 结构化数据，提升内容在 AI 搜索引擎中的可理解性和引用概率。</p>
      </div>
    </div>

    <!-- 统计卡片 -->
    <section class="stats-grid">
      <div class="stat-card">
        <b>{{ stats.templateCount }}</b>
        <span>已生成模板</span>
      </div>
      <div class="stat-card">
        <b>{{ stats.validTemplateCount }}</b>
        <span>有效模板</span>
      </div>
      <div class="stat-card">
        <b>{{ stats.articleWithSchemaCount }}</b>
        <span>已绑定文章</span>
      </div>
    </section>

    <div class="two-col">
      <section class="panel">
        <div class="panel-head"><div><h3>生成 Schema</h3><p>选择类型并输入内容，AI 将自动生成 JSON-LD 代码。</p></div></div>
        <div class="form-field">
          <label>Schema 类型</label>
          <select v-model="genForm.schemaType">
            <option v-for="opt in schemaTypeOptions" :key="opt.value" :value="opt.value">{{ opt.label }}</option>
          </select>
        </div>
        <div class="form-field">
          <label>名称</label>
          <input v-model="genForm.name" placeholder="Schema 模板名称" />
        </div>
        <div class="form-field">
          <label>来源 URL</label>
          <input v-model="genForm.sourceUrl" placeholder="https://..." />
        </div>
        <div class="form-field">
          <label>文章内容</label>
          <textarea v-model="genForm.content" rows="8" placeholder="粘贴文章或页面内容..."></textarea>
        </div>
        <button class="btn btn-dark" :disabled="generating" @click="handleGenerate">
          {{ generating ? 'AI 生成中...' : '生成 JSON-LD' }}
        </button>

        <div v-if="result" class="result-section">
          <div class="result-head">
            <b>生成结果</b>
            <span class="valid-tag" :class="result.valid ? 'yes' : 'no'">{{ result.valid ? '校验通过' : '格式警告' }}</span>
          </div>
          <p class="result-msg">{{ result.validationMessage }}</p>
          <pre class="code-block"><code>{{ result.jsonLd }}</code></pre>
          <button class="btn btn-sm" @click="copyJsonLd">复制代码</button>
        </div>
      </section>

      <section class="panel">
        <div class="panel-head"><div><h3>校验 Schema</h3><p>粘贴已有的 JSON-LD 代码进行校验。</p></div></div>
        <div class="form-field">
          <label>JSON-LD 代码</label>
          <textarea v-model="validateInput" rows="10" placeholder='粘贴 JSON-LD 代码...'></textarea>
        </div>
        <button class="btn btn-dark" @click="handleValidate">校验</button>
        <div v-if="validateResult" class="result-section">
          <span class="valid-tag" :class="validateResult.valid ? 'yes' : 'no'">{{ validateResult.validationMessage }}</span>
        </div>

        <div class="panel-head" style="margin-top: 24px;"><div><h3>绑定到文章</h3><p>为内容工坊的文章自动生成并保存 Schema。</p></div></div>
        <div class="form-field">
          <label>选择文章</label>
          <select v-model="selectedArticleId">
            <option value="">请选择文章</option>
            <option v-for="article in articles" :key="article.id" :value="article.id">
              {{ article.title }} {{ article.schemaJsonLd ? '✓' : '' }}
            </option>
          </select>
        </div>
        <div class="form-field">
          <label>Schema 类型</label>
          <select v-model="articleSchemaType">
            <option v-for="opt in articleSchemaTypeOptions" :key="opt.value" :value="opt.value">{{ opt.label }}</option>
          </select>
        </div>
        <button class="btn btn-dark" :disabled="applying || !selectedArticleId" @click="handleApplyToArticle">
          {{ applying ? '生成并绑定中...' : '生成并绑定到文章' }}
        </button>
        <p v-if="applyMessage" class="apply-msg" :class="applySuccess ? 'success' : 'error'">{{ applyMessage }}</p>
      </section>
    </div>

    <section class="panel" v-if="templates.length > 0">
      <div class="panel-head"><div><h3>已保存的 Schema 模板</h3></div></div>
      <div class="template-list">
        <div v-for="t in templates" :key="t.id" class="template-card">
          <div class="template-head">
            <b>{{ t.name }}</b>
            <span class="type-tag">{{ t.schemaType }}</span>
            <span class="valid-tag" :class="t.isValid ? 'yes' : 'no'">{{ t.isValid ? '有效' : '警告' }}</span>
          </div>
          <pre class="code-block small"><code>{{ t.jsonLd }}</code></pre>
          <button class="btn btn-sm" @click="copyTemplate(t.jsonLd)">复制</button>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  generateSchema, validateSchema, getSchemaTemplates, getSchemaStats,
  applySchemaToArticle, schemaTypeOptions,
  type SchemaGenerateResponse, type SchemaTemplate, type SchemaStats
} from '@/api/schema'
import { getArticles, type Article } from '@/api/article'
import { notifyError, notifySuccess } from '@/utils/feedback'

const genForm = ref({ schemaType: 'Article', name: '', sourceUrl: '', content: '' })
const generating = ref(false)
const result = ref<SchemaGenerateResponse | null>(null)
const validateInput = ref('')
const validateResult = ref<SchemaGenerateResponse | null>(null)
const templates = ref<SchemaTemplate[]>([])
const stats = ref<SchemaStats>({ templateCount: 0, validTemplateCount: 0, articleWithSchemaCount: 0 })

const articles = ref<Article[]>([])
const selectedArticleId = ref<number | ''>('')
const articleSchemaType = ref('Article')
const applying = ref(false)
const applyMessage = ref('')
const applySuccess = ref(false)

const articleSchemaTypeOptions = schemaTypeOptions.filter(
  opt => ['Article', 'FAQPage', 'HowTo', 'Product', 'Organization'].includes(opt.value)
)

const route = useRoute()
const router = useRouter()

async function loadTemplates() {
  try { templates.value = await getSchemaTemplates() } catch { /* */ }
}

async function loadStats() {
  try { stats.value = await getSchemaStats() } catch { /* */ }
}

async function loadArticles() {
  try {
    const res = await getArticles({ pageNo: 1, pageSize: 100 })
    articles.value = res.records
  } catch { /* */ }
}

onMounted(() => {
  loadTemplates()
  loadStats()
  loadArticles().then(() => {
    const queryArticleId = route.query.articleId
    if (queryArticleId) {
      const id = Number(queryArticleId)
      if (articles.value.some(a => a.id === id)) {
        selectedArticleId.value = id
      }
    }
  })

  if (route.query.action === 'create_schema') {
    if (route.query.title) {
      genForm.value.name = route.query.title as string
    }
    if (route.query.prompt) {
      genForm.value.content = route.query.prompt as string
    }
    router.replace({ path: route.path })
  }
})

async function handleGenerate() {
  if (!genForm.value.content) return
  generating.value = true
  try {
    result.value = await generateSchema(genForm.value)
    await loadTemplates()
    await loadStats()
  } catch { /* */ }
  generating.value = false
}

async function handleValidate() {
  if (!validateInput.value) return
  try { validateResult.value = await validateSchema(validateInput.value) } catch { /* */ }
}

async function handleApplyToArticle() {
  if (!selectedArticleId.value) return
  applying.value = true
  applyMessage.value = ''
  try {
    const res = await applySchemaToArticle(selectedArticleId.value, articleSchemaType.value)
    applySuccess.value = res.valid
    applyMessage.value = res.valid
      ? '已成功生成 Schema 并绑定到文章'
      : (res.validationMessage || 'Schema 生成失败')
    await loadStats()
    await loadArticles()
    await loadTemplates()
  } catch (e: any) {
    applySuccess.value = false
    applyMessage.value = e?.response?.data?.message || e?.message || '绑定失败'
  }
  applying.value = false
}

async function copyJsonLd() {
  if (result.value?.jsonLd) {
    try {
      await navigator.clipboard.writeText(result.value.jsonLd)
      notifySuccess('已复制到剪贴板')
    } catch (error) {
      notifyError(error, '复制失败，请手动选择内容')
    }
  }
}

async function copyTemplate(jsonLd: string) {
  try {
    await navigator.clipboard.writeText(jsonLd)
    notifySuccess('已复制到剪贴板')
  } catch (error) {
    notifyError(error, '复制失败，请手动选择内容')
  }
}
</script>

<style scoped>
.stats-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; margin-bottom: 20px; }
.stat-card { background: #fff; border: 1px solid #e2e8f0; border-radius: 12px; padding: 18px; text-align: center; }
.stat-card b { display: block; font-size: 28px; color: #0f172a; margin-bottom: 4px; }
.stat-card span { font-size: 13px; color: #64748b; }

.two-col { display: grid; grid-template-columns: 1fr 1fr; gap: 18px; margin-bottom: 18px; }
@media (max-width: 1280px) { .two-col { grid-template-columns: 1fr; } }

.form-field { margin-bottom: 14px; }
.form-field label { display: block; font-size: 13px; font-weight: 600; margin-bottom: 6px; color: #334155; }
.form-field input, .form-field textarea, .form-field select { width: 100%; padding: 10px 12px; border: 1px solid #e2e8f0; border-radius: 10px; font-size: 14px; box-sizing: border-box; font-family: inherit; }

.result-section { margin-top: 20px; padding: 16px; border-radius: 12px; background: #f8faf9; }
.result-head { display: flex; align-items: center; gap: 10px; margin-bottom: 8px; }
.result-msg { font-size: 13px; color: #475569; margin: 0 0 12px; }
.valid-tag { font-size: 11px; padding: 2px 8px; border-radius: 4px; font-weight: 700; }
.valid-tag.yes { background: #dcfce7; color: #166534; }
.valid-tag.no { background: #fef9c3; color: #a16207; }

.code-block { padding: 14px; border-radius: 10px; background: #1e293b; color: #e2e8f0; overflow-x: auto; font-size: 12px; line-height: 1.6; max-height: 300px; }
.code-block.small { font-size: 11px; max-height: 200px; }
.type-tag { font-size: 11px; padding: 2px 8px; border-radius: 4px; background: #e0f2fe; color: #0369a1; }

.template-list { display: grid; grid-template-columns: repeat(auto-fill, minmax(340px, 1fr)); gap: 14px; }
.template-card { padding: 16px; border-radius: 12px; background: #f8faf9; }
.template-head { display: flex; align-items: center; gap: 8px; margin-bottom: 10px; }
.template-head b { font-size: 14px; }

.apply-msg { margin-top: 10px; font-size: 13px; }
.apply-msg.success { color: #166534; }
.apply-msg.error { color: #b91c1c; }
</style>
