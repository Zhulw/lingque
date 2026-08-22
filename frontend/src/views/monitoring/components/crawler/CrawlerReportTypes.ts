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
  totalProviders?: number
  providers?: string[]
  createdAt: string
  completedAt?: string | null
  status?: string
}

export interface CategoryScore {
  category: string
  score: number
  questionCount: number
  mentionCount: number
}

export interface CompetitorCount {
  name: string
  count: number
}

export interface OptimizationAction {
  id: string | number
  title: string
  description: string
  priority: 'high' | 'medium' | 'low'
  status?: string
}

export interface QuestionResult {
  id: string | number
  question: string
  category?: string
  brandMentioned: boolean
  brandRank?: number | null
  brandContext?: string | null
  competitorsMentioned: CompetitorMention[]
  sentiment?: 'positive' | 'neutral' | 'negative'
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
