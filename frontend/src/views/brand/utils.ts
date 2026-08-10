import type { BrandKnowledgeItemRequest, BrandKnowledgeSummary } from '@/api/knowledge'

export interface BrandKnowledgeFilters {
  keyword: string
  category: string
  status: string
}

export interface BrandProfileForm {
  brandName: string
  companyName: string
  logoFileId?: number
  logoUrl: string
  website: string
  industry: string
  mainProducts: string
  targetCustomers: string
  coreAdvantages: string
  competitors: string
  brandTone: string
  forbiddenWords: string
  brandVoice: string
}

export const categoryOptions = [
  { value: 'company', label: '企业与品牌', desc: '公司、品牌、官网、行业定位' },
  { value: 'product', label: '产品与服务', desc: '产品线、服务能力、解决方案' },
  { value: 'case', label: '客户案例', desc: '客户故事、交付成果、应用场景' },
  { value: 'proof', label: '资质与证明', desc: '荣誉、资质、数据、背书' },
  { value: 'faq', label: 'FAQ', desc: '高频问答、售前疑问' },
  { value: 'term', label: '术语', desc: '行业术语、品牌定义' }
]

export const emptySummary: BrandKnowledgeSummary = {
  total: '0',
  companyCount: '0',
  productCount: '0',
  caseCount: '0',
  proofCount: '0',
  faqCount: '0',
  termCount: '0',
  completeness: 0,
  categoryCounts: {}
}

export const defaultProfileForm: BrandProfileForm = {
  brandName: '',
  companyName: '',
  logoFileId: undefined,
  logoUrl: '',
  website: '',
  industry: '',
  mainProducts: '',
  targetCustomers: '',
  coreAdvantages: '',
  competitors: '',
  brandTone: '',
  forbiddenWords: '',
  brandVoice: ''
}

export const defaultKnowledgeForm: BrandKnowledgeItemRequest = {
  category: 'company',
  title: '',
  content: '',
  sourceType: 'manual',
  sourceName: '人工录入',
  sourceUrl: '',
  tags: '',
  confidenceScore: 80,
  status: 'active',
  sortOrder: 0
}

export function getCompletenessText(completeness: number) {
  if (completeness >= 80) return '知识库较完整，可支撑 AI 创文和诊断。'
  if (completeness >= 50) return '知识库已具备基础能力，建议补充 FAQ、案例和资质。'
  return '知识库仍偏薄弱，建议先补充企业、产品和优势信息。'
}

export function categoryLabel(value: string) {
  return categoryOptions.find((item) => item.value === value)?.label || value
}

export function sourceLabel(value: string) {
  const map: Record<string, string> = {
    manual: '人工录入',
    brand_profile: '品牌档案',
    upload: '资料上传',
    website: '官网抓取'
  }
  return map[value] || value
}

export function statusLabel(value: string) {
  return value === 'active' ? '启用' : '停用'
}

export function createKnowledgeForm(category = ''): BrandKnowledgeItemRequest {
  return {
    ...defaultKnowledgeForm,
    category: category || defaultKnowledgeForm.category
  }
}
