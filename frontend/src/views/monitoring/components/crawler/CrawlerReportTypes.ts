export interface CrawlerReportSummary {
  taskId: number
  taskName: string
  brandName: string
  brandDomain: string | null
  totalQuestions: number
  totalUniqueQuestions?: number
  totalEngineQueries?: number
  nationalBrandRate: number
  nationalBrandMentionCount: number
  geoScore: number
  localBrandRate?: number
  recommendRate?: number
  scoreBreakdown?: Record<string, number>
  engineStats?: Record<string, EngineStat> | Record<string, any>
  totalProviders?: number
  providers?: string[]
  categoryScores?: Record<string, CategoryScore>
  categoryQuestionCounts?: Record<string, number>
  categoryMentionCounts?: Record<string, number>
  competitorCounts?: CompetitorCount[]
  providerNames?: string[]
  questionResults?: QuestionResult[]
  riskDiagnoses?: RiskDiagnosis[]
  optimizationActions?: OptimizationAction[]
  coreConclusion?: string
  domainCitations?: DomainCitation[]
  [key: string]: any
  createdAt: string
  completedAt?: string | null
  status?: string
}

export interface DomainCitation {
  domain: string
  domainLabel?: string
  citations?: number
  count?: number
  share?: number
  rank?: number
  [key: string]: any
}

export interface EngineStat {
  provider: string
  brandMentioned: boolean
  rank?: number | null
  recommendRate?: number
  [key: string]: any
}

export interface RiskDiagnosis {
  id: string | number
  title: string
  description: string
  severity?: string
}

export interface CategoryScore {
  category: string
  score: number
  questionCount: number
  mentionCount: number
  level?: string
  [key: string]: any
}

export interface CompetitorCount {
  name: string
  competitorName?: string
  count: number
  rank?: string | number
}

export interface OptimizationAction {
  id: string | number
  title: string
  description: string
  actionDesc?: string
  actionTitle?: string
  priority: 'high' | 'medium' | 'low'
  status?: string
}

export interface QuestionResult {
  id: string | number
  question: string
  category?: string
  categoryLabel?: string
  mentionCount?: number
  sentiment?: 'POSITIVE' | 'NEUTRAL' | 'NEGATIVE' | 'positive' | 'neutral' | 'negative' | string
  sentimentType?: 'POSITIVE' | 'NEUTRAL' | 'NEGATIVE' | 'positive' | 'neutral' | 'negative' | string
  brandMentioned: boolean
  brandRank?: number | null
  brandContext?: string | null
  competitorsMentioned: CompetitorMention[]
  individualScore?: number
  answerPreview?: string
  isCoreRecommendation?: boolean
  engineResults?: EngineResult[]
}

export interface CompetitorMention {
  name: string
  rank?: number | null
}

export interface EngineResult {
  provider: string
  answer: string
  brandMentioned: boolean
  brandRank?: number | null
  brandContext?: string | null
  citations?: string[]
}
