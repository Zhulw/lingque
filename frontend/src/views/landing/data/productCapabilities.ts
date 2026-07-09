export type ProductTone = 'teal' | 'purple' | 'gold' | 'green'

export type ProductVisualType = 'knowledge' | 'diagnosis' | 'content' | 'feedback'

export interface ProductCapabilityBack {
  eyebrow: string
  summary: string
  keywords: string[]
  visualType: ProductVisualType
}

export interface ProductCapability {
  id: string
  title: string
  description: string
  tags: string[]
  tone: ProductTone
  icon: string
  back: ProductCapabilityBack
}

export interface ProductMetric {
  value: string
  label: string
}

export const productCapabilities: ProductCapability[] = [
  {
    id: '01',
    title: '品牌知识建档',
    description: '沉淀企业介绍、产品服务、案例资质与 FAQ，形成统一、可信的品牌事实底座。',
    tags: ['品牌事实', '知识资产', '口径统一'],
    tone: 'teal',
    icon: '◇',
    back: {
      eyebrow: 'KNOWLEDGE FOUNDATION',
      summary: '统一品牌事实口径，形成 AI 可读取的可信知识底座。',
      keywords: ['企业信息', '产品结构', 'FAQ 体系'],
      visualType: 'knowledge',
    },
  },
  {
    id: '02',
    title: 'AI 可见度诊断',
    description: '识别品牌在 AI 回答中的提及率、推荐倾向、竞品压制与内容缺口。',
    tags: ['提及率', '推荐率', '竞品信号'],
    tone: 'purple',
    icon: '◎',
    back: {
      eyebrow: 'VISIBILITY DIAGNOSIS',
      summary: '识别品牌曝光位置、推荐倾向与竞品压制，定位 GEO 增长缺口。',
      keywords: ['提及监测', '推荐判断', '内容缺口'],
      visualType: 'diagnosis',
    },
  },
  {
    id: '03',
    title: '可信内容生产',
    description: '基于品牌知识库生成面向用户问题的内容，增强结构化表达与可引用性。',
    tags: ['问题词', 'FAQ', '可引用内容'],
    tone: 'gold',
    icon: '✦',
    back: {
      eyebrow: 'CONTENT GENERATION',
      summary: '围绕真实问题生成结构化内容，提升内容被 AI 理解与引用的概率。',
      keywords: ['问题导向', '结构输出', '引用友好'],
      visualType: 'content',
    },
  },
  {
    id: '04',
    title: '发布与回测闭环',
    description: '将内容沉淀到官网与知识页面，并通过回测持续验证提及与推荐变化。',
    tags: ['官网发布', '回测验证', '持续优化'],
    tone: 'green',
    icon: '↻',
    back: {
      eyebrow: 'PUBLISH & FEEDBACK',
      summary: '让内容沉淀为可检验资产，并通过回测持续推动提及与推荐提升。',
      keywords: ['官网沉淀', '回测验证', '闭环优化'],
      visualType: 'feedback',
    },
  },
]

export const productMetrics: ProductMetric[] = [
  {
    value: '4',
    label: '核心能力模块',
  },
  {
    value: '1',
    label: '完整增长闭环',
  },
  {
    value: 'AI',
    label: '持续回测优化',
  },
]

export const productPath = ['品牌知识库', 'AI 可见度诊断', '可信内容生成', '发布与回测']