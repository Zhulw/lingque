import type {
  KeywordQuestionItem,
  KeywordQuestionItemRequest,
  KeywordQuestionSummary,
  KeywordQuestionTemplate
} from '@/api/knowledge'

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
  total: '0',
  coreCount: '0',
  longTailCount: '0',
  questionCount: '0',
  clusterCount: '0',
  typeCounts: {},
  topClusters: []
}

export const defaultKeywordForm: KeywordQuestionItemRequest = {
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

export const toneOptions = [
  { value: 'professional', label: '专业' },
  { value: 'concise', label: '简洁' },
  { value: 'educational', label: '科普' },
  { value: 'business', label: '商务' }
]

export function createKeywordForm() {
  return { ...defaultKeywordForm }
}

export function createKeywordEditForm(item: KeywordQuestionItem): KeywordQuestionItemRequest {
  return {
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

export function templateGroupTitle(tpl: KeywordQuestionTemplate) {
  if (tpl.itemType === 'keyword') {
    return keywordTypeLabel(tpl.keywordType || undefined)
  }
  return questionTypeLabel(tpl.questionType || undefined)
}

export function formatNumber(value?: number) {
  if (value === undefined || value === null) return '-'
  return Number(value).toFixed(2)
}

export function formatTrend(value?: number) {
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
    .split(/[,，]/)
    .map((item) => item.trim())
    .filter(Boolean)
}
