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

export interface RecommendationPowerComponent {
  key: string
  label: string
  value: number
  weight: number
  contribution: number
  status: 'strong' | 'healthy' | 'opportunity' | 'priority'
  explanation: string
}

export interface RecommendationPower {
  available: boolean
  score: number
  level: 'leading' | 'growing' | 'emerging' | 'starting' | 'not_available'
  sampleSize: number
  formulaVersion: string
  components: RecommendationPowerComponent[]
  summary: string
  calculatedAt: string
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

export interface PeriodMetrics {
  visibilityScore: number
  mentionRate: number
  ownedCitationRate: number
  aiSessions: number
  conversions: number
  revenue: number
  responseSamples: number
}

export interface MetricDelta {
  key: string
  label: string
  baseline: number
  current: number
  delta: number
  deltaPercent: number
  unit: string
  direction: 'up' | 'down' | 'flat'
}

export interface ImpactProof {
  days: number
  baseline: PeriodMetrics
  current: PeriodMetrics
  deltas: MetricDelta[]
  confidenceScore: number
  confidenceLevel: 'high' | 'medium' | 'low'
  notes: string[]
}

export interface EvidenceSample {
  responseId: number
  runId: number
  question: string
  provider: string
  model: string
  brandMentioned: boolean
  visibilityScore: number
  sourceCount: number
  primarySource: string
  answerExcerpt: string
  collectedAt: string
  reportUrl: string
}

export interface EvidenceTrail {
  totalResponses: number
  traceableResponses: number
  traceableRate: number
  samples: EvidenceSample[]
}

export interface GrowthExperiment {
  id: number
  name: string
  hypothesis: string
  targetMetric: string
  targetValue: number | null
  durationDays: number
  investmentCost: number
  relatedArticleId: number | null
  status: 'draft' | 'running' | 'completed' | 'cancelled'
  baseline: PeriodMetrics | null
  result: PeriodMetrics | null
  resultLift: number | null
  resultSummary: string
  startedAt: string | null
  completedAt: string | null
  createdAt: string
}

export interface GrowthExperimentPayload {
  name: string
  hypothesis: string
  targetMetric: string
  targetValue?: number
  durationDays: number
  investmentCost?: number
  relatedArticleId?: number
}

export interface CapabilityStatus {
  key: string
  label: string
  description: string
  ready: boolean
  records: number
  actionLabel: string
  actionUrl: string
}

export interface GrowthStackHealth {
  readyCapabilities: number
  totalCapabilities: number
  percent: number
  capabilities: CapabilityStatus[]
}

export interface PromptTrendItem {
  question: string
  intent: string
  currentSamples: number
  previousSamples: number
  sampleGrowth: number
  currentMentionRate: number
  previousMentionRate: number
  mentionChange: number
  averageVisibility: number
  providerCount: number
  opportunityScore: number
  trend: 'rising' | 'stable' | 'declining'
  recommendedAction: string
}

export interface UrlCitationItem {
  url: string
  domain: string
  owned: boolean
  currentCitations: number
  previousCitations: number
  citationDelta: number
  citationGrowth: number
  answerCount: number
  providerCount: number
  botVisits: number
  aiSessions: number
  conversions: number
  revenue: number
  questions: string[]
  providers: string[]
  status: 'growing' | 'declining' | 'lost' | 'stable'
  recommendedAction: string
}

export interface PredictionCheck {
  key: string
  label: string
  passed: boolean
  score: number
  maxScore: number
  evidence: string
  recommendation: string
}

export interface CitationPrediction {
  score: number
  estimatedCitationProbability: number
  level: 'high' | 'medium' | 'low'
  methodology: string
  checks: PredictionCheck[]
  recommendations: string[]
  matchedPrompts: string[]
}

export interface CitationPredictionPayload {
  articleId?: number
  title?: string
  summary?: string
  content?: string
  hasSchema?: boolean
  keywords?: string[]
}

export interface AgentDeliveryStatus {
  tenantId: number
  publishedArticles: number
  llmsTxtUrl: string
  manifestUrl: string
  articles: Array<{ id: number; title: string; canonicalUrl: string; htmlUrl: string; markdownUrl: string; updatedAt: string }>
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
  recommendationPower: RecommendationPower
  onboarding: OnboardingProgress
  trust: TrustSummary
  actions: GrowthAction[]
  promptOpportunities: PromptOpportunity[]
  citations: CitationIntelligence
  attribution: AttributionSummary
  impactProof: ImpactProof
  evidenceTrail: EvidenceTrail
  growthStack: GrowthStackHealth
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

export async function getGrowthExperiments() {
  const response = await request.get<ApiResponse<GrowthExperiment[]>>('/growth/experiments')
  return response.data.data
}

export async function createGrowthExperiment(payload: GrowthExperimentPayload) {
  const response = await request.post<ApiResponse<GrowthExperiment>>('/growth/experiments', payload)
  return response.data.data
}

export async function startGrowthExperiment(id: number) {
  const response = await request.post<ApiResponse<GrowthExperiment>>(`/growth/experiments/${id}/start`)
  return response.data.data
}

export async function completeGrowthExperiment(id: number) {
  const response = await request.post<ApiResponse<GrowthExperiment>>(`/growth/experiments/${id}/complete`)
  return response.data.data
}

export async function cancelGrowthExperiment(id: number) {
  const response = await request.post<ApiResponse<GrowthExperiment>>(`/growth/experiments/${id}/cancel`)
  return response.data.data
}

export async function getPromptTrends(days = 30, limit = 30) {
  const response = await request.get<ApiResponse<PromptTrendItem[]>>('/growth/prompt-trends', { params: { days, limit } })
  return response.data.data
}

export async function getUrlCitations(days = 30, limit = 50) {
  const response = await request.get<ApiResponse<UrlCitationItem[]>>('/growth/url-citations', { params: { days, limit } })
  return response.data.data
}

/** 下载客户成功中心周报/月报 PDF（blob） */
export async function downloadCustomerSuccessReport(period: 'weekly' | 'monthly') {
  const response = await request.get<Blob>('/report/customer-success', {
    params: { period },
    responseType: 'blob'
  })
  return response.data
}

export async function predictCitation(payload: CitationPredictionPayload) {
  const response = await request.post<ApiResponse<CitationPrediction>>('/growth/citation-prediction', payload)
  return response.data.data
}

export async function getAgentDeliveryStatus() {
  const response = await request.get<ApiResponse<AgentDeliveryStatus>>('/growth/agent-delivery')
  return response.data.data
}
