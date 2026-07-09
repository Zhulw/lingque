export type WorkflowPreviewType = 'knowledge' | 'question' | 'content' | 'publish' | 'replay'

export interface WorkflowHeaderMetric {
  value: string
  label: string
}

export interface WorkflowConsoleStatus {
  label: string
  value: string
}

export interface WorkflowPreviewMetric {
  label: string
  value: string
}

export interface WorkflowPreview {
  type: WorkflowPreviewType
  title: string
  caption: string
  items: string[]
  metrics: WorkflowPreviewMetric[]
}

export interface WorkflowStage {
  id: string
  shortTitle: string
  title: string
  description: string
  statusText: string
  actions: string[]
  tags: string[]
  preview: WorkflowPreview
}

export const workflowHeaderMetrics: WorkflowHeaderMetric[] = [
  {
    value: '5',
    label: '闭环运营步骤',
  },
  {
    value: '24h',
    label: '持续资产沉淀',
  },
  {
    value: 'AI',
    label: '回答变化回测',
  },
]

export const workflowConsoleStatus: WorkflowConsoleStatus[] = [
  {
    label: 'Workspace',
    value: '灵雀测试企业',
  },
  {
    label: 'Knowledge',
    value: 'Synced',
  },
  {
    label: 'Replay',
    value: 'Ready',
  },
]

export const workflowStages: WorkflowStage[] = [
  {
    id: '01',
    shortTitle: '建档',
    title: '建立品牌知识库',
    description: '统一沉淀品牌事实、产品能力、案例资质和常见问答，为后续诊断与内容生成提供可信事实源。',
    statusText: '知识库已同步',
    actions: ['上传企业资料', '录入产品服务', '补充 FAQ'],
    tags: ['品牌事实', '知识资产', '统一口径'],
    preview: {
      type: 'knowledge',
      title: 'Knowledge Base',
      caption: '企业资料已结构化同步',
      items: ['企业介绍', '产品服务', '案例资质', 'FAQ 问答'],
      metrics: [
        { label: '资料条目', value: '128' },
        { label: 'FAQ', value: '36' },
        { label: '同步状态', value: 'Ready' },
      ],
    },
  },
  {
    id: '02',
    shortTitle: '诊断',
    title: '发现高价值用户问题',
    description: '围绕行业词、品牌词和真实用户搜索意图，构建高价值问题库，识别内容缺口和竞品信号。',
    statusText: '问题词已发现',
    actions: ['扫描行业词', '识别问题词', '标记内容缺口'],
    tags: ['问题词', '需求洞察', '竞品信号'],
    preview: {
      type: 'question',
      title: 'Question Mining',
      caption: '发现用户真实提问场景',
      items: ['AI 如何推荐 GEO 服务？', '品牌如何提升 AI 提及率？', '竞品为什么被优先推荐？', '官网内容如何被 AI 引用？'],
      metrics: [
        { label: '问题词', value: '86' },
        { label: '高价值问题', value: '24' },
        { label: '内容缺口', value: '18' },
      ],
    },
  },
  {
    id: '03',
    shortTitle: '生产',
    title: '生成并审核可信内容',
    description: '基于品牌知识库和高价值问题生成内容草稿，并通过审核控制事实口径和可引用结构。',
    statusText: '内容生成中',
    actions: ['生成 FAQ', '生成知识页段落', '人工审核确认'],
    tags: ['可信内容', 'FAQ', '人工审核'],
    preview: {
      type: 'content',
      title: 'Content Studio',
      caption: '围绕用户问题生成可信内容',
      items: ['用户问题', 'FAQ 结构', '可引用段落', '知识页草稿'],
      metrics: [
        { label: '草稿内容', value: '12' },
        { label: '待审核', value: '4' },
        { label: '口径一致性', value: '96%' },
      ],
    },
  },
  {
    id: '04',
    shortTitle: '发布',
    title: '发布到品牌知识页面',
    description: '将审核后的内容沉淀到企业可控阵地，形成长期可访问、可引用、可回测的内容资产。',
    statusText: '知识页已发布',
    actions: ['生成知识页', '发布官网页面', '沉淀内容资产'],
    tags: ['官网页面', '内容资产', '长期沉淀'],
    preview: {
      type: 'publish',
      title: 'Publish Center',
      caption: '内容已发布到品牌知识页面',
      items: ['GEO 服务介绍页', 'AI 可见度 FAQ', '行业问题知识页', '案例资质页面'],
      metrics: [
        { label: '已发布页面', value: '+32' },
        { label: '可引用段落', value: '184' },
        { label: '发布状态', value: 'Live' },
      ],
    },
  },
  {
    id: '05',
    shortTitle: '回测',
    title: '回测 AI 回答变化',
    description: '持续观察品牌提及率、推荐顺位和内容缺口变化，将回测结果反向驱动下一轮内容优化。',
    statusText: 'AI 回测中',
    actions: ['重跑诊断', '观察提及率', '回流优化建议'],
    tags: ['AI 回测', '提及率', '持续优化'],
    preview: {
      type: 'replay',
      title: 'AI Answer Replay',
      caption: '发布后品牌可见度持续提升',
      items: ['发布前', '第 1 周', '第 2 周', '回测后'],
      metrics: [
        { label: 'AI 提及率', value: '42% → 68%' },
        { label: '推荐顺位', value: '#5 → #2' },
        { label: '缺口问题', value: '18 → 7' },
      ],
    },
  },
]