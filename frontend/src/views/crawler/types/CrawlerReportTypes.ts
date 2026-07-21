export interface CrawlerReportSummary {
  taskId: number
  taskName: string
  brandName: string
  brandDomain: string
  totalQuestions: number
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
