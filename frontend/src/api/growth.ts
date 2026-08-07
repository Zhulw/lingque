import request, { type ApiResponse } from './request'

export interface OnboardingStep {
  key: string
  label: string
  description: string
  completed: boolean
  actionUrl: string
}

export interface OnboardingProgress {
  percent: number
  completedSteps: number
  totalSteps: number
  steps: OnboardingStep[]
  nextAction: string
  nextActionUrl: string
}

export interface TrustSummary {
  runId: number | null
  runName: string | null
  status: string
  answerCount: number
  successfulAnswers: number
  failedAnswers: number
  evidenceAnswers: number
  successRate: number
  evidenceCompleteness: number
  crossModelAgreement: number
  confidenceScore: number
  confidenceLevel: 'high' | 'medium' | 'low' | 'not_available'
  methodologyVersion: string
  methodologyNotes: string[]
  collectedAt: string | null
}

export interface GrowthAction {
  id: string
  category: string
  priority: 'high' | 'medium' | 'low'
  title: string
  reason: string
  impact: string
  actionLabel: string
  actionUrl: string
  score: number
}

export interface PromptOpportunity {
  question: string
  intent: string
  answerCount: number
  missingCount: number
  competitorCount: number
  missingRate: number
  averageVisibilityScore: number
  opportunityScore: number
  recommendedAction: string
}

export interface CitationDomain {
  domain: string
  citationCount: number
  answerCount: number
  owned: boolean
  influenceScore: number
  recommendedAction: string
}

export interface ClaimRisk {
  responseId: number
  question: string
  provider: string
  summary: string
  riskType: string
  reason: string
  reportUrl: string
}

export interface CitationIntelligence {
  totalCitations: number
  ownedCitations: number
  externalDomains: number
  ownedShare: number
  influentialDomains: CitationDomain[]
  claimRisks: ClaimRisk[]
}

export interface AttributionPlatform {
  code: string
  sessions: number
  conversions: number
  revenue: number
  conversionRate: number
}

export interface AttributionSummary {
  days: number
  aiSessions: number
  pageviews: number
  conversions: number
  revenue: number
  conversionRate: number
  referralTrackingReady: boolean
  botTrackingReady: boolean
  platforms: AttributionPlatform[]
  setupRecommendations: string[]
}

export interface TechnicalAuditCheck {
  key: string
  label: string
  status: 'passed' | 'warning' | 'failed'
  weight: number
  evidence: string
  recommendation: string
}

export interface TechnicalAuditSummary {
  id: number
  url: string
  score: number
  level: string
  auditedAt: string
}

export interface TechnicalAuditResult extends TechnicalAuditSummary {
  finalUrl: string
  httpStatus: number
  responseTimeMs: number
  checks: TechnicalAuditCheck[]
  priorityFixes: string[]
}

export interface GrowthCommandCenter {
  onboarding: OnboardingProgress
  trust: TrustSummary
  actions: GrowthAction[]
  promptOpportunities: PromptOpportunity[]
  citations: CitationIntelligence
  attribution: AttributionSummary
  latestTechnicalAudit: TechnicalAuditSummary | null
  generatedAt: string
}

export async function getGrowthCommandCenter(days = 30) {
  const response = await request.get<ApiResponse<GrowthCommandCenter>>('/growth/command-center', {
    params: { days }
  })
  return response.data.data
}

export async function runTechnicalGeoAudit(url: string) {
  const response = await request.post<ApiResponse<TechnicalAuditResult>>('/growth/technical-audit', { url })
  return response.data.data
}
