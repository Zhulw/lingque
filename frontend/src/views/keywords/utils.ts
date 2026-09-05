import type {
  KeywordGroupRequest,
  KeywordGroupTerms,
  KeywordQuestionItem,
  KeywordQuestionItemRequest,
  KeywordQuestionSummary
} from '@/api/keyword'

export interface KeywordFilters {
  keyword: string
  itemType: string
  keywordType: string
  status: string
}

export interface KeywordExpandForm {
  seedKeywords: string
  count: number
  tone: string
}

export const emptySummary: KeywordQuestionSummary = {
  total: 0,
  coreCount: 0,
  longTailCount: 0,
  questionCount: 0,
  clusterCount: 0,
  typeCounts: {},
  topClusters: []
}

export const emptyKeywordGroupTerms: KeywordGroupTerms = {
  region: [],
  modifier: [],
  core: [],
  industry: [],
  question: []
}

export const defaultCombinationRules = ['1234', '134', '234', '12345', '1345']

export const defaultKeywordForm: KeywordQuestionItemRequest = {
  itemType: 'question',
  keywordType: 'question',
  questionType: 'faq',
  text: '',
  intent: '',
  clusterName: '',
  scenario: 'GEO内容创作',
  priority: 3,
  searchVolume: 0,
  competition: 0,
  trend: 0,
  status: 'active',
  sourceType: 'manual',
  useForGeneration: true,
  useForDiagnosis: true,
  useForRecheck: true,
  expectBrandMention: false
}

export const defaultExpandForm: KeywordExpandForm = {
  seedKeywords: '',
  count: 20,
  tone: 'professional'
}

export const keywordTypeOptions = [
  { value: 'core', label: '核心词' },
  { value: 'long_tail', label: '长尾词' },
  { value: 'brand', label: '品牌词' },
  { value: 'product', label: '产品词' },
  { value: 'industry', label: '行业词' },
  { value: 'question', label: '问题词' }
]

export const groupTermOptions: Array<{
  key: keyof KeywordGroupTerms
  label: string
  hint: string
}> = [
  { key: 'region', label: '地区词', hint: '城市、区域或服务范围' },
  { key: 'modifier', label: '修饰词', hint: '靠谱、专业、定制等表达' },
  { key: 'core', label: '核心词', hint: '业务或产品的中心词' },
  { key: 'industry', label: '行业词', hint: '行业场景、品类或应用' },
  { key: 'question', label: '问答词', hint: '用户真实提问或决策问题' }
]

export const combinationRuleOptions = [
  { value: '1234', label: '地区 + 修饰 + 核心 + 行业', kind: '关键词' },
  { value: '134', label: '地区 + 核心 + 行业', kind: '关键词' },
  { value: '234', label: '修饰 + 核心 + 行业', kind: '关键词' },
  { value: '12345', label: '地区 + 修饰 + 核心 + 行业 + 问答', kind: '问题' },
  { value: '1345', label: '地区 + 核心 + 行业 + 问答', kind: '问题' }
]

export const toneOptions = [
  { value: 'professional', label: '专业' },
  { value: 'concise', label: '简洁' },
  { value: 'educational', label: '科普' },
  { value: 'business', label: '商务' }
]

export function createKeywordForm(): KeywordQuestionItemRequest {
  return { ...defaultKeywordForm }
}

export function createKeywordGroupForm(): KeywordGroupRequest {
  return {
    name: '',
    businessType: '',
    coreBusiness: '',
    description: '',
    status: 'draft',
    terms: cloneTerms(emptyKeywordGroupTerms),
    combinationRules: [...defaultCombinationRules]
  }
}

export function createKeywordEditForm(item: KeywordQuestionItem): KeywordQuestionItemRequest {
  return {
    brandProfileId: item.brandProfileId,
    itemType: item.itemType || 'keyword',
    keywordType: item.keywordType || (item.itemType === 'question' ? 'question' : 'core'),
    questionType: item.questionType || (item.itemType === 'question' ? 'faq' : undefined),
    text: item.text || '',
    normalizedText: item.normalizedText || '',
    intent: item.intent || '',
    clusterName: item.clusterName || '',
    scenario: item.scenario || 'GEO内容创作',
    priority: item.priority || 3,
    searchVolume: Number(item.searchVolume || 0),
    competition: Number(item.competition || 0),
    trend: Number(item.trend || 0),
    status: item.status || 'active',
    sourceType: item.sourceType || 'manual',
    useForGeneration: item.useForGeneration ?? true,
    useForDiagnosis: item.useForDiagnosis ?? true,
    useForRecheck: item.useForRecheck ?? true,
    expectBrandMention: item.expectBrandMention ?? false,
    sourceTemplateId: item.sourceTemplateId,
    remark: item.remark
  }
}

export function itemTypeLabel(value: string) {
  const map: Record<string, string> = {
    keyword: '关键词',
    question: '用户问题'
  }
  return map[value] || value
}

export function keywordTypeLabel(value?: string | null) {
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

export function questionTypeLabel(value?: string | null) {
  const map: Record<string, string> = {
    brand_awareness: '品牌认知',
    recommendation: '行业推荐',
    solution: '需求解决',
    pain_point: '痛点问题',
    comparison: '对比问题',
    decision: '采购决策',
    faq: '常见问题'
  }
  return map[value || ''] || value || '用户问题'
}

export function groupStatusLabel(value?: string | null) {
  const map: Record<string, string> = {
    draft: '草稿',
    active: '启用',
    inactive: '停用'
  }
  return map[value || ''] || value || '-'
}

export function formatNumber(value?: number | null) {
  if (value === undefined || value === null) return '-'
  return Number(value).toFixed(2)
}

export function formatTrend(value?: number | null) {
  if (value === undefined || value === null) return '-'
  const num = Number(value)
  if (Number.isNaN(num)) return '-'
  return `${num >= 0 ? '↑' : '↓'} ${Math.abs(num).toFixed(1)}%`
}

export function formatFileSize(size?: number) {
  if (size === undefined || size === null) return '-'
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / (1024 * 1024)).toFixed(1)} MB`
}

export function parseSeedKeywords(value: string) {
  return value
    .split(/[,，\n]/)
    .map((item) => item.trim())
    .filter(Boolean)
}

export function parseTermLines(value: string) {
  return value
    .split(/[,，\n]/)
    .map((item) => item.trim())
    .filter(Boolean)
}

export function termsToText(values?: string[]) {
  return (values || []).join('\n')
}

export function cloneTerms(terms: KeywordGroupTerms): KeywordGroupTerms {
  return {
    region: [...(terms.region || [])],
    modifier: [...(terms.modifier || [])],
    core: [...(terms.core || [])],
    industry: [...(terms.industry || [])],
    question: [...(terms.question || [])]
  }
}
