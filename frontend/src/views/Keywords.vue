<template>
  <div class="keywords-page">
    <section class="hero-card">
      <div>
        <div class="eyebrow">QUESTION INTELLIGENCE</div>
        <h1>关键词与问题库</h1>
        <p>沉淀核心词、长尾词、用户问题和主题簇，为 AI 可见度诊断、内容生成和回测提供问题资产。</p>
      </div>
      <div class="hero-actions">
        <button class="secondary-btn" type="button" @click="openTemplateGuide">从行业模板导入</button>
        <button class="secondary-btn" type="button" @click="openCsvImport">CSV 导入</button>
        <button class="secondary-btn" type="button" @click="openExpandDialog">智能扩词</button>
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

      <div v-if="showTemplatePanel" class="template-guide">
        <div class="guide-hero">
          <div>
            <div class="eyebrow">INDUSTRY TEMPLATE</div>
            <h2>构建你的第一批 GEO 关键词与问题资产</h2>
            <p>
              根据行业、业务场景和目标客户，从平台模板库中选择关键词、用户问题和诊断问题，
              一键导入后即可用于内容生成、AI 可见度诊断和回测。
            </p>
          </div>
          <div class="guide-hero-actions">
            <button
              v-if="items.length > 0"
              class="ghost-btn"
              type="button"
              @click="closeTemplateGuide"
            >
              返回我的库
            </button>
            <button
              v-else
              class="ghost-btn"
              type="button"
              :disabled="onboardingSaving"
              @click="handleDismissGuide"
            >
              稍后再说
            </button>
          </div>
        </div>

        <div class="guide-steps">
          <span :class="{ active: selectedIndustryCode }">1 选择行业</span>
          <span :class="{ active: selectedSubIndustryCode }">2 选择业务场景</span>
          <span :class="{ active: selectedTargetAudience }">3 选择目标客户</span>
          <span :class="{ active: selectedTemplateIds.length > 0 }">4 勾选推荐项</span>
          <span :class="{ active: selectedTemplateIds.length > 0 }">5 导入我的库</span>
        </div>

        <div v-if="templateError" class="guide-error">{{ templateError }}</div>
        <div v-if="templateNotice" class="guide-notice">{{ templateNotice }}</div>

        <section class="guide-section">
          <div class="section-head">
            <h3>选择行业</h3>
            <p>行业决定系统推荐的基础问题池。</p>
          </div>
          <div class="option-grid">
            <button
              v-for="industry in industryOptions"
              :key="industry.industryCode"
              type="button"
              :class="{ selected: selectedIndustryCode === industry.industryCode }"
              @click="selectIndustry(industry.industryCode)"
            >
              <strong>{{ industry.industryName }}</strong>
              <span>{{ industry.subCount }} 个场景 · {{ industry.templateCount }} 条模板</span>
            </button>
          </div>
        </section>

        <section v-if="selectedIndustryCode" class="guide-section">
          <div class="section-head">
            <h3>选择业务场景</h3>
            <p>细分业务会影响关键词的业务边界和问题表达。</p>
          </div>
          <div class="option-grid compact">
            <button
              v-for="sub in subIndustryOptions"
              :key="sub.subIndustryCode"
              type="button"
              :class="{ selected: selectedSubIndustryCode === sub.subIndustryCode }"
              @click="selectSubIndustry(sub.subIndustryCode)"
            >
              <strong>{{ sub.subIndustryName }}</strong>
              <span>{{ sub.templateCount }} 条模板</span>
            </button>
          </div>
        </section>

        <section v-if="selectedSubIndustryCode" class="guide-section">
          <div class="section-head">
            <h3>选择目标客户</h3>
            <p>目标客户不同，问题会更偏向老板、行政、HR、采购或实际使用者。</p>
          </div>
          <div class="audience-list">
            <button
              v-for="audience in audienceOptions"
              :key="audience"
              type="button"
              :class="{ selected: selectedTargetAudience === audience }"
              @click="selectAudience(audience)"
            >
              {{ audience }}
            </button>
          </div>
        </section>

        <section v-if="selectedTargetAudience" class="guide-section">
          <div class="section-head split">
            <div>
              <h3>选择推荐关键词与问题</h3>
              <p>建议优先保留 P1 项和“可见度诊断问题”，后续可在我的库中继续编辑。</p>
            </div>
            <div class="template-tools">
              <button class="ghost-btn" type="button" @click="selectAllTemplates">全选</button>
              <button class="ghost-btn" type="button" @click="clearTemplateSelection">清空</button>
            </div>
          </div>

          <div v-if="templateLoading" class="empty">正在加载行业模板...</div>

          <div v-else-if="templates.length === 0" class="empty">
            当前行业场景暂无模板，请更换目标客户或联系平台维护模板库。
          </div>

          <div v-else class="template-groups">
            <div
              v-for="group in groupedTemplates"
              :key="group.key"
              class="template-group"
            >
              <div class="template-group-title">
                <strong>{{ group.title }}</strong>
                <span>{{ group.items.length }} 条</span>
              </div>

              <label
                v-for="tpl in group.items"
                :key="tpl.id"
                class="template-row"
                :class="{ checked: selectedTemplateIds.includes(tpl.id) }"
              >
                <input
                  type="checkbox"
                  :checked="selectedTemplateIds.includes(tpl.id)"
                  @change="toggleTemplate(tpl.id)"
                />
                <div>
                  <h4>{{ tpl.text }}</h4>
                  <p>
                    {{ itemTypeLabel(tpl.itemType) }}
                    · {{ keywordTypeLabel(tpl.keywordType || undefined) }}
                    <template v-if="tpl.questionType"> · {{ questionTypeLabel(tpl.questionType) }}</template>
                    · P{{ tpl.priority || 3 }}
                  </p>
                  <div class="usage-tags">
                    <span v-if="tpl.useForGeneration">内容生成</span>
                    <span v-if="tpl.useForDiagnosis">可见度诊断</span>
                    <span v-if="tpl.useForRecheck">回测</span>
                    <span v-if="tpl.expectBrandMention">期望品牌出现</span>
                  </div>
                </div>
              </label>
            </div>
          </div>
        </section>

        <section v-if="selectedTargetAudience" class="guide-confirm">
          <div>
            <strong>即将导入 {{ selectedTemplateIds.length }} 条资产</strong>
            <p>
              导入后会复制到当前租户的“我的关键词与问题库”，并自动跳过重复项。
            </p>
          </div>
          <button
            class="primary-btn"
            type="button"
            :disabled="importingTemplates || selectedTemplateIds.length === 0"
            @click="handleImportTemplates"
          >
            {{ importingTemplates ? '导入中...' : `导入 ${selectedTemplateIds.length} 条到我的库` }}
          </button>
        </section>
      </div>

      <template v-else>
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

        <div v-else-if="items.length === 0" class="empty empty-guide">
          <h3>还没有关键词与问题资产</h3>
          <p>从行业模板库快速构建第一批 GEO 问题资产，也可以手动新增。</p>
          <div>
            <button class="primary-btn" type="button" @click="openTemplateGuide">从行业模板开始</button>
            <button class="secondary-btn" type="button" @click="openCreateDialog">手动新增</button>
          </div>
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
      </template>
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

    <div v-if="csvDialogVisible" class="dialog-mask" @click.self="closeCsvImport">
      <section class="dialog csv-dialog">
        <div class="dialog-head">
          <div>
            <div class="eyebrow">CSV IMPORT</div>
            <h2>CSV 导入关键词 / 问题</h2>
            <p>批量导入已有词库，重复项会自动跳过。</p>
          </div>
          <button class="ghost-btn" type="button" @click="closeCsvImport">关闭</button>
        </div>

        <div class="csv-template">
          <p>CSV 字段：text, itemType, keywordType, intent, clusterName, scenario, priority</p>
          <button class="link-btn" type="button" @click="downloadCsvTemplate">下载模板</button>
        </div>

        <div
          class="upload-dropzone"
          :class="{ active: csvDragging }"
          @dragenter.prevent="csvDragging = true"
          @dragover.prevent="csvDragging = true"
          @dragleave.prevent="csvDragging = false"
          @drop.prevent="handleCsvDrop"
          @click="triggerCsvInput"
        >
          <input :ref="setCsvInputRef" type="file" accept=".csv" hidden @change="handleCsvFileChange" />
          <div v-if="csvFile" class="upload-file">
            <strong>{{ csvFile.name }}</strong>
            <span>{{ formatFileSize(csvFile.size) }}</span>
          </div>
          <div v-else class="upload-placeholder">
            <strong>点击选择 CSV 文件或拖拽到此处</strong>
            <span>仅支持 .csv 格式，建议单次 1000 条以内</span>
          </div>
        </div>

        <div v-if="csvError" class="upload-error">{{ csvError }}</div>
        <div v-if="csvNotice" class="upload-success">{{ csvNotice }}</div>

        <div class="dialog-actions">
          <button class="secondary-btn" type="button" @click="closeCsvImport">取消</button>
          <button class="primary-btn" type="button" :disabled="!csvFile || csvUploading" @click="handleCsvUpload">
            {{ csvUploading ? '导入中...' : '开始导入' }}
          </button>
        </div>
      </section>
    </div>

    <div v-if="expandDialogVisible" class="dialog-mask" @click.self="closeExpandDialog">
      <section class="dialog expand-dialog">
        <div class="dialog-head">
          <div>
            <div class="eyebrow">KEYWORD EXPANSION</div>
            <h2>智能扩词</h2>
            <p>基于种子关键词，由 AI 生成同义变体、长尾问题、对比与决策类问题。</p>
          </div>
          <button class="ghost-btn" type="button" @click="closeExpandDialog">关闭</button>
        </div>

        <label class="full-field">
          <span>种子关键词（逗号分隔）</span>
          <input v-model="expandForm.seedKeywords" placeholder="GEO优化, AI可见度, 品牌搜索优化" />
        </label>

        <div class="form-grid">
          <label>
            <span>扩展数量</span>
            <input v-model.number="expandForm.count" type="number" min="5" max="50" />
          </label>
          <label>
            <span>语言风格</span>
            <select v-model="expandForm.tone">
              <option value="professional">专业</option>
              <option value="concise">简洁</option>
              <option value="educational">科普</option>
              <option value="business">商务</option>
            </select>
          </label>
        </div>

        <div class="dialog-actions">
          <button class="secondary-btn" type="button" @click="closeExpandDialog">取消</button>
          <button class="primary-btn" type="button" :disabled="expanding" @click="handleExpand">
            {{ expanding ? '扩词中...' : '开始扩词' }}
          </button>
        </div>

        <div v-if="expandError" class="upload-error">{{ expandError }}</div>

        <div v-if="expandCandidates.length > 0" class="expand-results">
          <div class="expand-results-head">
            <strong>候选词（{{ selectedCandidateIds.length }} / {{ expandCandidates.length }} 已选）</strong>
            <div>
              <button class="ghost-btn" type="button" @click="selectAllCandidates">全选</button>
              <button class="ghost-btn" type="button" @click="clearCandidateSelection">清空</button>
            </div>
          </div>

          <label
            v-for="candidate in expandCandidates"
            :key="candidate.text"
            class="expand-row"
            :class="{ checked: selectedCandidateIds.includes(candidate.text) }"
          >
            <input
              type="checkbox"
              :checked="selectedCandidateIds.includes(candidate.text)"
              @change="toggleCandidate(candidate.text)"
            />
            <div>
              <strong>{{ candidate.text }}</strong>
              <span>{{ itemTypeLabel(candidate.itemType) }} · {{ keywordTypeLabel(candidate.keywordType) }} · {{ candidate.intent || '未知意图' }}</span>
            </div>
          </label>

          <button
            class="primary-btn"
            type="button"
            :disabled="selectedCandidateIds.length === 0 || importingCandidates"
            @click="handleImportCandidates"
          >
            {{ importingCandidates ? '导入中...' : `导入 ${selectedCandidateIds.length} 条到我的库` }}
          </button>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  createKeywordQuestionItem,
  deleteKeywordQuestionItem,
  dismissKeywordOnboarding,
  expandKeywords,
  getKeywordOnboarding,
  getKeywordQuestionItems,
  getKeywordQuestionSummary,
  getKeywordTemplateIndustries,
  getKeywordTemplates,
  importKeywordQuestionsCsv,
  importKeywordTemplates,
  updateKeywordQuestionItem,
  type KeywordExpandCandidate,
  type KeywordOnboardingState,
  type KeywordQuestionItem,
  type KeywordQuestionItemRequest,
  type KeywordQuestionSummary,
  type KeywordQuestionTemplate,
  type KeywordTemplateIndustry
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

const onboardingState = ref<KeywordOnboardingState | null>(null)
const industries = ref<KeywordTemplateIndustry[]>([])
const templates = ref<KeywordQuestionTemplate[]>([])
const templatePanelOpen = ref(false)
const templateLoading = ref(false)
const importingTemplates = ref(false)
const onboardingSaving = ref(false)
const templateError = ref('')
const templateNotice = ref('')
const selectedIndustryCode = ref('')
const selectedSubIndustryCode = ref('')
const selectedTargetAudience = ref('')
const selectedTemplateIds = ref<string[]>([])

const csvDialogVisible = ref(false)
const csvInputRef = ref<HTMLInputElement | null>(null)
const csvFile = ref<File | null>(null)
const csvUploading = ref(false)
const csvError = ref('')
const csvNotice = ref('')
const csvDragging = ref(false)

const expandDialogVisible = ref(false)
const expanding = ref(false)
const expandError = ref('')
const expandCandidates = ref<KeywordExpandCandidate[]>([])
const selectedCandidateIds = ref<string[]>([])
const importingCandidates = ref(false)
const expandForm = reactive({
  seedKeywords: '',
  count: 20,
  tone: 'professional'
})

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
  await Promise.all([loadSummary(), loadItems(), loadOnboarding(), loadTemplateIndustries()])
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


const showTemplatePanel = computed(() => {
  if (templatePanelOpen.value) return true
  return Boolean(onboardingState.value?.shouldShowGuide) && items.value.length === 0 && !loading.value
})

const industryOptions = computed(() => {
  const map = new Map<string, { industryCode: string; industryName: string; subCount: number; templateCount: number }>()
  for (const row of industries.value) {
    const current = map.get(row.industryCode)
    const count = Number(row.templateCount || 0)
    if (current) {
      current.subCount += 1
      current.templateCount += count
    } else {
      map.set(row.industryCode, {
        industryCode: row.industryCode,
        industryName: row.industryName,
        subCount: 1,
        templateCount: count
      })
    }
  }
  return Array.from(map.values())
})

const subIndustryOptions = computed(() => {
  const map = new Map<string, { subIndustryCode: string; subIndustryName: string; templateCount: number }>()
  for (const row of industries.value.filter(item => item.industryCode === selectedIndustryCode.value)) {
    const current = map.get(row.subIndustryCode)
    const count = Number(row.templateCount || 0)
    if (current) {
      current.templateCount += count
    } else {
      map.set(row.subIndustryCode, {
        subIndustryCode: row.subIndustryCode,
        subIndustryName: row.subIndustryName,
        templateCount: count
      })
    }
  }
  return Array.from(map.values())
})

const audienceOptions = computed(() => {
  const set = new Set<string>()
  for (const row of industries.value) {
    if (
      row.industryCode === selectedIndustryCode.value &&
      row.subIndustryCode === selectedSubIndustryCode.value &&
      row.targetAudience
    ) {
      set.add(row.targetAudience)
    }
  }
  return Array.from(set)
})

const groupedTemplates = computed(() => {
  const groups: Record<string, { key: string; title: string; items: KeywordQuestionTemplate[] }> = {}

  for (const tpl of templates.value) {
    const key = tpl.itemType === 'keyword' ? `keyword:${tpl.keywordType || 'other'}` : `question:${tpl.questionType || 'other'}`
    if (!groups[key]) {
      groups[key] = {
        key,
        title: templateGroupTitle(tpl),
        items: []
      }
    }
    groups[key].items.push(tpl)
  }

  return Object.values(groups)
})

async function loadOnboarding() {
  try {
    onboardingState.value = await getKeywordOnboarding()
  } catch {
    onboardingState.value = null
  }
}

async function loadTemplateIndustries() {
  try {
    industries.value = await getKeywordTemplateIndustries()
  } catch {
    industries.value = []
  }
}

function openTemplateGuide() {
  templatePanelOpen.value = true
  templateNotice.value = ''
  templateError.value = ''
  if (industries.value.length === 0) {
    loadTemplateIndustries()
  }
}

function closeTemplateGuide() {
  templatePanelOpen.value = false
  templateNotice.value = ''
  templateError.value = ''
}

async function handleDismissGuide() {
  onboardingSaving.value = true
  templateError.value = ''
  try {
    onboardingState.value = await dismissKeywordOnboarding()
    templatePanelOpen.value = false
  } catch (error: any) {
    templateError.value = error?.message || '暂时无法关闭引导'
  } finally {
    onboardingSaving.value = false
  }
}

function selectIndustry(code: string) {
  selectedIndustryCode.value = code
  selectedSubIndustryCode.value = ''
  selectedTargetAudience.value = ''
  templates.value = []
  selectedTemplateIds.value = []
  templateNotice.value = ''
  templateError.value = ''
}

function selectSubIndustry(code: string) {
  selectedSubIndustryCode.value = code
  selectedTargetAudience.value = ''
  templates.value = []
  selectedTemplateIds.value = []
  templateNotice.value = ''
  templateError.value = ''
}

async function selectAudience(audience: string) {
  selectedTargetAudience.value = audience
  selectedTemplateIds.value = []
  templateNotice.value = ''
  await loadTemplates()
}

async function loadTemplates() {
  if (!selectedIndustryCode.value || !selectedSubIndustryCode.value || !selectedTargetAudience.value) {
    templates.value = []
    return
  }

  templateLoading.value = true
  templateError.value = ''

  try {
    templates.value = await getKeywordTemplates({
      industryCode: selectedIndustryCode.value,
      subIndustryCode: selectedSubIndustryCode.value,
      targetAudience: selectedTargetAudience.value
    })
    selectedTemplateIds.value = templates.value
      .filter(item => item.priority === 1 || item.useForDiagnosis)
      .map(item => item.id)
  } catch (error: any) {
    templates.value = []
    templateError.value = error?.message || '加载行业模板失败'
  } finally {
    templateLoading.value = false
  }
}

function toggleTemplate(id: string) {
  if (selectedTemplateIds.value.includes(id)) {
    selectedTemplateIds.value = selectedTemplateIds.value.filter(item => item !== id)
  } else {
    selectedTemplateIds.value = [...selectedTemplateIds.value, id]
  }
}

function selectAllTemplates() {
  selectedTemplateIds.value = templates.value.map(item => item.id)
}

function clearTemplateSelection() {
  selectedTemplateIds.value = []
}

async function handleImportTemplates() {
  if (selectedTemplateIds.value.length === 0) {
    templateError.value = '请至少选择一条关键词或问题'
    return
  }

  importingTemplates.value = true
  templateError.value = ''
  templateNotice.value = ''

  try {
    const result = await importKeywordTemplates({
      industryCode: selectedIndustryCode.value,
      subIndustryCode: selectedSubIndustryCode.value,
      targetAudience: selectedTargetAudience.value,
      templateIds: selectedTemplateIds.value,
      useForGeneration: true,
      useForDiagnosis: true,
      useForRecheck: true
    })

    templateNotice.value = `已导入 ${result.importedCount} 条，自动跳过 ${result.skippedDuplicateCount} 条重复资产。`
    templatePanelOpen.value = false
    selectedTemplateIds.value = []
    templates.value = []
    await loadAll()
  } catch (error: any) {
    templateError.value = error?.message || '导入失败'
  } finally {
    importingTemplates.value = false
  }
}

function openCsvImport() {
  csvDialogVisible.value = true
  csvFile.value = null
  csvError.value = ''
  csvNotice.value = ''
  csvDragging.value = false
}

function closeCsvImport() {
  csvDialogVisible.value = false
  csvFile.value = null
  csvError.value = ''
  csvNotice.value = ''
  csvDragging.value = false
}

function setCsvInputRef(el: unknown) {
  csvInputRef.value = el as HTMLInputElement | null
}

function triggerCsvInput() {
  csvInputRef.value?.click()
}

function handleCsvFileChange(event: Event) {
  const target = event.target as HTMLInputElement
  const file = target.files?.[0]
  if (file) {
    csvFile.value = file
    csvError.value = ''
    csvNotice.value = ''
  }
}

function handleCsvDrop(event: DragEvent) {
  csvDragging.value = false
  const file = event.dataTransfer?.files?.[0]
  if (file) {
    csvFile.value = file
    csvError.value = ''
    csvNotice.value = ''
  }
}

function formatFileSize(size?: number) {
  if (size === undefined || size === null) return '-'
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / (1024 * 1024)).toFixed(1)} MB`
}

async function handleCsvUpload() {
  if (!csvFile.value) return

  csvUploading.value = true
  csvError.value = ''
  csvNotice.value = ''

  try {
    const result = await importKeywordQuestionsCsv(csvFile.value)
    csvNotice.value = `导入完成：成功 ${result.importedCount} 条，跳过重复 ${result.skippedDuplicateCount} 条，共 ${result.totalRows} 行`
    csvFile.value = null
    if (csvInputRef.value) {
      csvInputRef.value.value = ''
    }
    await loadAll()
  } catch (error: any) {
    csvError.value = error?.message || 'CSV 导入失败，请检查文件格式或稍后重试'
  } finally {
    csvUploading.value = false
  }
}

function downloadCsvTemplate() {
  const header = 'text,itemType,keywordType,intent,clusterName,scenario,priority\n'
  const sample = '"GEO优化是什么","question","question","概念了解","GEO基础","GEO内容创作",1\n'
  const blob = new Blob([header + sample], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = '关键词问题导入模板.csv'
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
}

function openExpandDialog() {
  expandDialogVisible.value = true
  expandError.value = ''
  expandCandidates.value = []
  selectedCandidateIds.value = []
}

function closeExpandDialog() {
  expandDialogVisible.value = false
  expandError.value = ''
  expandCandidates.value = []
  selectedCandidateIds.value = []
}

function parseSeedKeywords() {
  return expandForm.seedKeywords
    .split(/[,，]/)
    .map(item => item.trim())
    .filter(Boolean)
}

async function handleExpand() {
  const seeds = parseSeedKeywords()
  if (seeds.length === 0) {
    expandError.value = '请输入至少一个种子关键词'
    return
  }

  expanding.value = true
  expandError.value = ''
  expandCandidates.value = []
  selectedCandidateIds.value = []

  try {
    const result = await expandKeywords({
      seedKeywords: seeds,
      count: expandForm.count,
      tone: expandForm.tone
    })
    expandCandidates.value = result || []
  } catch (error: any) {
    expandError.value = error?.message || '扩词失败，请稍后重试'
  } finally {
    expanding.value = false
  }
}

function toggleCandidate(text: string) {
  if (selectedCandidateIds.value.includes(text)) {
    selectedCandidateIds.value = selectedCandidateIds.value.filter(item => item !== text)
  } else {
    selectedCandidateIds.value = [...selectedCandidateIds.value, text]
  }
}

function selectAllCandidates() {
  selectedCandidateIds.value = expandCandidates.value.map(item => item.text)
}

function clearCandidateSelection() {
  selectedCandidateIds.value = []
}

async function handleImportCandidates() {
  if (selectedCandidateIds.value.length === 0) return

  importingCandidates.value = true
  expandError.value = ''

  try {
    const selected = expandCandidates.value.filter(item => selectedCandidateIds.value.includes(item.text))
    for (const candidate of selected) {
      await createKeywordQuestionItem({
        itemType: candidate.itemType || 'keyword',
        keywordType: candidate.keywordType || 'long_tail',
        text: candidate.text,
        intent: candidate.intent,
        clusterName: candidate.clusterName,
        scenario: candidate.scenario || 'GEO内容创作',
        priority: candidate.priority || 3,
        status: 'active',
        sourceType: 'ai_expand'
      })
    }
    selectedCandidateIds.value = []
    expandCandidates.value = []
    expandDialogVisible.value = false
    await loadAll()
  } catch (error: any) {
    expandError.value = error?.message || '导入候选词失败'
  } finally {
    importingCandidates.value = false
  }
}

function templateGroupTitle(tpl: KeywordQuestionTemplate) {
  if (tpl.itemType === 'keyword') {
    return keywordTypeLabel(tpl.keywordType || undefined)
  }
  return questionTypeLabel(tpl.questionType || undefined)
}

function questionTypeLabel(value?: string | null) {
  const map: Record<string, string> = {
    brand_awareness: '品牌认知问题',
    recommendation: '行业推荐问题',
    solution: '需求解决问题',
    pain_point: '痛点问题',
    comparison: '对比问题',
    decision: '采购决策问题',
    faq: 'FAQ 问题'
  }
  return map[value || ''] || value || '用户问题'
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


.template-guide {
  border: 1px solid #e5e7eb;
  border-radius: 20px;
  background: linear-gradient(180deg, #ffffff 0%, #f8fafc 100%);
  padding: 22px;
}

.guide-hero {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  padding: 22px;
  border-radius: 18px;
  background: #111827;
  color: #ffffff;
}

.guide-hero p {
  margin-top: 10px;
  max-width: 860px;
  color: #d1d5db;
  line-height: 1.75;
}

.guide-hero .eyebrow {
  color: #c7d2fe;
}

.guide-hero-actions {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.guide-steps {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin: 18px 0;
}

.guide-steps span {
  padding: 9px 12px;
  border-radius: 999px;
  background: #f1f5f9;
  color: #64748b;
  font-size: 13px;
  font-weight: 800;
}

.guide-steps span.active {
  background: #dcfce7;
  color: #166534;
}

.guide-section {
  margin-top: 18px;
  padding: 18px;
  border: 1px solid #e5e7eb;
  border-radius: 18px;
  background: #ffffff;
}

.section-head {
  margin-bottom: 14px;
}

.section-head.split {
  display: flex;
  justify-content: space-between;
  gap: 16px;
}

.section-head h3 {
  font-size: 18px;
}

.section-head p {
  margin-top: 6px;
  color: #64748b;
  line-height: 1.6;
}

.option-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(180px, 1fr));
  gap: 12px;
}

.option-grid.compact {
  grid-template-columns: repeat(4, minmax(150px, 1fr));
}

.option-grid button,
.audience-list button {
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  background: #f8fafc;
  padding: 14px;
  text-align: left;
  cursor: pointer;
}

.option-grid button strong {
  display: block;
  color: #0f172a;
  font-size: 15px;
}

.option-grid button span {
  display: block;
  margin-top: 7px;
  color: #64748b;
  font-size: 13px;
}

.option-grid button.selected,
.audience-list button.selected {
  border-color: #111827;
  background: #eef2ff;
}

.audience-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.audience-list button {
  width: auto;
  font-weight: 800;
  color: #334155;
}

.template-tools {
  display: flex;
  gap: 10px;
}

.template-groups {
  display: grid;
  gap: 14px;
}

.template-group {
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  overflow: hidden;
  background: #ffffff;
}

.template-group-title {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 14px;
  background: #f8fafc;
  color: #334155;
}

.template-row {
  display: grid;
  grid-template-columns: auto 1fr;
  gap: 12px;
  padding: 14px;
  border-top: 1px solid #eef2f7;
  cursor: pointer;
}

.template-row.checked {
  background: #f8fafc;
}

.template-row input {
  width: auto;
  margin-top: 4px;
}

.template-row h4 {
  margin: 0;
  color: #0f172a;
  font-size: 15px;
  line-height: 1.5;
}

.template-row p {
  margin-top: 6px;
  color: #64748b;
  font-size: 13px;
}

.usage-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}

.usage-tags span {
  padding: 5px 8px;
  border-radius: 999px;
  background: #ecfdf5;
  color: #047857;
  font-size: 12px;
  font-weight: 800;
}

.guide-confirm {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  align-items: center;
  margin-top: 18px;
  padding: 18px;
  border-radius: 18px;
  background: #fefce8;
  border: 1px solid #fde68a;
}

.guide-confirm p {
  margin-top: 6px;
  color: #854d0e;
  line-height: 1.6;
}

.guide-error,
.guide-notice {
  margin-top: 14px;
  padding: 12px 14px;
  border-radius: 14px;
  font-weight: 800;
}

.guide-error {
  background: #fef2f2;
  color: #b91c1c;
}

.guide-notice {
  background: #ecfdf5;
  color: #047857;
}

.empty-guide h3 {
  margin-bottom: 8px;
  font-size: 18px;
}

.empty-guide p {
  margin-bottom: 16px;
  color: #64748b;
}

.empty-guide div {
  display: flex;
  justify-content: center;
  gap: 12px;
}

@media (max-width: 1100px) {
  .hero-card,
  .card-head {
    flex-direction: column;
  }

  .stats-grid,
  .filters,
  .item-grid,
  .form-grid,
  .option-grid,
  .option-grid.compact {
    grid-template-columns: 1fr;
  }

  .guide-hero,
  .guide-confirm,
  .section-head.split {
    flex-direction: column;
  }
}

/* ===== CSV / Expand dialog ===== */
.csv-dialog {
  width: min(560px, 88vw);
}

.csv-template {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin: 12px 0 6px;
  padding: 12px 14px;
  border-radius: 12px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
}

.csv-template p {
  margin: 0;
  font-size: 13px;
  color: #475569;
  line-height: 1.6;
}

.upload-dropzone {
  margin: 14px 0;
  padding: 32px;
  border: 2px dashed #d1d5db;
  border-radius: 18px;
  background: #f9fafb;
  cursor: pointer;
  transition: all 0.2s ease;
  text-align: center;
}

.upload-dropzone.active {
  border-color: #2563eb;
  background: #eff6ff;
}

.upload-file strong,
.upload-placeholder strong {
  display: block;
  font-size: 16px;
  color: #111827;
}

.upload-file span,
.upload-placeholder span {
  display: block;
  margin-top: 8px;
  font-size: 13px;
  color: #6b7280;
}

.upload-error {
  margin-bottom: 14px;
  padding: 10px 12px;
  border-radius: 12px;
  background: #fef2f2;
  border: 1px solid #fecaca;
  color: #dc2626;
  font-weight: 800;
  font-size: 13px;
}

.upload-success {
  margin-bottom: 14px;
  padding: 10px 12px;
  border-radius: 12px;
  background: #ecfdf5;
  border: 1px solid #a7f3d0;
  color: #047857;
  font-weight: 800;
  font-size: 13px;
}

.expand-dialog {
  width: min(640px, 88vw);
}

.expand-results {
  margin-top: 20px;
  padding-top: 20px;
  border-top: 1px solid #e5e7eb;
}

.expand-results-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.expand-results-head > div {
  display: flex;
  gap: 8px;
}

.expand-row {
  display: grid;
  grid-template-columns: auto 1fr;
  gap: 12px;
  padding: 12px;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  margin-bottom: 10px;
  cursor: pointer;
  background: #ffffff;
}

.expand-row.checked {
  background: #f0fdf4;
  border-color: #86efac;
}

.expand-row input {
  width: auto;
  margin-top: 4px;
}

.expand-row strong {
  display: block;
  font-size: 15px;
  color: #111827;
}

.expand-row span {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  color: #64748b;
}

</style>
