export interface CrawlerReportSummary {
  taskId: number
  taskName: string
  brandName: string
  brandDomain: string
  totalQuestions: number
  totalUniqueQuestions?: number
  totalEngineQueries?: number
  geoScore: number
  nationalBrandMentionCount: number
  nationalBrandRate: number
  localBrandMentionCount: number
  localBrandRate: number
  recommendedCount: number
  recommendRate: number
  coreConclusion: string
  categoryScores: Record<string, CategoryScore>
  competitorCounts: CompetitorCount[]
  riskDiagnoses: string[]
  optimizationActions: OptimizationAction[]
  createdAt: string
  providerNames: string[]
  categoryQuestionCounts: Record<string, number>
  categoryMentionCounts: Record<string, number>
  questionResults: QuestionResult[]
  scoreBreakdown: ScoreBreakdown | null
  engineStats?: EngineStat[]
  domainCitations?: DomainCitation[]
}

export interface EngineStat {
  engineCode: string
  engineName: string
  totalQueries: number
  mentionCount: number
  mentionRate: number
  recommendedCount: number
  recommendRate: number
}

export interface DomainCitation {
  domain: string
  domainLabel: string
  count: number
  share: number
}

export interface CategoryScore {
  category: string
  score: number
  level: string
}

export interface CompetitorCount {
  competitorName: string
  count: number
  rank: string
}

export interface OptimizationAction {
  priority: number
  actionTitle: string
  actionDesc: string
}

export interface QuestionResult {
  question: string
  category: string
  categoryLabel: string
  brandMentioned: boolean
  mentionCount: number
  answerLength: number
  answerPreview: string
  status: string
  individualScore: number
  sentimentType?: string
  isCoreRecommendation?: boolean
}

export interface ScoreBreakdown {
  nationalScore: number
  recommendScore: number
  categoryScore: number
  nationalLabel: string
  recommendLabel: string
  categoryLabel: string
}
