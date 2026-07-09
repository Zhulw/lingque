export type HeroModeKey = 'diagnosis' | 'content' | 'recheck'

export interface HeroMode {
  key: HeroModeKey
  label: string
  title: string
  description: string
  geoScore: number
  mentionRate: number
  recommendationRate: number
  contentGaps: number
  lineData: number[]
  shareData: Array<{
    name: string
    value: number
  }>
}

export const heroModes: HeroMode[] = [
  {
    key: 'diagnosis',
    label: 'AI 诊断',
    title: '发现品牌在 AI 回答中的缺席问题',
    description: '扫描主流 AI 回答中的品牌提及、竞品压制和内容缺口。',
    geoScore: 46,
    mentionRate: 31,
    recommendationRate: 18,
    contentGaps: 7,
    lineData: [22, 26, 24, 31, 29, 34],
    shareData: [
      { name: '你的品牌', value: 18 },
      { name: '竞品 A', value: 34 },
      { name: '竞品 B', value: 28 },
      { name: '其他', value: 20 },
    ],
  },
  {
    key: 'content',
    label: '内容优化',
    title: '补齐知识库与可引用内容资产',
    description: '围绕问题词、FAQ、产品知识和案例内容生成可被 AI 引用的资产。',
    geoScore: 62,
    mentionRate: 52,
    recommendationRate: 34,
    contentGaps: 3,
    lineData: [31, 36, 42, 48, 52, 57],
    shareData: [
      { name: '你的品牌', value: 31 },
      { name: '竞品 A', value: 27 },
      { name: '竞品 B', value: 22 },
      { name: '其他', value: 20 },
    ],
  },
  {
    key: 'recheck',
    label: '发布回测',
    title: '追踪优化后是否被 AI 提及和推荐',
    description: '通过发布和回测验证品牌提及率、推荐顺位和竞品压制变化。',
    geoScore: 78,
    mentionRate: 69,
    recommendationRate: 51,
    contentGaps: 1,
    lineData: [52, 56, 61, 65, 69, 74],
    shareData: [
      { name: '你的品牌', value: 44 },
      { name: '竞品 A', value: 23 },
      { name: '竞品 B', value: 17 },
      { name: '其他', value: 16 },
    ],
  },
]