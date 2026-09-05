import request from './request'

export interface ReferencedKnowledgeItem {
  id: string
  title: string
  category: string
}

export interface ContentQuality {
  brandConsistencyScore: number
  keywordCoverageScore: number
  structureScore: number
  geoRelevanceScore: number
  riskScore: number
  readabilityScore?: number
  entityCoverageScore?: number
  overallScore: number
  issues: string[]
  suggestions: string[]
}

export interface ContentGenerationRequest {
  provider: string
  scene: string
  contentType: string
  templateId?: string
  sourceType: string
  sourceId?: string
  manualTopic: string
  prompt: string
  targetKeywords: string[]
  targetAudience: string
  forceKnowledgeItems?: boolean
  knowledgeItemIds?: string[]
  searchIntent?: string
  generateSchema?: boolean
  targetRegion?: string
  language?: string
  options: {
    length: string
    tone: string
    structure?: string
    includeSummary: boolean
    includeFaq: boolean
    includeCta: boolean
    avoidCompetitorAttack: boolean
    generateImages?: boolean
    imageCount?: number
  }
}

export interface ContentGenerationResponse {
  recordId: string
  provider: string
  model: string
  scene: string
  contentType: string
  title: string
  summary: string
  content: string
  keywords: string[]
  tags: string[]
  faq: Array<{
    question: string
    answer: string
  }>
  cta: string
  quality: ContentQuality
  tokensUsed: string
  durationMs: string
  schemaJsonLd?: string
  knowledgeUsage?: {
    knowledgeEnhanced: boolean
    contextKnowledgeCount?: number
    evidenceCount?: number
    missingHintCount?: number
    brandKnowledgeCount: number
    keywordQuestionCount: number
    forcedKnowledgeCount?: number
    forceKnowledgeItems?: boolean
    referencedItemIds?: string[]
    referencedItems?: ReferencedKnowledgeItem[]
    totalCount: number
  }
}

export interface ContentGenerationTaskResponse {
  recordId: string
  status: string
  message: string
  result: ContentGenerationResponse | null
  progress?: number | null
  progressStage?: string | null
}

export interface GenerationProgressEvent {
  recordId: string
  stage: string
  percent: number
  status: string
  message: string
}

export interface GeneratedArticleSaveRequest {
  generationRecordId: string
  title?: string
  summary?: string
  content?: string
  contentType?: string
  keywords?: string[]
  tags?: string[]
  status: string
}

export interface GeneratedArticleSaveResponse {
  articleId: string
  generationRecordId: string
  status: string
}

export interface ArticleListItem {
  id: string
  title: string
  status: string
  sourceType?: string
  generationRecordId?: string
  reviewStatus?: string
  publishStatus?: string
  visibilityRecheckStatus?: string
  qualityScore?: number
  createdAt?: string
  tags?: string[]
  keywords?: string[]
  schemaJsonLd?: string
  assigneeId?: string
  assigneeName?: string
  dueDate?: string
}

export interface ContentArticleDetail {
  id: string
  title: string
  summary: string
  content: string
  status: string
  sourceType?: string
  generationRecordId?: string
  reviewStatus?: string
  publishStatus?: string
  visibilityRecheckStatus?: string
  qualityScore?: number
  createdAt?: string
  updatedAt?: string
  tags: string[]
  keywords: string[]
  schemaJsonLd?: string
  assigneeId?: string
  assigneeName?: string
  dueDate?: string
}

export interface ContentArticleUpdateRequest {
  title: string
  summary?: string
  content: string
  tags: string[]
  keywords: string[]
  status: string
  assigneeId?: number
  assigneeName?: string
  dueDate?: string
}

export interface ContentScoreCard {
  articleId: string
  brandConsistencyScore: number
  keywordCoverageScore: number
  structureScore: number
  geoRelevanceScore: number
  riskScore: number
  overallScore: number
  issues: string[]
  suggestions: string[]
  details: Record<string, any>
}

export interface ArticleOptimizeRequest {
  suggestionIds?: string[]
  optimizeAll?: boolean
  provider?: string
}

export interface ArticleOptimizeResponse {
  articleId: string
  versionId: string
  title: string
  content: string
  summary: string
  beforeScore: ContentScoreCard
  afterScore: ContentScoreCard
  appliedSuggestions: string[]
  details: Record<string, any>
}

function unwrap<T>(response: any): T {
  return response?.data?.data ?? response?.data ?? response
}

export async function generateContent(data: ContentGenerationRequest): Promise<ContentGenerationResponse> {
  const response = await request.post('/content/generations', data, { timeout: 120000 })
  return unwrap<ContentGenerationResponse>(response)
}

export async function startContentGeneration(data: ContentGenerationRequest): Promise<ContentGenerationTaskResponse> {
  const response = await request.post('/content/generations/async', data)
  return unwrap<ContentGenerationTaskResponse>(response)
}

export async function getContentGenerationTask(recordId: string): Promise<ContentGenerationTaskResponse> {
  const response = await request.get(`/content/generations/${recordId}`)
  return unwrap<ContentGenerationTaskResponse>(response)
}

export async function cancelContentGeneration(recordId: string): Promise<ContentGenerationTaskResponse> {
  const response = await request.post(`/content/generations/${recordId}/cancel`)
  return unwrap<ContentGenerationTaskResponse>(response)
}

export function getGenerationProgressSseUrl(recordId: string): string {
  return `/api/v1/content/generations/${recordId}/progress`
}

export async function saveGeneratedArticle(data: GeneratedArticleSaveRequest): Promise<GeneratedArticleSaveResponse> {
  const response = await request.post('/content/articles/from-generation', data)
  return unwrap<GeneratedArticleSaveResponse>(response)
}

export async function getArticleScoreCard(articleId: string): Promise<ContentScoreCard> {
  const response = await request.post(`/content/articles/${articleId}/score-card`)
  return unwrap<ContentScoreCard>(response)
}

export async function optimizeArticle(
  articleId: string,
  data: ArticleOptimizeRequest
): Promise<ArticleOptimizeResponse> {
  const response = await request.post(`/content/articles/${articleId}/optimize`, data)
  return unwrap<ArticleOptimizeResponse>(response)
}

export async function getArticleList(params?: Record<string, any>): Promise<any> {
  const response = await request.get('/content/articles', { params })
  return unwrap<any>(response)
}

export async function getContentArticle(id: string): Promise<ContentArticleDetail> {
  const response = await request.get(`/content/articles/${id}`)
  return unwrap<ContentArticleDetail>(response)
}

export async function updateContentArticle(
  id: string,
  data: ContentArticleUpdateRequest
): Promise<ContentArticleDetail> {
  const response = await request.put(`/content/articles/${id}`, data)
  return unwrap<ContentArticleDetail>(response)
}

export interface SiteArticlePublishResponse {
  articleId: string
  publishStatus: string
  publicPath: string
  publicUrl: string
}

export interface ArticlePublishResponse {
  articleId: string
  publishStatus: string
  publishingTaskId?: number
  status: string
}

export interface ArticleUploadResponse {
  articleId: string
  title: string
  sourceType: string
  status: string
}

export interface PublicArticleResponse {
  id: string
  title: string
  summary: string
  content: string
  contentType?: string
  sourceType?: string
  qualityScore?: number
  createdAt?: string
  updatedAt?: string
  tags: string[]
  keywords: string[]
}

export async function publishSiteArticle(id: string): Promise<SiteArticlePublishResponse> {
  const response = await request.post(`/content/articles/${id}/publish-site`)
  return unwrap<SiteArticlePublishResponse>(response)
}

export async function publishArticle(id: string): Promise<ArticlePublishResponse> {
  const response = await request.post(`/content/articles/${id}/publish`)
  return unwrap<ArticlePublishResponse>(response)
}

export async function uploadArticle(file: File): Promise<ArticleUploadResponse> {
  const formData = new FormData()
  formData.append('file', file)
  const response = await request.post('/content/articles/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 120000
  })
  return unwrap<ArticleUploadResponse>(response)
}

export async function getPublicArticle(id: string): Promise<PublicArticleResponse> {
  const response = await request.get(`/public/articles/${id}`)
  return unwrap<PublicArticleResponse>(response)
}

export interface ArticleQualityScoreResponse {
  articleId: string
  brandConsistencyScore: number
  keywordCoverageScore: number
  structureScore: number
  geoRelevanceScore: number
  riskScore: number
  overallScore: number
  issues: string[]
  suggestions: string[]
  details?: {
    keywordCount?: number
    keywordHits?: string[]
    brandName?: string
    contentLength?: number
  }
}

export interface ArticleApprovalRequest {
  action: 'approve' | 'reject' | 'comment'
  comment?: string
}

export interface ArticleApprovalRecord {
  id: string
  articleId: string
  approverName: string
  action: string
  comment?: string
  createdAt?: string
}

export interface ArticleVersion {
  id: string
  articleId: string
  versionNumber: number
  title: string
  summary?: string
  content: string
  tags: string[]
  keywords: string[]
  status: string
  createdBy?: string
  createdAt?: string
}

export interface ArticleMonitoringTrendResponse {
  articleId: string
  monitoringTopic: string
  targetKeywords: string[]
  hasData: boolean
  points: Array<{
    recordedAt: string
    platform?: string
    mentionRate?: number
    recommendRate?: number
    totalMentions?: number
  }>
  recommendations: string[]
  summary?: {
    avgMentionRate?: number
    avgRecommendRate?: number
    pointCount?: number
    days?: number
  }
}

export interface ArticlePublishRecord {
  id: string
  articleId: string
  articleTitle: string
  channel: string
  channelName: string
  publishStatus: string
  publicPath?: string
  publicUrl?: string
  errorMessage?: string
  publishedAt?: string
  createdAt?: string
}

export async function getPublishRecords(params?: {
  channel?: string
  status?: string
  keyword?: string
}): Promise<ArticlePublishRecord[]> {
  const response = await request.get('/content/publish-records', { params })
  return unwrap<ArticlePublishRecord[]>(response)
}

export interface BatchPublishRequest {
  articleIds: string[]
}

export interface PublishRecordStatsResponse {
  totalRecords: number
  successCount: number
  failedCount: number
  successRate: number
  todayCount: number
  thisWeekCount: number
}

export async function batchPublishSite(articleIds: string[]): Promise<SiteArticlePublishResponse[]> {
  const response = await request.post('/content/articles/batch-publish-site', { articleIds })
  return unwrap<SiteArticlePublishResponse[]>(response)
}

export async function getPublishRecordStats(): Promise<PublishRecordStatsResponse> {
  const response = await request.get('/content/publish-records/stats')
  return unwrap<PublishRecordStatsResponse>(response)
}

export async function retryPublishRecord(id: string): Promise<SiteArticlePublishResponse> {
  const response = await request.post(`/content/publish-records/${id}/retry`)
  return unwrap<SiteArticlePublishResponse>(response)
}

export async function getArticleQualityScore(
  id: string,
  data: {
    title?: string
    content?: string
    keywords?: string[]
    tags?: string[]
  }
): Promise<ArticleQualityScoreResponse> {
  const response = await request.post(`/content/articles/${id}/quality-score`, data)
  return unwrap<ArticleQualityScoreResponse>(response)
}

export async function getArticleMonitoringTrend(id: string): Promise<ArticleMonitoringTrendResponse> {
  const response = await request.get(`/content/articles/${id}/monitoring-trend`)
  return unwrap<ArticleMonitoringTrendResponse>(response)
}

export async function approveArticle(
  id: string,
  data: ArticleApprovalRequest
): Promise<ArticleApprovalRecord> {
  const response = await request.post(`/content/articles/${id}/approvals`, data)
  return unwrap<ArticleApprovalRecord>(response)
}

export async function getArticleApprovals(id: string): Promise<ArticleApprovalRecord[]> {
  const response = await request.get(`/content/articles/${id}/approvals`)
  return unwrap<ArticleApprovalRecord[]>(response)
}

export async function getArticleVersions(id: string): Promise<ArticleVersion[]> {
  const response = await request.get(`/content/articles/${id}/versions`)
  return unwrap<ArticleVersion[]>(response)
}

export async function deleteContentArticle(id: string): Promise<void> {
  await request.delete(`/content/articles/${id}`)
}

export interface ArticleRecheckRunRequest {
  publishRecordId?: string
  questionSource?: string
  clusterName?: string
  priorityMax?: number
  questionLimit?: number
  providers?: string[]
  manualQuestions?: string[]
}

export interface ArticleRecheckRun {
  runId: string
  articleId: string
  publishRecordId?: string
  runName: string
  status: string
  providerScope: string
  questionCount: number
  overallScore?: number
  brandMentionRate?: number
  brandAccuracyScore?: number
  questionCoverageScore?: number
  geoCitationScore?: number
  riskScore?: number
  startedAt?: string
  finishedAt?: string
  errorMessage?: string
  createdAt?: string
}

export interface ArticleRecheckResult {
  id: string
  runId: string
  articleId: string
  questionId?: string
  questionText: string
  provider: string
  model?: string
  answer: string
  brandMentioned: boolean
  brandRecommended: boolean
  brandAccuracyScore?: number
  keywordHits: string[]
  topicHits: string[]
  riskFlags: string[]
  score?: number
  summary?: string
  suggestion?: string
  durationMs?: string | number
  createdAt?: string
}

export async function startArticleRecheck(
  articleId: string,
  data: ArticleRecheckRunRequest
): Promise<ArticleRecheckRun> {
  const response = await request.post(`/recheck/articles/${articleId}/runs`, data)
  return unwrap<ArticleRecheckRun>(response)
}

export async function getArticleRecheckRun(runId: string): Promise<ArticleRecheckRun> {
  const response = await request.get(`/recheck/runs/${runId}`)
  return unwrap<ArticleRecheckRun>(response)
}

export async function getArticleRecheckResults(runId: string): Promise<ArticleRecheckResult[]> {
  const response = await request.get(`/recheck/runs/${runId}/results`)
  return unwrap<ArticleRecheckResult[]>(response)
}

export type ArticleImageStatus = 'PLANNED' | 'QUEUED' | 'RUNNING' | 'SUCCEEDED' | 'FAILED'

export interface ArticleImageTask {
  id: string
  articleId: string
  status: ArticleImageStatus
  useType: 'COVER' | 'SECTION'
  platform: string
  style: string
  size: string
  prompt: string
  negativePrompt?: string
  altText?: string
  insertAfter?: string
  imageUrl?: string
  aiDisclosure: string
  estimatedCost?: number
  durationMs?: number
  errorMessage?: string
  createdAt?: string
  updatedAt?: string
}

export interface ArticleImagePlanRequest {
  title?: string
  summary?: string
  content: string
  count?: number
  platform?: string
  style?: string
  brandTemplateId?: number
}

export interface ArticleImageGenerateRequest {
  prompt: string
  negativePrompt?: string
  altText?: string
  insertAfter?: string
  useType?: string
  platform?: string
  style?: string
  size?: string
  brandTemplateId?: number
  sourceTaskId?: number
}

export interface ArticleImagePlan {
  items: ArticleImageTask[]
  recommendedCount: number
  platform: string
  style: string
}

export interface BrandImageTemplate {
  id: string
  name: string
  stylePrompt: string
  negativePrompt?: string
  primaryColor?: string
  platform: string
  createdAt?: string
}

export interface ArticleImageStats {
  total: number
  succeeded: number
  failed: number
  usedCount: number
  estimatedCost: number
  costCurrency: string
}

export async function planArticleImages(articleId: string, data: ArticleImagePlanRequest): Promise<ArticleImagePlan> {
  const response = await request.post(`/content/articles/${articleId}/image-plan`, data, { timeout: 120000 })
  return unwrap<ArticleImagePlan>(response)
}

export async function createArticleImageTask(
  articleId: string,
  data: ArticleImageGenerateRequest
): Promise<ArticleImageTask> {
  const response = await request.post(`/content/articles/${articleId}/images`, data)
  return unwrap<ArticleImageTask>(response)
}

export async function getArticleImageTask(taskId: string): Promise<ArticleImageTask> {
  const response = await request.get(`/content/image-tasks/${taskId}`)
  return unwrap<ArticleImageTask>(response)
}

export async function regenerateArticleImage(taskId: string): Promise<ArticleImageTask> {
  const response = await request.post(`/content/image-tasks/${taskId}/regenerate`)
  return unwrap<ArticleImageTask>(response)
}

export async function getArticleImages(articleId: string): Promise<ArticleImageTask[]> {
  const response = await request.get(`/content/articles/${articleId}/images`)
  return unwrap<ArticleImageTask[]>(response)
}

export async function deleteArticleImageTask(taskId: string): Promise<void> {
  await request.delete(`/content/image-tasks/${taskId}`)
}

export async function markArticleImageUsed(taskId: string): Promise<ArticleImageTask> {
  const response = await request.post(`/content/image-tasks/${taskId}/use`)
  return unwrap<ArticleImageTask>(response)
}

export async function getArticleImageStats(articleId: string): Promise<ArticleImageStats> {
  const response = await request.get(`/content/articles/${articleId}/image-stats`)
  return unwrap<ArticleImageStats>(response)
}

export async function getBrandImageTemplates(): Promise<BrandImageTemplate[]> {
  const response = await request.get('/content/image-templates')
  return unwrap<BrandImageTemplate[]>(response)
}

export async function createBrandImageTemplate(data: {
  name: string
  stylePrompt: string
  negativePrompt?: string
  primaryColor?: string
  platform?: string
}): Promise<BrandImageTemplate> {
  const response = await request.post('/content/image-templates', data)
  return unwrap<BrandImageTemplate>(response)
}

// ===== GEO 竞争力工作台 =====

export interface GeoEvaluateRequest {
  content: string
  title?: string
  targetKeywords?: string[]
  searchIntent?: string
  brandName?: string
}

export interface GeoIssue {
  type: string
  severity: string
  title: string
  suggestion: string
}

export interface GeoEvaluationResult {
  overallScore: number
  citationScore: number
  mentionScore: number
  factualityScore: number
  structureScore: number
  issues: GeoIssue[]
  strengths: string[]
  summary: string
}

export interface GeoSimulateCitationRequest {
  content: string
  title?: string
  provider?: string
}

export interface GeoCitationSimulationResult {
  provider: string
  cited: boolean
  likelihood: string
  score: number
  summary: string
  quotes: string[]
  suggestions: string[]
  mentionType: string
}

export interface GeoEnhanceRequest {
  content: string
  title?: string
  enhancementTypes?: string[]
}

export interface GeoEnhancementResult {
  enhancedContent: string
  schemaJson?: string | null
  addedModules: string[]
}

export async function evaluateGeo(data: GeoEvaluateRequest): Promise<GeoEvaluationResult> {
  const response = await request.post('/content/geo/evaluate', data, { timeout: 120000 })
  return unwrap<GeoEvaluationResult>(response)
}

export async function simulateCitation(data: GeoSimulateCitationRequest): Promise<GeoCitationSimulationResult> {
  const response = await request.post('/content/geo/simulate-citation', data, { timeout: 120000 })
  return unwrap<GeoCitationSimulationResult>(response)
}

export async function enhanceGeoStructure(data: GeoEnhanceRequest): Promise<GeoEnhancementResult> {
  const response = await request.post('/content/geo/enhance', data, { timeout: 120000 })
  return unwrap<GeoEnhancementResult>(response)
}
