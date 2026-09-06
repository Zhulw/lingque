package com.lingque.geo.content.generation.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.article.mapper.ArticleMapper;
import com.lingque.geo.content.generation.dto.ArticleUploadResponse;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.web.multipart.MultipartFile;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.brand.dto.BrandProfileResponse;
import com.lingque.geo.brand.service.BrandProfileService;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.content.generation.dto.ContentGenerationRequest;
import com.lingque.geo.content.generation.dto.ContentArticleListItem;
import com.lingque.geo.content.generation.dto.ContentArticleDetailResponse;
import com.lingque.geo.content.generation.dto.ContentArticleUpdateRequest;
import com.lingque.geo.content.generation.dto.ContentGenerationResponse;
import com.lingque.geo.content.generation.dto.ContentGenerationTaskResponse;
import com.lingque.geo.content.generation.dto.GeneratedArticleSaveRequest;
import com.lingque.geo.content.generation.dto.GeneratedArticleSaveResponse;
import com.lingque.geo.content.generation.dto.SiteArticlePublishResponse;
import com.lingque.geo.content.generation.dto.ArticlePublishResponse;
import com.lingque.geo.content.generation.dto.ArticleQualityScoreRequest;
import com.lingque.geo.content.generation.dto.ArticleQualityScoreResponse;
import com.lingque.geo.content.generation.dto.ArticleMonitoringTrendResponse;
import com.lingque.geo.content.generation.dto.ContentScoreCardResponse;
import com.lingque.geo.content.generation.dto.ArticleOptimizeRequest;
import com.lingque.geo.content.generation.dto.ArticleOptimizeResponse;
import com.lingque.geo.content.generation.dto.ArticleApprovalRequest;
import com.lingque.geo.content.generation.dto.ArticleApprovalRecordResponse;
import com.lingque.geo.content.generation.dto.ArticleVersionResponse;
import com.lingque.geo.content.generation.dto.PublicArticleResponse;
import com.lingque.geo.content.generation.dto.ArticlePublishRecordResponse;
import com.lingque.geo.content.generation.dto.PublishRecordStatsResponse;
import com.lingque.geo.content.generation.entity.AiGenerationRecordEntity;
import com.lingque.geo.content.generation.entity.ContentQualityCheckEntity;
import com.lingque.geo.content.generation.entity.ContentSourceSnapshotEntity;
import com.lingque.geo.content.generation.mapper.AiGenerationRecordMapper;
import com.lingque.geo.content.generation.mapper.ContentQualityCheckMapper;
import com.lingque.geo.content.generation.mapper.ContentSourceSnapshotMapper;
import com.lingque.geo.content.generation.template.ContentTemplate;
import com.lingque.geo.content.generation.template.ContentTemplateService;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.publishing.entity.PublishingTaskEntity;
import com.lingque.geo.publishing.mapper.PublishingTaskMapper;
import com.lingque.geo.user.entity.SysUserEntity;
import com.lingque.geo.user.mapper.SysUserMapper;
import com.lingque.geo.knowledge.dto.KnowledgeContextDtos.KnowledgeContextResponse;
import com.lingque.geo.knowledge.service.KnowledgeCitationService;
import com.lingque.geo.recheck.service.ArticleRecheckService;
import com.lingque.geo.recheck.dto.ArticleRecheckRunRequest;
import com.lingque.geo.knowledge.service.KnowledgeContextService;
import com.lingque.geo.content.generation.service.ContentGenerationProgressService;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.image.ImageGenerationService;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.visibility.entity.VisibilityResponse;
import com.lingque.geo.visibility.mapper.VisibilityResponseMapper;
import com.lingque.geo.subscription.service.SubscriptionService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import jakarta.annotation.PreDestroy;
import org.slf4j.MDC;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class ContentGenerationService {

    private static final org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(ContentGenerationService.class);

    private final AiGateway aiGateway;
    private final AiGenerationRecordMapper generationRecordMapper;
    private final ContentSourceSnapshotMapper sourceSnapshotMapper;
    private final ContentQualityCheckMapper qualityCheckMapper;
    private final VisibilityResponseMapper visibilityResponseMapper;
    private final BrandProfileService brandProfileService;
    private final KnowledgeContextService knowledgeContextService;
    private final ArticleMapper articleMapper;
    private final PublishingTaskMapper publishingTaskMapper;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final TenantGuard tenantGuard;
    private final ContentTemplateService contentTemplateService;
    private final KnowledgeCitationService knowledgeCitationService;
    private final ContentGenerationProgressService progressService;
    private final ArticleRecheckService articleRecheckService;
    private final ImageGenerationService imageGenerationService;
    private final SysUserMapper sysUserMapper;
    private final SubscriptionService subscriptionService;
    private final ThreadPoolExecutor generationExecutor = new ThreadPoolExecutor(
            2, 4, 60L, TimeUnit.SECONDS, new ArrayBlockingQueue<>(100), runnable -> {
                Thread thread = new Thread(runnable, "content-generation-worker");
                thread.setDaemon(true);
                return thread;
            }, new ThreadPoolExecutor.AbortPolicy());

    public ContentGenerationService(
            AiGateway aiGateway,
            AiGenerationRecordMapper generationRecordMapper,
            ContentSourceSnapshotMapper sourceSnapshotMapper,
            ContentQualityCheckMapper qualityCheckMapper,
            VisibilityResponseMapper visibilityResponseMapper,
            BrandProfileService brandProfileService,
            KnowledgeContextService knowledgeContextService,
            ArticleMapper articleMapper,
            PublishingTaskMapper publishingTaskMapper,
            JdbcTemplate jdbcTemplate,
            ObjectMapper objectMapper,
            TenantGuard tenantGuard,
            ContentTemplateService contentTemplateService,
            KnowledgeCitationService knowledgeCitationService,
            ContentGenerationProgressService progressService,
            ArticleRecheckService articleRecheckService,
            ImageGenerationService imageGenerationService,
            SysUserMapper sysUserMapper,
            SubscriptionService subscriptionService
    ) {
        this.aiGateway = aiGateway;
        this.generationRecordMapper = generationRecordMapper;
        this.sourceSnapshotMapper = sourceSnapshotMapper;
        this.qualityCheckMapper = qualityCheckMapper;
        this.visibilityResponseMapper = visibilityResponseMapper;
        this.brandProfileService = brandProfileService;
        this.knowledgeContextService = knowledgeContextService;
        this.articleMapper = articleMapper;
        this.publishingTaskMapper = publishingTaskMapper;
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        this.tenantGuard = tenantGuard;
        this.contentTemplateService = contentTemplateService;
        this.knowledgeCitationService = knowledgeCitationService;
        this.progressService = progressService;
        this.articleRecheckService = articleRecheckService;
        this.imageGenerationService = imageGenerationService;
        this.sysUserMapper = sysUserMapper;
        this.subscriptionService = subscriptionService;
    }

    public ContentGenerationResponse generate(ContentGenerationRequest request) {
        PreparedGeneration prepared = prepareGeneration(request, tenantGuard.requireTenantId(), tenantGuard.requireUserId());
        return finishGeneration(prepared);
    }

    public ContentGenerationTaskResponse startAsync(ContentGenerationRequest request) {
        PreparedGeneration prepared = prepareGeneration(request, tenantGuard.requireTenantId(), tenantGuard.requireUserId());

        try {
            generationExecutor.execute(() -> {
                // 异步线程没有登录用户上下文，需在此恢复，供配图保存文件等链路使用
                UserContext.setUserId(prepared.userId());
                UserContext.setTenantId(prepared.tenantId());
                // 异步线程不继承请求 MDC，为链路日志设置稳定的链路编号
                MDC.put("requestId", "gen-" + prepared.recordId());
                try {
                    finishGeneration(prepared);
                } catch (Exception e) {
                    logger.error("文章生成任务执行失败 recordId={}: {}", prepared.recordId(), e.getMessage());
                } finally {
                    UserContext.clear();
                    MDC.remove("requestId");
                }
            });
        } catch (RejectedExecutionException e) {
            failQueuedTask(prepared.recordId(), "生成队列已满，请稍后重试");
            throw new BizException("生成队列已满，请稍后重试");
        }

        return new ContentGenerationTaskResponse(
                String.valueOf(prepared.recordId()),
                "running",
                "生成任务已提交",
                null
        );
    }

    public ContentGenerationTaskResponse getGeneration(String id) {
        Long tenantId = tenantGuard.requireTenantId();
        Long recordId = parseRequiredLong(id, "生成记录ID格式不正确");

        AiGenerationRecordEntity record = generationRecordMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AiGenerationRecordEntity>()
                        .eq(AiGenerationRecordEntity::getId, recordId)
                        .eq(AiGenerationRecordEntity::getTenantId, tenantId)
                        .eq(AiGenerationRecordEntity::getDeleted, 0)
        );
        if (record == null) {
            throw new BizException("生成记录不存在");
        }

        String status = normalize(record.getStatus(), "running");
        Integer progress = record.getProgress() == null ? null : record.getProgress();
        String progressStage = record.getProgressStage();
        if ("success".equalsIgnoreCase(status)) {
            return new ContentGenerationTaskResponse(
                    String.valueOf(record.getId()),
                    "success",
                    "生成成功",
                    buildResponseFromRecord(record),
                    progress == null ? 100 : progress,
                    StringUtils.hasText(progressStage) ? progressStage : "completed"
            );
        }

        if ("failed".equalsIgnoreCase(status)) {
            return new ContentGenerationTaskResponse(
                    String.valueOf(record.getId()),
                    "failed",
                    StringUtils.hasText(record.getErrorMessage()) ? record.getErrorMessage() : "生成失败",
                    null,
                    progress == null ? 0 : progress,
                    StringUtils.hasText(progressStage) ? progressStage : "failed"
            );
        }

        return new ContentGenerationTaskResponse(
                String.valueOf(record.getId()),
                status,
                "生成中",
                null,
                progress,
                progressStage
        );
    }

    public ContentGenerationTaskResponse cancelGeneration(String id) {
        Long tenantId = tenantGuard.requireTenantId();
        Long recordId = parseRequiredLong(id, "生成记录ID格式不正确");
        int updated = jdbcTemplate.update("""
                UPDATE ai_generation_record
                SET status = 'failed', progress = 0, progress_stage = 'failed',
                    error_message = '用户已停止等待，请重新生成', updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND status = 'running' AND deleted = 0
                """, recordId, tenantId);
        if (updated == 0) {
            return getGeneration(id);
        }
        progressService.fail(id, "用户已停止等待，请重新生成");
        // 用户主动取消同样返还已扣额度
        refundArticleQuota(recordId, tenantId);
        return getGeneration(id);
    }

    private PreparedGeneration prepareGeneration(ContentGenerationRequest request, Long tenantId, Long userId) {
        String providerCode = normalize(request.provider(), "deepseek");
        String scene = normalize(request.scene(), "GEO_ARTICLE");
        String contentType = normalize(request.contentType(), "ARTICLE");
        String templateId = normalize(request.templateId(), "");
        String sourceType = normalize(request.sourceType(), "manual");

        Long sourceId = parseNullableLong(request.sourceId(), "来源ID格式不正确");
        Long brandProfileId = parseNullableLong(request.brandProfileId(), "品牌ID格式不正确");

        BrandProfileResponse brand = loadBrand(brandProfileId);
        ContentTemplate template = contentTemplateService.findById(templateId).orElse(null);
        Map<String, Object> visibilityRisk = loadVisibilityRisk(tenantId, sourceType, sourceId);
        List<String> keywords = normalizeList(request.targetKeywords());

        String topic = normalize(request.manualTopic(), "");
        List<Map<String, Object>> brandKnowledgeItems = loadBrandKnowledgeItems(tenantId, topic);
        List<Map<String, Object>> keywordQuestionItems = loadKeywordQuestionItems(tenantId, topic);
        List<Map<String, Object>> conversionTargets = loadConversionTargets(tenantId);
        List<Map<String, Object>> forcedKnowledgeItems = loadForcedKnowledgeItems(tenantId, request.knowledgeItemIds(), request.forceKnowledgeItems());
        keywords = mergeTargetKeywords(keywords, keywordQuestionItems);
        KnowledgeContextResponse knowledgeContext = loadKnowledgeContextSafe(request, keywords);

        Map<String, Object> context = buildContext(
                request,
                brand,
                keywords,
                visibilityRisk,
                brandKnowledgeItems,
                keywordQuestionItems,
                conversionTargets,
                forcedKnowledgeItems,
                knowledgeContext
        );
        String systemPrompt = buildSystemPrompt(scene, contentType, template);
        String userPrompt = buildUserPrompt(request, scene, contentType, template, context);

        AiGenerationRecordEntity record = new AiGenerationRecordEntity();
        record.setTenantId(tenantId);
        record.setUserId(userId);
        record.setProvider(providerCode);
        record.setScene(scene);
        record.setContentType(contentType);
        record.setSourceType(sourceType);
        record.setSourceId(sourceId);
        record.setBrandProfileId(brandProfileId);
        record.setPrompt(request.prompt());
        record.setSystemPrompt(systemPrompt);
        record.setUserPrompt(userPrompt);
        record.setTemplateId(templateId);
        record.setContextJson(toJson(context));
        record.setCitedKnowledgeIds(toJson(extractCitedKnowledgeIds(context)));
        record.setOptionsJson(toJson(request.options()));
        record.setStatus("running");
        record.setDeleted(0);
        record.setCreatedAt(LocalDateTime.now());
        record.setUpdatedAt(LocalDateTime.now());
        generationRecordMapper.insert(record);

        String recordIdText = String.valueOf(record.getId());
        progressService.start(recordIdText);
        progressService.retrieveKnowledge(recordIdText);

        saveSnapshot(record.getId(), tenantId, request, brand, keywords, visibilityRisk);

        return new PreparedGeneration(
                record.getId(),
                tenantId,
                userId,
                providerCode,
                scene,
                contentType,
                templateId,
                template,
                systemPrompt,
                userPrompt,
                keywords,
                brand,
                request
        );
    }

    private ContentGenerationResponse finishGeneration(PreparedGeneration prepared) {
        String recordIdText = String.valueOf(prepared.recordId());
        AiGenerationRecordEntity record = generationRecordMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AiGenerationRecordEntity>()
                        .eq(AiGenerationRecordEntity::getId, prepared.recordId())
                        .eq(AiGenerationRecordEntity::getTenantId, prepared.tenantId())
                        .eq(AiGenerationRecordEntity::getDeleted, 0)
        );
        if (record == null) {
            throw new BizException("生成记录不存在");
        }

        try (ContentGenerationProgressService.Heartbeat ignored = progressService.startHeartbeat(recordIdText)) {
            progressService.generateOutline(recordIdText);
            progressService.generateBody(recordIdText);

            AiChatResponse chatResult = aiGateway.invoke(
                    prepared.tenantId(),
                    AiScenario.CONTENT_GENERATION,
                    new AiChatRequest(
                            prepared.systemPrompt(),
                            prepared.userPrompt(),
                            Map.of("temperature", 0.35)
                    ).withTraceId(recordIdText),
                    prepared.providerCode()
            );

            assertTaskStillRunning(prepared.recordId(), prepared.tenantId());

            progressService.score(recordIdText);

            Map<String, Object> parsed = parseGeneratedJson(chatResult.answer());
            Map<String, Object> quality = evaluateQuality(parsed, prepared.brand(), prepared.keywords(), prepared.request());

            String title = getString(parsed, "title");
            String summary = getString(parsed, "summary");
            String content = getString(parsed, "content");
            String cta = getString(parsed, "cta");
            String schemaType = getString(parsed, "schemaType");
            List<String> resultKeywords = getStringList(parsed, "keywords");
            List<String> tags = getStringList(parsed, "tags");
            List<Map<String, Object>> faq = getMapList(parsed, "faq");

            if (!StringUtils.hasText(title)) {
                title = deriveTitle(prepared.request(), prepared.keywords());
            }
            if (!StringUtils.hasText(content)) {
                content = chatResult.answer();
            }

            // Generate Schema.org JSON-LD
            String schemaJsonLd = null;
            if (Boolean.TRUE.equals(prepared.request().generateSchema())) {
                schemaJsonLd = generateSchemaJsonLd(title, summary, content, faq, schemaType,
                        prepared.request().contentType(), prepared.brand());
            }

            record.setModel(chatResult.model());
            record.setResultTitle(title);
            record.setResultSummary(summary);
            record.setResultContent(content);
            record.setFaqJson(toJson(faq));
            record.setCta(cta);
            record.setKeywordsJson(toJson(resultKeywords.isEmpty() ? prepared.keywords() : resultKeywords));
            record.setTagsJson(toJson(tags));
            record.setQualityJson(toJson(quality));
            record.setSchemaJsonLd(schemaJsonLd);
            record.setTokensUsed(chatResult.totalTokens() != null ? chatResult.totalTokens().longValue() : 0L);
            record.setDurationMs(chatResult.durationMs());

            // 生成文章配图（可选）：开启后由文生图服务生成插图并插入正文
            if (isImageGenEnabled(prepared.request())) {
                try {
                    progressService.generateImages(recordIdText);
                    String contentWithImages = generateAndInsertImages(prepared, content, title, summary);
                    if (!contentWithImages.equals(content)) {
                        record.setResultContent(contentWithImages);
                    }
                } catch (Exception imgEx) {
                    logger.warn("文章配图生成失败，跳过: {}", imgEx.getMessage());
                }
            }

            record.setStatus("success");
            record.setErrorMessage(null);
            record.setUpdatedAt(LocalDateTime.now());
            int completed = generationRecordMapper.update(
                    record,
                    new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<AiGenerationRecordEntity>()
                            .eq(AiGenerationRecordEntity::getId, prepared.recordId())
                            .eq(AiGenerationRecordEntity::getTenantId, prepared.tenantId())
                            .eq(AiGenerationRecordEntity::getStatus, "running")
                            .eq(AiGenerationRecordEntity::getDeleted, 0)
            );
            if (completed == 0) {
                throw new BizException("生成任务已取消或终止");
            }

            saveQuality(record.getId(), prepared.tenantId(), null, quality);
            saveKnowledgeUsageTracking(prepared.tenantId(), null, record.getId(), readMap(record.getContextJson()));

            progressService.complete(recordIdText);
            return buildResponseFromRecord(record);
        } catch (Exception e) {
            progressService.fail(recordIdText, e.getMessage());
            record.setStatus("failed");
            record.setErrorMessage(e.getMessage());
            record.setUpdatedAt(LocalDateTime.now());
            generationRecordMapper.updateById(record);
            // 生成失败自动返还已扣额度（幂等，仅返还一次）
            refundArticleQuota(prepared.recordId(), prepared.tenantId());
            throw new BizException("AI 创文失败：" + e.getMessage());
        }
    }

    /** 内容生成失败/取消后返还额度：quota_refunded 标记保证幂等，避免与取消路径重复返还 */
    private void refundArticleQuota(Long recordId, Long tenantId) {
        int updated = jdbcTemplate.update("""
                UPDATE ai_generation_record SET quota_refunded = 1, updated_at = NOW()
                WHERE id = ? AND tenant_id = ? AND quota_refunded = 0 AND deleted = 0
                """, recordId, tenantId);
        if (updated > 0) {
            try {
                subscriptionService.refundQuota(tenantId, "ARTICLE_GENERATE", 1);
                logger.info("已自动返还内容生成额度 recordId={}, tenantId={}", recordId, tenantId);
            } catch (Exception ex) {
                logger.warn("内容生成额度返还失败 recordId={}: {}", recordId, ex.getMessage());
            }
        }
    }

    private void assertTaskStillRunning(Long recordId, Long tenantId) {
        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM ai_generation_record
                WHERE id = ? AND tenant_id = ? AND status = 'running' AND deleted = 0
                """, Integer.class, recordId, tenantId);
        if (count == null || count == 0) {
            throw new BizException("生成任务已取消或终止");
        }
    }

    private void failQueuedTask(Long recordId, String message) {
        jdbcTemplate.update("""
                UPDATE ai_generation_record
                SET status = 'failed', progress = 0, progress_stage = 'failed', error_message = ?, updated_at = NOW()
                WHERE id = ? AND deleted = 0
                """, message, recordId);
        progressService.fail(String.valueOf(recordId), message);
    }

    @PreDestroy
    public void shutdownGenerationExecutor() {
        generationExecutor.shutdownNow();
    }

    // ===== 文章配图生成（通义万相文生图） =====

    private boolean isImageGenEnabled(ContentGenerationRequest request) {
        Map<String, Object> options = request.options();
        return options != null && Boolean.TRUE.equals(options.get("generateImages"));
    }

    private int getImageCount(ContentGenerationRequest request) {
        Map<String, Object> options = request.options();
        if (options == null) {
            return 0;
        }
        Object count = options.get("imageCount");
        if (count instanceof Number number) {
            return Math.max(1, Math.min(3, number.intValue()));
        }
        return 2;
    }

    private String generateAndInsertImages(PreparedGeneration prepared, String content, String title, String summary) {
        int count = getImageCount(prepared.request());
        if (count <= 0 || !StringUtils.hasText(content)) {
            return content;
        }
        List<Map<String, Object>> plan = planArticleImages(prepared, content, title, summary, count);
        if (plan.isEmpty()) {
            return content;
        }

        List<Map<String, Object>> generated = new ArrayList<>();
        for (Map<String, Object> item : plan) {
            String prompt = textValue(item.get("prompt"));
            if (!StringUtils.hasText(prompt)) {
                continue;
            }
            String alt = StringUtils.hasText(textValue(item.get("alt"))) ? textValue(item.get("alt")) : "文章配图";
            try {
                String url = imageGenerationService.generateImage(prompt, "1024*576", alt);
                Map<String, Object> img = new LinkedHashMap<>();
                img.put("alt", alt);
                img.put("url", url);
                img.put("insertAfter", textValue(item.get("insertAfter")));
                generated.add(img);
            } catch (Exception e) {
                logger.warn("单张配图生成失败: {}", e.getMessage());
            }
        }
        if (generated.isEmpty()) {
            return content;
        }
        return insertImagesIntoContent(content, generated);
    }

    private List<Map<String, Object>> planArticleImages(PreparedGeneration prepared, String content, String title, String summary, int count) {
        String systemPrompt = """
                你是一位资深的内容配图策划师。请为给定文章规划配图方案，配图用于作为插图插入文章正文。
                要求：
                1. 配图必须与文章主题和对应章节内容强相关，画面中不要出现任何文字、商标、Logo。
                2. 每张图输出三个字段：
                   - alt：图片替代文本（一句话概括画面内容，供无障碍与 SEO 使用）；
                   - prompt：交给文生图模型的中文画面描述，要具体描述主体、场景、构图、风格（商务插画/扁平信息图/写实摄影/3D 渲染等），不含文字；
                   - insertAfter：插入位置，必须是文章中真实存在的二级或三级标题文本（如"核心优势"），或填"开头"/"结尾"。
                3. 严格返回 JSON：{"images":[{"alt":"...","prompt":"...","insertAfter":"..."}]}
                """;
        String userPrompt = "文章标题：" + title + "\n\n摘要：" + summary + "\n\n正文：\n" + content + "\n\n请为这篇文章规划 " + count + " 张配图。";

        try {
            AiChatResponse response = aiGateway.invoke(
                    prepared.tenantId(),
                    AiScenario.CONTENT_GENERATION,
                    new AiChatRequest(systemPrompt, userPrompt, Map.of("temperature", 0.4)),
                    prepared.providerCode()
            );
            Map<String, Object> parsed = parseGeneratedJson(response.answer());
            List<Map<String, Object>> images = getMapList(parsed, "images");
            return images.stream().limit(count).toList();
        } catch (Exception e) {
            logger.warn("配图规划失败: {}", e.getMessage());
            return List.of();
        }
    }

    private String insertImagesIntoContent(String content, List<Map<String, Object>> images) {
        List<String> lines = new ArrayList<>(List.of(content.split("\n", -1)));
        List<Map<String, Object>> targets = new ArrayList<>();
        for (int i = 0; i < images.size(); i++) {
            Map<String, Object> img = images.get(i);
            int idx = findHeadingInsertIndex(lines, textValue(img.get("insertAfter")));
            if (idx < 0) {
                idx = fallbackInsertIndex(lines, i);
            }
            targets.add(Map.of("index", idx, "image", img));
        }
        // 从后往前插入，避免行号偏移
        targets.sort((a, b) -> Integer.compare((Integer) b.get("index"), (Integer) a.get("index")));
        for (Map<String, Object> target : targets) {
            int idx = (Integer) target.get("index");
            @SuppressWarnings("unchecked")
            Map<String, Object> img = (Map<String, Object>) target.get("image");
            String markdown = "![".concat(textValue(img.get("alt"))).concat("](").concat(textValue(img.get("url"))).concat(")");
            lines.add(idx + 1, "");
            lines.add(idx + 2, markdown);
            lines.add(idx + 3, "");
        }
        return String.join("\n", lines);
    }

    private int findHeadingInsertIndex(List<String> lines, String headingText) {
        if (!StringUtils.hasText(headingText)) {
            return -1;
        }
        String normalized = headingText.replace("#", "").trim();
        String fallback = normalized;
        if (fallback.endsWith("章节")) {
            fallback = fallback.substring(0, fallback.length() - 2);
        }
        if ("开头".equals(normalized)) {
            return 0;
        }
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.startsWith("## ") || line.startsWith("### ")) {
                String heading = line.replaceFirst("^#{2,3}\\s*", "");
                if (heading.equals(normalized) || heading.equals(fallback)
                        || heading.contains(normalized) || normalized.contains(heading)) {
                    return i;
                }
            }
        }
        return -1;
    }

    private int fallbackInsertIndex(List<String> lines, int imageIndex) {
        int h2Count = 0;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).trim().startsWith("## ")) {
                if (h2Count == imageIndex) {
                    return i;
                }
                h2Count++;
            }
        }
        // 没有足够的 H2：放到正文非空内容的后部
        for (int i = lines.size() - 1; i >= 0; i--) {
            if (!lines.get(i).trim().isEmpty()) {
                return i;
            }
        }
        return 0;
    }

    private ContentGenerationResponse buildResponseFromRecord(AiGenerationRecordEntity record) {
        return new ContentGenerationResponse(
                String.valueOf(record.getId()),
                record.getProvider(),
                record.getModel(),
                record.getScene(),
                record.getContentType(),
                record.getResultTitle(),
                record.getResultSummary(),
                record.getResultContent(),
                readStringList(record.getKeywordsJson()),
                readStringList(record.getTagsJson()),
                readMapList(record.getFaqJson()),
                record.getCta(),
                readMap(record.getQualityJson()),
                record.getTokensUsed(),
                record.getDurationMs(),
                buildKnowledgeUsage(record.getContextJson()),
                record.getSchemaJsonLd()
        );
    }

    private Map<String, Object> buildKnowledgeUsage(String contextJson) {
        Map<String, Object> context = readMap(contextJson);

        List<?> brandKnowledge = context.get("brandKnowledgeItems") instanceof List<?> list ? list : List.of();
        List<?> keywordQuestions = context.get("keywordQuestionItems") instanceof List<?> list ? list : List.of();
        List<?> forcedKnowledge = context.get("forcedKnowledgeItems") instanceof List<?> list ? list : List.of();
        boolean forceEnabled = Boolean.TRUE.equals(context.get("forceKnowledgeItems"));

        Map<?, ?> knowledgeContext = context.get("knowledgeContext") instanceof Map<?, ?> map ? map : Map.of();
        List<?> contextItems = knowledgeContext.get("knowledgeItems") instanceof List<?> list ? list : List.of();
        List<?> missingHints = knowledgeContext.get("missingHints") instanceof List<?> list ? list : List.of();

        int evidenceCount = 0;
        for (Object obj : contextItems) {
            if (obj instanceof Map<?, ?> item && item.get("evidences") instanceof List<?> evidences) {
                evidenceCount += evidences.size();
            }
        }

        List<String> referencedItemIds = new ArrayList<>();
        List<Map<String, Object>> referencedItems = new ArrayList<>();
        for (Object obj : forcedKnowledge) {
            if (obj instanceof Map<?, ?> item) {
                String id = textValue(item.get("id"));
                if (StringUtils.hasText(id) && !referencedItemIds.contains(id)) {
                    referencedItemIds.add(id);
                    Map<String, Object> ref = new LinkedHashMap<>();
                    ref.put("id", id);
                    ref.put("title", textValue(item.get("title")));
                    ref.put("category", textValue(item.get("category")));
                    referencedItems.add(ref);
                }
            }
        }

        Map<String, Object> usage = new LinkedHashMap<>();
        usage.put("knowledgeEnhanced", !contextItems.isEmpty() || !brandKnowledge.isEmpty() || !keywordQuestions.isEmpty() || !forcedKnowledge.isEmpty());
        usage.put("contextKnowledgeCount", contextItems.size());
        usage.put("evidenceCount", evidenceCount);
        usage.put("missingHintCount", missingHints.size());
        usage.put("brandKnowledgeCount", brandKnowledge.size());
        usage.put("keywordQuestionCount", keywordQuestions.size());
        usage.put("forcedKnowledgeCount", forcedKnowledge.size());
        usage.put("forceKnowledgeItems", forceEnabled);
        usage.put("referencedItemIds", referencedItemIds);
        usage.put("referencedItems", referencedItems);
        usage.put("totalCount", contextItems.size() + brandKnowledge.size() + keywordQuestions.size() + forcedKnowledge.size());
        return usage;
    }

    private List<Map<String, Object>> readMapList(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private record PreparedGeneration(
            Long recordId,
            Long tenantId,
            Long userId,
            String providerCode,
            String scene,
            String contentType,
            String templateId,
            ContentTemplate template,
            String systemPrompt,
            String userPrompt,
            List<String> keywords,
            BrandProfileResponse brand,
            ContentGenerationRequest request
    ) {
    }

    public List<ContentArticleListItem> listArticles(String keyword, String sourceType, String reviewStatus) {
        Long tenantId = tenantGuard.requireTenantId();

        StringBuilder sql = new StringBuilder("""
                SELECT
                    id,
                    title,
                    status,
                    source_type,
                    generation_record_id,
                    review_status,
                    publish_status,
                    visibility_recheck_status,
                    quality_score,
                    created_at,
                    tags,
                    keywords,
                    schema_json_ld,
                    assignee_id,
                    assignee_name,
                    due_date
                FROM article
                WHERE deleted = 0
                """);

        List<Object> params = new ArrayList<>();

        sql.append(" AND tenant_id = ?");
        params.add(tenantId);

        if (StringUtils.hasText(keyword)) {
            sql.append(" AND title ILIKE ?");
            params.add("%" + keyword.trim() + "%");
        }

        if (StringUtils.hasText(sourceType)) {
            sql.append(" AND source_type = ?");
            params.add(sourceType.trim());
        }

        if (StringUtils.hasText(reviewStatus)) {
            sql.append(" AND review_status = ?");
            params.add(reviewStatus.trim());
        }

        sql.append(" ORDER BY created_at DESC LIMIT 100");

        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> new ContentArticleListItem(
                String.valueOf(rs.getLong("id")),
                rs.getString("title"),
                rs.getString("status"),
                rs.getString("source_type"),
                rs.getObject("generation_record_id") == null ? null : String.valueOf(rs.getLong("generation_record_id")),
                rs.getString("review_status"),
                rs.getString("publish_status"),
                rs.getString("visibility_recheck_status"),
                rs.getBigDecimal("quality_score"),
                rs.getObject("created_at") == null ? null : String.valueOf(rs.getObject("created_at")),
                readPgTextArray(rs.getObject("tags")),
                readPgTextArray(rs.getObject("keywords")),
                rs.getString("schema_json_ld"),
                rs.getObject("assignee_id") == null ? null : String.valueOf(rs.getLong("assignee_id")),
                rs.getString("assignee_name"),
                rs.getObject("due_date") == null ? null : String.valueOf(rs.getObject("due_date"))
        ), params.toArray());
    }

    public ContentArticleDetailResponse getArticle(String id) {
        Long tenantId = tenantGuard.requireTenantId();
        Long articleId = parseRequiredLong(id, "文章ID格式不正确");

        StringBuilder sql = new StringBuilder("""
                SELECT
                    id,
                    tenant_id,
                    title,
                    summary,
                    content,
                    status,
                    source_type,
                    generation_record_id,
                    review_status,
                    publish_status,
                    visibility_recheck_status,
                    quality_score,
                    created_at,
                    updated_at,
                    tags,
                    keywords,
                    schema_json_ld,
                    assignee_id,
                    assignee_name,
                    due_date
                FROM article
                WHERE deleted = 0 AND id = ?
                """);

        List<Object> params = new ArrayList<>();
        params.add(articleId);

        sql.append(" AND tenant_id = ?");
        params.add(tenantId);

        List<ContentArticleDetailResponse> rows = jdbcTemplate.query(
                sql.toString(),
                (rs, rowNum) -> new ContentArticleDetailResponse(
                        String.valueOf(rs.getLong("id")),
                        rs.getString("title"),
                        rs.getString("summary"),
                        rs.getString("content"),
                        rs.getString("status"),
                        rs.getString("source_type"),
                        rs.getObject("generation_record_id") == null ? null : String.valueOf(rs.getLong("generation_record_id")),
                        rs.getString("review_status"),
                        rs.getString("publish_status"),
                        rs.getString("visibility_recheck_status"),
                        rs.getBigDecimal("quality_score"),
                        rs.getObject("created_at") == null ? null : String.valueOf(rs.getObject("created_at")),
                        rs.getObject("updated_at") == null ? null : String.valueOf(rs.getObject("updated_at")),
                        readPgTextArray(rs.getObject("tags")),
                        readPgTextArray(rs.getObject("keywords")),
                        rs.getString("schema_json_ld"),
                        rs.getObject("assignee_id") == null ? null : String.valueOf(rs.getLong("assignee_id")),
                        rs.getString("assignee_name"),
                        rs.getObject("due_date") == null ? null : String.valueOf(rs.getObject("due_date"))
                ),
                params.toArray()
        );

        if (rows.isEmpty()) {
            throw new BizException("文章不存在");
        }

        return rows.get(0);
    }

    /** 软删除文章（设置 deleted = 1） */
    @Transactional
    public void deleteArticle(String id) {
        Long tenantId = tenantGuard.requireTenantId();
        Long articleId = parseRequiredLong(id, "文章ID格式不正确");

        int updated = jdbcTemplate.update(
            "UPDATE article SET deleted = 1, updated_at = NOW() WHERE id = ? AND tenant_id = ? AND deleted = 0",
            articleId,
            tenantId
        );
        if (updated == 0) {
            throw new BizException("文章不存在或无权限删除");
        }
    }

    public ArticleQualityScoreResponse qualityScore(String id, ArticleQualityScoreRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long articleId = parseRequiredLong(id, "文章ID格式不正确");

        ContentArticleDetailResponse article = getArticle(id);
        String title = StringUtils.hasText(request.title()) ? request.title() : article.title();
        String content = StringUtils.hasText(request.content()) ? request.content() : article.content();
        List<String> keywords = request.keywords() != null ? request.keywords() : article.keywords();

        if (!StringUtils.hasText(title) || !StringUtils.hasText(content)) {
            throw new BizException("文章标题和正文不能为空");
        }

        BrandProfileResponse brand = loadBrand(null);
        Map<String, Object> quality = evaluateArticleQuality(title, content, keywords, brand);

        return new ArticleQualityScoreResponse(
                String.valueOf(articleId),
                clamp((Integer) quality.get("brandConsistencyScore")),
                clamp((Integer) quality.get("keywordCoverageScore")),
                clamp((Integer) quality.get("structureScore")),
                clamp((Integer) quality.get("geoRelevanceScore")),
                clamp((Integer) quality.get("riskScore")),
                clamp((Integer) quality.get("overallScore")),
                (List<String>) quality.get("issues"),
                (List<String>) quality.get("suggestions"),
                Map.of(
                        "keywordCount", keywords != null ? keywords.size() : 0,
                        "keywordHits", quality.get("keywordHits"),
                        "brandName", brand != null && brand.brandName() != null ? brand.brandName() : "",
                        "contentLength", content.length()
                )
        );
    }

    public ContentScoreCardResponse scoreCard(String id) {
        Long tenantId = tenantGuard.requireTenantId();
        Long articleId = parseRequiredLong(id, "文章ID格式不正确");

        ContentArticleDetailResponse article = getArticle(id);
        if (!StringUtils.hasText(article.title()) || !StringUtils.hasText(article.content())) {
            throw new BizException("文章标题和正文不能为空");
        }

        BrandProfileResponse brand = loadBrand(null);
        Map<String, Object> quality = evaluateArticleQuality(article.title(), article.content(), article.keywords(), brand);

        return buildScoreCardResponse(String.valueOf(articleId), article.title(), article.content(), article.keywords(), brand, quality);
    }

    @Transactional
    public ArticleOptimizeResponse optimizeArticle(String id, ArticleOptimizeRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        Long articleId = parseRequiredLong(id, "文章ID格式不正确");

        ContentArticleDetailResponse article = getArticle(id);
        if (!StringUtils.hasText(article.title()) || !StringUtils.hasText(article.content())) {
            throw new BizException("文章标题和正文不能为空");
        }

        BrandProfileResponse brand = loadBrand(null);
        Map<String, Object> beforeQuality = evaluateArticleQuality(article.title(), article.content(), article.keywords(), brand);
        List<String> allSuggestions = new ArrayList<>((List<String>) beforeQuality.getOrDefault("suggestions", List.of()));
        List<String> allIssues = new ArrayList<>((List<String>) beforeQuality.getOrDefault("issues", List.of()));

        List<String> appliedSuggestions = new ArrayList<>();
        if (request.optimizeAll()) {
            appliedSuggestions.addAll(allSuggestions);
            appliedSuggestions.addAll(allIssues);
        } else if (request.suggestionIds() != null && !request.suggestionIds().isEmpty()) {
            for (String idx : request.suggestionIds()) {
                try {
                    int index = Integer.parseInt(idx);
                    if (index >= 0 && index < allSuggestions.size()) {
                        appliedSuggestions.add(allSuggestions.get(index));
                    } else if (index >= allSuggestions.size() && index < allSuggestions.size() + allIssues.size()) {
                        appliedSuggestions.add(allIssues.get(index - allSuggestions.size()));
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }

        if (appliedSuggestions.isEmpty()) {
            appliedSuggestions.addAll(allSuggestions.isEmpty() ? allIssues : allSuggestions);
        }

        String providerCode = StringUtils.hasText(request.provider()) ? request.provider() : "deepseek";
        String optimizedContent = rewriteWithSuggestions(
                article.title(), article.content(), article.keywords(), appliedSuggestions, brand, providerCode
        );

        String optimizedTitle = article.title();
        String optimizedSummary = generateSummary(optimizedContent);

        String tagsText = article.tags() != null ? String.join(",", article.tags()) : "";
        String keywordsText = article.keywords() != null ? String.join(",", article.keywords()) : "";

        saveArticleVersion(tenantId, userId, articleId, article.title(), article.summary(), article.content(), tagsText, keywordsText, article.status());

        jdbcTemplate.update("""
                UPDATE article
                SET title = ?, summary = ?, content = ?, updated_at = NOW()
                WHERE deleted = 0 AND id = ? AND tenant_id = ?
                """,
                optimizedTitle,
                optimizedSummary,
                optimizedContent,
                articleId,
                tenantId
        );

        Map<String, Object> afterQuality = evaluateArticleQuality(optimizedTitle, optimizedContent, article.keywords(), brand);
        BigDecimal newQualityScore = BigDecimal.valueOf(((Number) afterQuality.get("overallScore")).intValue());
        jdbcTemplate.update("""
                UPDATE article
                SET quality_score = ?
                WHERE deleted = 0 AND id = ? AND tenant_id = ?
                """,
                newQualityScore,
                articleId,
                tenantId
        );

        Long versionId = com.baomidou.mybatisplus.core.toolkit.IdWorker.getId();
        saveArticleVersion(tenantId, userId, articleId, optimizedTitle, optimizedSummary, optimizedContent, tagsText, keywordsText, article.status());

        ContentArticleDetailResponse updatedArticle = getArticle(id);

        return new ArticleOptimizeResponse(
                String.valueOf(articleId),
                String.valueOf(versionId),
                updatedArticle.title(),
                updatedArticle.content(),
                updatedArticle.summary(),
                buildScoreCardResponse(String.valueOf(articleId), article.title(), article.content(), article.keywords(), brand, beforeQuality),
                buildScoreCardResponse(String.valueOf(articleId), updatedArticle.title(), updatedArticle.content(), updatedArticle.keywords(), brand, afterQuality),
                appliedSuggestions.stream().distinct().toList(),
                Map.of(
                        "provider", providerCode,
                        "contentLength", optimizedContent.length(),
                        "versionCount", listArticleVersions(id).size()
                )
        );
    }

    private ContentScoreCardResponse buildScoreCardResponse(
            String articleId,
            String title,
            String content,
            List<String> keywords,
            BrandProfileResponse brand,
            Map<String, Object> quality
    ) {
        return new ContentScoreCardResponse(
                articleId,
                clamp((Integer) quality.get("brandConsistencyScore")),
                clamp((Integer) quality.get("keywordCoverageScore")),
                clamp((Integer) quality.get("structureScore")),
                clamp((Integer) quality.get("geoRelevanceScore")),
                clamp((Integer) quality.get("riskScore")),
                clamp((Integer) quality.get("overallScore")),
                (List<String>) quality.get("issues"),
                (List<String>) quality.get("suggestions"),
                Map.of(
                        "keywordCount", keywords != null ? keywords.size() : 0,
                        "keywordHits", quality.get("keywordHits"),
                        "brandName", brand != null && brand.brandName() != null ? brand.brandName() : "",
                        "contentLength", content.length(),
                        "title", title
                )
        );
    }

    private String rewriteWithSuggestions(
            String title,
            String content,
            List<String> keywords,
            List<String> suggestions,
            BrandProfileResponse brand,
            String providerCode
    ) {
        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append("原标题：").append(title).append("\n\n");
        userPrompt.append("目标关键词：").append(String.join("、", keywords != null ? keywords : List.of())).append("\n\n");
        if (brand != null && StringUtils.hasText(brand.brandName())) {
            userPrompt.append("品牌名称：").append(brand.brandName()).append("\n\n");
        }
        userPrompt.append("需要优化的问题：\n");
        for (int i = 0; i < suggestions.size(); i++) {
            userPrompt.append(i + 1).append(". ").append(suggestions.get(i)).append("\n");
        }
        userPrompt.append("\n请根据以上问题，对原文进行优化改写。保持文章主题和核心信息不变，输出优化后的完整正文（Markdown 格式）。不要输出解释，只输出优化后的正文。\n\n");
        userPrompt.append("原文：\n").append(content);

        String systemPrompt = """
                你是一位 GEO 内容优化专家。你的任务是根据给定的优化建议，对文章进行改写。
                要求：
                1. 保持原文主题和核心信息不变
                2. 针对每个问题给出具体改进
                3. 保持 Markdown 格式
                4. 输出仅包含优化后的正文，不要额外解释
                """;

        AiChatResponse chatResult = aiGateway.invoke(
                tenantGuard.requireTenantId(),
                AiScenario.CONTENT_GENERATION,
                new AiChatRequest(systemPrompt, userPrompt.toString(), Map.of("temperature", 0.4)),
                providerCode
        );

        String answer = chatResult.answer();
        if (!StringUtils.hasText(answer)) {
            return content;
        }
        return answer;
    }

    public ArticleMonitoringTrendResponse monitoringTrend(String id) {
        Long tenantId = tenantGuard.requireTenantId();
        Long articleId = parseRequiredLong(id, "文章ID格式不正确");

        ContentArticleDetailResponse article = getArticle(id);
        String monitoringTopic = article.keywords() != null && !article.keywords().isEmpty()
                ? article.keywords().get(0)
                : article.title();
        List<String> targetKeywords = article.keywords() != null ? article.keywords() : List.of();

        String sql = """
                SELECT
                    recorded_at,
                    platform,
                    mention_rate,
                    recommend_rate,
                    total_mentions
                FROM article_monitoring_record
                WHERE tenant_id = ? AND article_id = ? AND deleted = 0
                  AND recorded_at >= NOW() - INTERVAL '30 days'
                ORDER BY recorded_at ASC, platform ASC
                """;

        List<ArticleMonitoringTrendResponse.TrendPoint> points = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new ArticleMonitoringTrendResponse.TrendPoint(
                        rs.getObject("recorded_at") == null ? null : String.valueOf(rs.getObject("recorded_at")),
                        rs.getString("platform"),
                        rs.getBigDecimal("mention_rate"),
                        rs.getBigDecimal("recommend_rate"),
                        rs.getObject("total_mentions") == null ? 0 : rs.getInt("total_mentions")
                ),
                tenantId,
                articleId
        );

        boolean hasData = !points.isEmpty();
        List<String> recommendations = buildMonitoringRecommendations(points, targetKeywords);

        BigDecimal avgMention = BigDecimal.ZERO;
        BigDecimal avgRecommend = BigDecimal.ZERO;
        if (hasData) {
            avgMention = points.stream()
                    .map(p -> p.mentionRate() != null ? p.mentionRate() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(points.size()), 4, java.math.RoundingMode.HALF_UP);
            avgRecommend = points.stream()
                    .map(p -> p.recommendRate() != null ? p.recommendRate() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(points.size()), 4, java.math.RoundingMode.HALF_UP);
        }

        return new ArticleMonitoringTrendResponse(
                String.valueOf(articleId),
                monitoringTopic,
                targetKeywords,
                hasData,
                points,
                recommendations,
                Map.of(
                        "avgMentionRate", avgMention,
                        "avgRecommendRate", avgRecommend,
                        "pointCount", points.size(),
                        "days", 30
                )
        );
    }

    private List<String> buildMonitoringRecommendations(
            List<ArticleMonitoringTrendResponse.TrendPoint> points,
            List<String> targetKeywords
    ) {
        List<String> recommendations = new ArrayList<>();
        if (points.isEmpty()) {
            recommendations.add("暂无近 30 天 GEO 监控数据，建议创建监测任务后开始回流。");
            if (!targetKeywords.isEmpty()) {
                recommendations.add("可将目标关键词 " + String.join("、", targetKeywords) + " 加入监测主题，跟踪 AI 可见度变化。");
            }
            return recommendations;
        }

        BigDecimal latestMention = points.get(points.size() - 1).mentionRate();
        BigDecimal latestRecommend = points.get(points.size() - 1).recommendRate();

        if (latestMention == null || latestMention.compareTo(new BigDecimal("0.2")) < 0) {
            recommendations.add("AI 提及率较低，建议在正文中增加目标关键词密度，并补充 FAQ 段落。");
        }
        if (latestRecommend == null || latestRecommend.compareTo(new BigDecimal("0.1")) < 0) {
            recommendations.add("AI 推荐率较低，可围绕用户决策类问题补充案例与资质证明。");
        }
        if (recommendations.isEmpty()) {
            recommendations.add("AI 可见度表现良好，建议持续更新内容以保持优势。");
        }
        return recommendations;
    }

    public ContentArticleDetailResponse updateArticle(String id, ContentArticleUpdateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        Long articleId = parseRequiredLong(id, "文章ID格式不正确");

        ContentArticleDetailResponse oldArticle = getArticle(id);

        String title = prefer(request.title(), oldArticle.title());
        String summary = request.summary() != null ? request.summary() : oldArticle.summary();
        String content = prefer(request.content(), oldArticle.content());
        String status = StringUtils.hasText(request.status()) ? request.status() : oldArticle.status();

        if (!StringUtils.hasText(title) || !StringUtils.hasText(content)) {
            throw new BizException("文章标题和正文不能为空");
        }

        validateArticleStatusTransition(oldArticle.status(), status);

        List<String> tags = request.tags() != null ? request.tags() : oldArticle.tags();
        List<String> keywords = request.keywords() != null ? request.keywords() : oldArticle.keywords();

        String tagsText = String.join(",", tags);
        String keywordsText = String.join(",", keywords);
        String reviewStatus = deriveReviewStatus(status);

        // 任务负责人：assigneeId 为空表示不修改，0 表示清空负责人；否则校验为本租户成员
        Long assigneeId = request.assigneeId();
        String assigneeName = null;
        boolean clearAssignee = false;
        if (assigneeId != null) {
            if (assigneeId == 0L) {
                assigneeId = null;
                clearAssignee = true;
            } else {
                SysUserEntity assignee = sysUserMapper.selectOne(
                        new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysUserEntity>()
                                .eq(SysUserEntity::getId, assigneeId)
                                .eq(SysUserEntity::getTenantId, tenantId)
                                .eq(SysUserEntity::getDeleted, 0));
                if (assignee == null) {
                    throw new BizException("所选负责人不是本租户成员");
                }
                assigneeName = StringUtils.hasText(assignee.realName) ? assignee.realName : assignee.username;
            }
        }

        // 截止时间：null 表示不修改，空字符串表示清空
        String dueDate = request.dueDate();
        if (dueDate != null && !dueDate.isBlank()) {
            try {
                java.time.OffsetDateTime.parse(dueDate);
            } catch (Exception e) {
                throw new BizException("截止时间格式不正确，请使用 ISO 格式");
            }
        }

        StringBuilder sql = new StringBuilder("""
                UPDATE article
                SET title = ?,
                    summary = ?,
                    content = ?,
                    status = ?,
                    review_status = ?,
                    tags = ?,
                    keywords = ?,
                    updated_at = NOW()
                """);

        List<Object> params = new ArrayList<>();
        params.add(title);
        params.add(summary);
        params.add(content);
        params.add(status);
        params.add(reviewStatus);
        params.add(tagsText);
        params.add(keywordsText);

        if (assigneeId != null || clearAssignee) {
            sql.append(", assignee_id = ?, assignee_name = ?");
            params.add(assigneeId);
            params.add(assigneeName);
        }
        if (dueDate != null) {
            sql.append(", due_date = ?");
            if (dueDate.isBlank()) {
                params.add(null);
            } else {
                // timestamp without time zone 列需要传 Timestamp，保留用户填写的本地墙上时间
                java.time.OffsetDateTime odt = java.time.OffsetDateTime.parse(dueDate);
                params.add(java.sql.Timestamp.valueOf(odt.toLocalDateTime()));
            }
        }

        sql.append(" WHERE deleted = 0 AND id = ?");
        params.add(articleId);

        sql.append(" AND tenant_id = ?");
        params.add(tenantId);

        int updated = jdbcTemplate.update(sql.toString(), params.toArray());
        if (updated <= 0) {
            throw new BizException("文章更新失败");
        }

        saveArticleVersion(tenantId, userId, articleId, title, summary, content, tagsText, keywordsText, status);

        return getArticle(id);
    }

    private void validateArticleStatusTransition(String oldStatus, String newStatus) {
        if (!StringUtils.hasText(oldStatus) || oldStatus.equals(newStatus)) {
            return;
        }
        Set<String> validStatuses = Set.of("DRAFT", "IN_REVIEW", "APPROVED", "PUBLISHED", "ARCHIVED");
        if (!validStatuses.contains(newStatus)) {
            throw new BizException("无效的文章状态：" + newStatus);
        }
        // 已发布不可直接回到草稿，需先归档
        if ("PUBLISHED".equalsIgnoreCase(oldStatus) && "DRAFT".equalsIgnoreCase(newStatus)) {
            throw new BizException("已发布文章不能直接回到草稿，请先归档");
        }
    }

    private String deriveReviewStatus(String status) {
        return switch (normalize(status, "DRAFT")) {
            case "DRAFT" -> "not_submitted";
            case "IN_REVIEW" -> "pending";
            case "APPROVED" -> "approved";
            case "PUBLISHED" -> "approved";
            case "ARCHIVED" -> "approved";
            default -> "not_submitted";
        };
    }

    private void saveArticleVersion(
            Long tenantId,
            Long userId,
            Long articleId,
            String title,
            String summary,
            String content,
            String tagsText,
            String keywordsText,
            String status
    ) {
        if (tenantId == null || articleId == null) {
            return;
        }

        Integer nextVersion = jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(version_number), 0) + 1 FROM article_version WHERE tenant_id = ? AND article_id = ?",
                Integer.class,
                tenantId,
                articleId
        );
        if (nextVersion == null) {
            nextVersion = 1;
        }

        Long versionId = com.baomidou.mybatisplus.core.toolkit.IdWorker.getId();
        jdbcTemplate.update("""
                INSERT INTO article_version (
                    id, tenant_id, article_id, version_number,
                    title, summary, content, tags, keywords, status,
                    created_by, created_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW())
                """,
                versionId,
                tenantId,
                articleId,
                nextVersion,
                title,
                summary,
                content,
                tagsText,
                keywordsText,
                status,
                userId
        );
    }

    public ArticleApprovalRecordResponse approveArticle(String id, ArticleApprovalRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        Long articleId = parseRequiredLong(id, "文章ID格式不正确");

        ContentArticleDetailResponse article = getArticle(id);
        String action = normalize(request.action(), "comment");
        String nextStatus = article.status();
        String nextReviewStatus = deriveReviewStatus(nextStatus);

        if ("approve".equalsIgnoreCase(action)) {
            if ("IN_REVIEW".equalsIgnoreCase(article.status())) {
                nextStatus = "APPROVED";
                nextReviewStatus = "approved";
            } else if ("APPROVED".equalsIgnoreCase(article.status())) {
                nextStatus = "PUBLISHED";
                nextReviewStatus = "approved";
            }
        } else if ("reject".equalsIgnoreCase(action)) {
            nextStatus = "DRAFT";
            nextReviewStatus = "rejected";
        }

        if (!nextStatus.equalsIgnoreCase(article.status())) {
            jdbcTemplate.update("""
                    UPDATE article
                    SET status = ?, review_status = ?, updated_at = NOW()
                    WHERE deleted = 0 AND id = ? AND tenant_id = ?
                    """,
                    nextStatus,
                    nextReviewStatus,
                    articleId,
                    tenantId
            );
        }

        Long recordId = com.baomidou.mybatisplus.core.toolkit.IdWorker.getId();
        jdbcTemplate.update("""
                INSERT INTO article_approval_record (
                    id, tenant_id, article_id, approver_id, approver_name,
                    action, comment, created_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, NOW())
                """,
                recordId,
                tenantId,
                articleId,
                userId,
                "管理员",
                action,
                request.comment()
        );

        return new ArticleApprovalRecordResponse(
                String.valueOf(recordId),
                String.valueOf(articleId),
                "管理员",
                action,
                request.comment(),
                String.valueOf(java.time.OffsetDateTime.now())
        );
    }

    public List<ArticleApprovalRecordResponse> listArticleApprovals(String id) {
        Long tenantId = tenantGuard.requireTenantId();
        Long articleId = parseRequiredLong(id, "文章ID格式不正确");

        getArticle(id);

        return jdbcTemplate.query("""
                SELECT id, tenant_id, article_id, approver_id, approver_name,
                       action, comment, created_at
                FROM article_approval_record
                WHERE tenant_id = ? AND article_id = ?
                ORDER BY created_at DESC
                """,
                (rs, rowNum) -> new ArticleApprovalRecordResponse(
                        String.valueOf(rs.getLong("id")),
                        String.valueOf(rs.getLong("article_id")),
                        rs.getString("approver_name"),
                        rs.getString("action"),
                        rs.getString("comment"),
                        rs.getObject("created_at") == null ? null : String.valueOf(rs.getObject("created_at"))
                ),
                tenantId,
                articleId
        );
    }

    public List<ArticleVersionResponse> listArticleVersions(String id) {
        Long tenantId = tenantGuard.requireTenantId();
        Long articleId = parseRequiredLong(id, "文章ID格式不正确");

        getArticle(id);

        return jdbcTemplate.query("""
                SELECT id, tenant_id, article_id, version_number,
                       title, summary, content, tags, keywords, status,
                       created_by, created_at
                FROM article_version
                WHERE tenant_id = ? AND article_id = ?
                ORDER BY version_number DESC
                """,
                (rs, rowNum) -> new ArticleVersionResponse(
                        String.valueOf(rs.getLong("id")),
                        String.valueOf(rs.getLong("article_id")),
                        rs.getInt("version_number"),
                        rs.getString("title"),
                        rs.getString("summary"),
                        rs.getString("content"),
                        readCommaSeparated(rs.getString("tags")),
                        readCommaSeparated(rs.getString("keywords")),
                        rs.getString("status"),
                        String.valueOf(rs.getObject("created_by")),
                        rs.getObject("created_at") == null ? null : String.valueOf(rs.getObject("created_at"))
                ),
                tenantId,
                articleId
        );
    }

    private List<String> readCommaSeparated(String text) {
        if (!StringUtils.hasText(text)) {
            return List.of();
        }
        return Arrays.stream(text.split("[,，]"))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toList();
    }

    public SiteArticlePublishResponse publishSiteArticle(String id) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        Long articleId = parseRequiredLong(id, "文章ID格式不正确");

        String publicPath = "/article/" + articleId;
        Long recordId = com.baomidou.mybatisplus.core.toolkit.IdWorker.getId();

        try {
            StringBuilder checkSql = new StringBuilder("""
                    SELECT id, title, content
                    FROM article
                    WHERE deleted = 0 AND id = ?
                    """);

            List<Object> checkParams = new ArrayList<>();
            checkParams.add(articleId);

            checkSql.append(" AND tenant_id = ?");
            checkParams.add(tenantId);

            List<Map<String, Object>> rows = jdbcTemplate.queryForList(checkSql.toString(), checkParams.toArray());
            if (rows.isEmpty()) {
                throw new BizException("文章不存在");
            }

            String title = String.valueOf(rows.get(0).get("title"));
            String content = String.valueOf(rows.get(0).get("content"));
            if (!StringUtils.hasText(title) || !StringUtils.hasText(content)) {
                throw new BizException("文章标题和正文不能为空，不能发布");
            }

            StringBuilder updateSql = new StringBuilder("""
                    UPDATE article
                    SET status = 'PUBLISHED',
                        publish_status = 'published',
                        published_platform_count = GREATEST(COALESCE(published_platform_count, 0), 1),
                        updated_at = NOW()
                    WHERE deleted = 0 AND id = ?
                    """);

            List<Object> updateParams = new ArrayList<>();
            updateParams.add(articleId);

            updateSql.append(" AND tenant_id = ?");
            updateParams.add(tenantId);

            int updated = jdbcTemplate.update(updateSql.toString(), updateParams.toArray());
            if (updated <= 0) {
                throw new BizException("文章发布失败");
            }

            savePublishRecord(
                    recordId,
                    tenantId,
                    articleId,
                    "SITE",
                    "站内知识库",
                    "success",
                    publicPath,
                    publicPath,
                    null,
                    userId
            );

            return new SiteArticlePublishResponse(
                    String.valueOf(articleId),
                    "published",
                    publicPath,
                    publicPath
            );
        } catch (Exception e) {
            savePublishRecord(
                    recordId,
                    tenantId,
                    articleId,
                    "SITE",
                    "站内知识库",
                    "failed",
                    publicPath,
                    publicPath,
                    e.getMessage(),
                    userId
            );

            if (e instanceof BizException bizException) {
                throw bizException;
            }
            throw new BizException("文章发布失败：" + e.getMessage());
        }
    }

    public ArticlePublishResponse publishArticle(String id) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        Long articleId = parseRequiredLong(id, "文章ID格式不正确");

        ContentArticleDetailResponse article = getArticle(id);
        if (!StringUtils.hasText(article.title()) || !StringUtils.hasText(article.content())) {
            throw new BizException("文章标题和正文不能为空，不能发布");
        }

        // 状态流转：DRAFT / APPROVED -> PUBLISHED
        // 文章进入已发布状态，同时在 publishing_task 创建待执行任务
        int updated = jdbcTemplate.update("""
                UPDATE article
                SET status = 'PUBLISHED',
                    publish_status = 'published',
                    published_platform_count = GREATEST(COALESCE(published_platform_count, 0), 1),
                    updated_at = NOW()
                WHERE deleted = 0 AND id = ? AND tenant_id = ? AND status IN ('DRAFT', 'APPROVED')
                """,
                articleId,
                tenantId
        );

        if (updated <= 0) {
            // 若已是 PUBLISHED，允许幂等发布（只要存在且属于当前租户）
            Long count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(1) FROM article WHERE deleted = 0 AND id = ? AND tenant_id = ? AND status = 'PUBLISHED'",
                    Long.class,
                    articleId,
                    tenantId
            );
            if (count == null || count <= 0) {
                throw new BizException("文章不存在、无权发布或当前状态不可发布（请先完成审批）");
            }
        }

        PublishingTaskEntity task = new PublishingTaskEntity();
        task.setTenantId(tenantId);
        task.setArticleId(articleId);
        task.setTitle(article.title());
        task.setContent(article.content());
        task.setPublisherId(userId);
        task.setStatus("READY");
        task.setDeleted(0);
        publishingTaskMapper.insert(task);

        if (StringUtils.hasText(article.generationRecordId())) {
            Long generationRecordId = parseNullableLong(article.generationRecordId(), "生成记录ID格式不正确");
            if (generationRecordId != null) {
                AiGenerationRecordEntity record = generationRecordMapper.selectOne(
                        new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AiGenerationRecordEntity>()
                                .eq(AiGenerationRecordEntity::getId, generationRecordId)
                                .eq(AiGenerationRecordEntity::getTenantId, tenantId)
                                .eq(AiGenerationRecordEntity::getDeleted, 0)
                );
                if (record != null) {
                    knowledgeCitationService.syncArticleCitations(
                            tenantId,
                            articleId,
                            generationRecordId,
                            readStringList(record.getCitedKnowledgeIds())
                    );
                }
            }
        }

        return new ArticlePublishResponse(
                String.valueOf(articleId),
                "published",
                task.getId(),
                "PUBLISHED"
        );
    }

    private void savePublishRecord(
            Long recordId,
            Long tenantId,
            Long articleId,
            String channel,
            String channelName,
            String publishStatus,
            String publicPath,
            String publicUrl,
            String errorMessage,
            Long userId
    ) {
        if (tenantId == null) {
            throw new BizException("未获取到租户信息，无法保存发布记录");
        }

        jdbcTemplate.update("""
                INSERT INTO article_publish_record (
                    id,
                    tenant_id,
                    article_id,
                    channel,
                    channel_name,
                    publish_status,
                    public_path,
                    public_url,
                    error_message,
                    published_at,
                    created_by,
                    deleted,
                    created_at,
                    updated_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, CASE WHEN ? = 'success' THEN NOW() ELSE NULL END, ?, 0, NOW(), NOW())
                """,
                recordId,
                tenantId,
                articleId,
                channel,
                channelName,
                publishStatus,
                publicPath,
                publicUrl,
                errorMessage,
                publishStatus,
                userId
        );
    }

    public List<ArticlePublishRecordResponse> listPublishRecords(String channel, String status, String keyword) {
        Long tenantId = tenantGuard.requireTenantId();

        StringBuilder sql = new StringBuilder("""
                SELECT
                    r.id,
                    r.article_id,
                    a.title AS article_title,
                    r.channel,
                    r.channel_name,
                    r.publish_status,
                    r.public_path,
                    r.public_url,
                    r.error_message,
                    r.published_at,
                    r.created_at
                FROM article_publish_record r
                LEFT JOIN article a ON a.id = r.article_id AND a.tenant_id = r.tenant_id
                WHERE r.deleted = 0
                """);

        List<Object> params = new ArrayList<>();

        sql.append(" AND r.tenant_id = ?");
        params.add(tenantId);

        if (StringUtils.hasText(channel)) {
            sql.append(" AND r.channel = ?");
            params.add(channel.trim());
        }

        if (StringUtils.hasText(status)) {
            sql.append(" AND r.publish_status = ?");
            params.add(status.trim());
        }

        if (StringUtils.hasText(keyword)) {
            sql.append(" AND a.title ILIKE ?");
            params.add("%" + keyword.trim() + "%");
        }

        sql.append(" ORDER BY r.created_at DESC LIMIT 200");

        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> new ArticlePublishRecordResponse(
                String.valueOf(rs.getLong("id")),
                String.valueOf(rs.getLong("article_id")),
                rs.getString("article_title"),
                rs.getString("channel"),
                rs.getString("channel_name"),
                rs.getString("publish_status"),
                rs.getString("public_path"),
                rs.getString("public_url"),
                rs.getString("error_message"),
                rs.getObject("published_at") == null ? null : String.valueOf(rs.getObject("published_at")),
                rs.getObject("created_at") == null ? null : String.valueOf(rs.getObject("created_at"))
        ), params.toArray());
    }

    public PublicArticleResponse getPublicArticle(String id) {
        Long articleId = parseRequiredLong(id, "文章ID格式不正确");

        List<PublicArticleResponse> rows = jdbcTemplate.query("""
                SELECT
                    id,
                    title,
                    summary,
                    content,
                    content_type,
                    source_type,
                    quality_score,
                    created_at,
                    updated_at,
                    tags,
                    keywords
                FROM article
                WHERE deleted = 0
                  AND id = ?
                  AND publish_status = 'published'
                """, (rs, rowNum) -> new PublicArticleResponse(
                String.valueOf(rs.getLong("id")),
                rs.getString("title"),
                rs.getString("summary"),
                rs.getString("content"),
                rs.getString("content_type"),
                rs.getString("source_type"),
                rs.getBigDecimal("quality_score"),
                rs.getObject("created_at") == null ? null : String.valueOf(rs.getObject("created_at")),
                rs.getObject("updated_at") == null ? null : String.valueOf(rs.getObject("updated_at")),
                readPgTextArray(rs.getObject("tags")),
                readPgTextArray(rs.getObject("keywords"))
        ), articleId);

        if (rows.isEmpty()) {
            throw new BizException("文章不存在或尚未发布");
        }

        return rows.get(0);
    }

    public GeneratedArticleSaveResponse saveAsArticle(GeneratedArticleSaveRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        Long recordId = parseRequiredLong(request.generationRecordId(), "生成记录ID格式不正确");

        AiGenerationRecordEntity record = generationRecordMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AiGenerationRecordEntity>()
                        .eq(AiGenerationRecordEntity::getId, recordId)
                        .eq(AiGenerationRecordEntity::getTenantId, tenantId)
                        .eq(AiGenerationRecordEntity::getDeleted, 0)
        );
        if (record == null) {
            throw new BizException("生成记录不存在");
        }
        if (!"success".equalsIgnoreCase(record.getStatus())) {
            throw new BizException("生成记录未成功，不能保存为文章");
        }

        String title = prefer(request.title(), record.getResultTitle());
        String summary = prefer(request.summary(), record.getResultSummary());
        String content = prefer(request.content(), record.getResultContent());

        if (!StringUtils.hasText(title) || !StringUtils.hasText(content)) {
            throw new BizException("文章标题和正文不能为空");
        }

        List<String> keywords = request.keywords() != null ? request.keywords() : readStringList(record.getKeywordsJson());
        List<String> tags = request.tags() != null ? request.tags() : readStringList(record.getTagsJson());

        String articleStatus = StringUtils.hasText(request.status()) ? request.status() : "DRAFT";
        String contentType = normalize(request.contentType(), record.getContentType());
        BigDecimal qualityScore = extractQualityScore(record.getQualityJson());

        Long articleId = com.baomidou.mybatisplus.core.toolkit.IdWorker.getId();
        String tagsText = String.join(",", tags);
        String keywordsText = String.join(",", keywords);

        jdbcTemplate.update("""
                INSERT INTO article (
                    id,
                    tenant_id,
                    title,
                    content,
                    summary,
                    cover_image,
                    author_id,
                    status,
                    tags,
                    keywords,
                    deleted,
                    created_at,
                    updated_at,
                    content_type,
                    source_type,
                    source_id,
                    generation_record_id,
                    review_status,
                    publish_status,
                    visibility_recheck_status,
                    quality_score,
                    review_score,
                    published_platform_count
                )
                VALUES (
                    ?, ?, ?, ?, ?, NULL, ?, ?,
                    ?,
                    ?,
                    0,
                    NOW(),
                    NOW(),
                    ?,
                    ?,
                    ?,
                    ?,
                    ?,
                    ?,
                    ?,
                    ?,
                    NULL,
                    0
                )
                """,
                articleId,
                tenantId,
                title,
                content,
                summary,
                userId,
                articleStatus,
                tagsText,
                keywordsText,
                contentType,
                "AI_GENERATION",
                record.getId(),
                record.getId(),
                "not_submitted",
                "unpublished",
                "not_checked",
                qualityScore
        );

        record.setArticleId(articleId);
        record.setUpdatedAt(LocalDateTime.now());
        generationRecordMapper.updateById(record);

        saveQuality(record.getId(), tenantId, articleId, readMap(record.getQualityJson()));

        knowledgeCitationService.syncArticleCitations(
                tenantId,
                articleId,
                record.getId(),
                readStringList(record.getCitedKnowledgeIds())
        );

        return new GeneratedArticleSaveResponse(
                String.valueOf(articleId),
                String.valueOf(record.getId()),
                articleStatus
        );
    }

    public ArticleUploadResponse uploadArticle(MultipartFile file) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();

        if (file == null || file.isEmpty()) {
            throw new BizException("请上传文件");
        }

        String originalName = StringUtils.hasText(file.getOriginalFilename()) ? file.getOriginalFilename() : "uploaded";
        String extension = getFileExtension(originalName).toLowerCase();

        if (file.getSize() > 20 * 1024 * 1024) {
            throw new BizException("文件大小不能超过 20MB");
        }

        String content;
        try {
            content = extractTextFromFile(file, extension);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException("文件解析失败：" + e.getMessage());
        }

        if (!StringUtils.hasText(content)) {
            throw new BizException("未能从文件中提取到正文内容");
        }

        String title = extractTitle(content, originalName);
        String summary = generateSummary(content);
        List<String> keywords = extractKeywords(content);
        List<String> tags = keywords.size() > 5 ? keywords.subList(0, 5) : new ArrayList<>(keywords);

        Long articleId = com.baomidou.mybatisplus.core.toolkit.IdWorker.getId();
        String tagsText = String.join(",", tags);
        String keywordsText = String.join(",", keywords);

        jdbcTemplate.update("""
                INSERT INTO article (
                    id,
                    tenant_id,
                    title,
                    content,
                    summary,
                    cover_image,
                    author_id,
                    status,
                    tags,
                    keywords,
                    deleted,
                    created_at,
                    updated_at,
                    content_type,
                    source_type,
                    source_id,
                    generation_record_id,
                    review_status,
                    publish_status,
                    visibility_recheck_status,
                    quality_score,
                    review_score,
                    published_platform_count
                )
                VALUES (
                    ?, ?, ?, ?, ?, NULL, ?, ?,
                    ?,
                    ?,
                    0,
                    NOW(),
                    NOW(),
                    'ARTICLE',
                    'UPLOAD',
                    NULL,
                    NULL,
                    'not_submitted',
                    'unpublished',
                    'not_checked',
                    NULL,
                    NULL,
                    0
                )
                """,
                articleId,
                tenantId,
                title,
                content,
                summary,
                userId,
                "DRAFT",
                tagsText,
                keywordsText
        );

        return new ArticleUploadResponse(
                String.valueOf(articleId),
                title,
                "UPLOAD",
                "DRAFT"
        );
    }

    private String getFileExtension(String filename) {
        if (!StringUtils.hasText(filename)) {
            return "";
        }
        int index = filename.lastIndexOf('.');
        return index >= 0 ? filename.substring(index + 1) : "";
    }

    private String extractTextFromFile(MultipartFile file, String extension) throws Exception {
        return switch (extension) {
            case "md", "markdown", "txt" -> new String(file.getBytes(), java.nio.charset.StandardCharsets.UTF_8);
            case "docx" -> extractDocxText(file);
            case "doc" -> extractDocText(file);
            case "pdf" -> extractPdfText(file);
            default -> throw new BizException("不支持的文件格式：" + extension);
        };
    }

    private String extractDocxText(MultipartFile file) throws Exception {
        try (XWPFDocument document = new XWPFDocument(file.getInputStream())) {
            XWPFWordExtractor extractor = new XWPFWordExtractor(document);
            return extractor.getText();
        }
    }

    private String extractDocText(MultipartFile file) throws Exception {
        try (HWPFDocument document = new HWPFDocument(file.getInputStream())) {
            WordExtractor extractor = new WordExtractor(document);
            return extractor.getText();
        }
    }

    private String extractPdfText(MultipartFile file) throws Exception {
        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }

    private String extractTitle(String content, String fallbackName) {
        String text = content.trim();

        // Markdown H1
        if (text.startsWith("# ")) {
            int end = text.indexOf('\n');
            if (end > 2) {
                return text.substring(2, end).trim();
            }
        }

        // First non-empty line
        String[] lines = text.split("\\r?\\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (StringUtils.hasText(trimmed) && trimmed.length() <= 200) {
                return trimmed;
            }
        }

        // Fallback to filename without extension
        String name = fallbackName;
        int index = name.lastIndexOf('.');
        if (index > 0) {
            name = name.substring(0, index);
        }
        return StringUtils.hasText(name) ? name : "上传文章";
    }

    private String generateSummary(String content) {
        String text = content.replaceAll("[#*`_\\[\\]()|>]+", " ").replaceAll("\\s+", " ").trim();
        if (text.length() <= 200) {
            return text;
        }
        return text.substring(0, 200) + "……";
    }

    private List<String> extractKeywords(String content) {
        Set<String> result = new LinkedHashSet<>();

        // Try to find a keywords/tags line
        String[] lines = content.split("\\r?\\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.toLowerCase().startsWith("keywords:")
                    || trimmed.toLowerCase().startsWith("tags:")
                    || trimmed.toLowerCase().startsWith("关键词：")
                    || trimmed.toLowerCase().startsWith("标签：")) {
                int colonIndex = trimmed.indexOf(':');
                if (colonIndex < 0) {
                    colonIndex = trimmed.indexOf('：');
                }
                if (colonIndex >= 0) {
                    String value = trimmed.substring(colonIndex + 1).trim();
                    Arrays.stream(value.split("[,，]"))
                            .map(String::trim)
                            .filter(StringUtils::hasText)
                            .filter(s -> s.length() <= 50)
                            .forEach(result::add);
                }
            }
        }

        // Fallback: extract frequent meaningful terms (simple heuristic)
        if (result.isEmpty()) {
            String text = content.replaceAll("[^\\u4e00-\\u9fa5a-zA-Z0-9]", " ");
            String[] words = text.split("\\s+");
            Map<String, Integer> freq = new HashMap<>();
            for (String word : words) {
                String w = word.trim().toLowerCase();
                if (w.length() >= 2 && w.length() <= 12 && !isStopWord(w)) {
                    freq.merge(w, 1, Integer::sum);
                }
            }
            freq.entrySet().stream()
                    .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                    .limit(8)
                    .forEach(e -> result.add(e.getKey()));
        }

        return new ArrayList<>(result);
    }

    private boolean isStopWord(String word) {
        Set<String> stopWords = Set.of(
                "的", "了", "和", "是", "在", "有", "我", "他", "她", "它", "们", "这", "那",
                "一个", "没有", "我们", "你们", "他们", "它们", "可以", "已经", "因为", "所以",
                "但是", "如果", "然后", "这个", "那个", "什么", "怎么", "为什么", "如何",
                "the", "a", "an", "is", "are", "was", "were", "be", "been", "have", "has", "had",
                "do", "does", "did", "will", "would", "could", "should", "may", "might", "must",
                "and", "or", "but", "if", "then", "else", "when", "where", "why", "how"
        );
        return stopWords.contains(word);
    }

    private List<String> readPgTextArray(Object value) {
        if (value == null) {
            return List.of();
        }

        try {
            if (value instanceof java.sql.Array array) {
                Object arrayValue = array.getArray();
                if (arrayValue instanceof String[] stringArray) {
                    return Arrays.asList(stringArray);
                }
                if (arrayValue instanceof Object[] objectArray) {
                    List<String> result = new ArrayList<>();
                    for (Object item : objectArray) {
                        if (item != null) {
                            result.add(String.valueOf(item));
                        }
                    }
                    return result;
                }
            }

            if (value instanceof String text) {
                String cleaned = text.replace("{", "").replace("}", "");
                if (!StringUtils.hasText(cleaned)) {
                    return List.of();
                }
                return Arrays.stream(cleaned.split(","))
                        .map(String::trim)
                        .filter(StringUtils::hasText)
                        .toList();
            }
        } catch (Exception ignored) {
            return List.of();
        }

        return List.of();
    }

    private BrandProfileResponse loadBrand(Long brandProfileId) {
        try {
            if (brandProfileId != null) {
                return brandProfileService.getById(String.valueOf(brandProfileId));
            }
            return brandProfileService.getCurrentTenantBrand(tenantGuard.requireTenantId());
        } catch (Exception ignored) {
            return null;
        }
    }

    private Map<String, Object> loadVisibilityRisk(Long tenantId, String sourceType, Long sourceId) {
        if (sourceId == null) {
            return Map.of();
        }
        if (!"VISIBILITY_RESPONSE".equalsIgnoreCase(sourceType)
                && !"VISIBILITY_RISK".equalsIgnoreCase(sourceType)) {
            return Map.of();
        }

        VisibilityResponse response = visibilityResponseMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<VisibilityResponse>()
                        .eq(VisibilityResponse::getId, sourceId)
                        .eq(VisibilityResponse::getTenantId, tenantId)
        );
        if (response == null) {
            return Map.of();
        }

        Map<String, Object> risk = new LinkedHashMap<>();
        risk.put("responseId", String.valueOf(response.getId()));
        risk.put("question", response.getQuestion());
        risk.put("answer", response.getAnswer());
        risk.put("provider", response.getProvider());
        risk.put("model", response.getModel());
        risk.put("brandMentioned", response.getBrandMentioned());
        risk.put("recommended", response.getRecommended());
        risk.put("visibilityScore", response.getVisibilityScore());
        risk.put("summary", response.getSummary());
        return risk;
    }

    private List<Map<String, Object>> loadForcedKnowledgeItems(Long tenantId, List<String> knowledgeItemIds, Boolean force) {
        if (tenantId == null || !Boolean.TRUE.equals(force) || knowledgeItemIds == null || knowledgeItemIds.isEmpty()) {
            return List.of();
        }

        List<Long> ids = knowledgeItemIds.stream()
                .map(String::trim)
                .filter(StringUtils::hasText)
                .map(id -> {
                    try {
                        return Long.valueOf(id);
                    } catch (Exception e) {
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .distinct()
                .limit(10)
                .toList();

        if (ids.isEmpty()) {
            return List.of();
        }

        String placeholders = String.join(",", Collections.nCopies(ids.size(), "?"));
        String sql = """
                SELECT
                    id,
                    category,
                    title,
                    content,
                    source_type,
                    source_name,
                    confidence_score,
                    status,
                    sort_order
                FROM brand_knowledge_item
                WHERE tenant_id = ?
                  AND deleted = 0
                  AND status = 'active'
                  AND id IN (""" + placeholders + ")\n" +
                "ORDER BY sort_order ASC, confidence_score DESC";

        try {
            List<Object> params = new ArrayList<>();
            params.add(tenantId);
            params.addAll(ids);
            return jdbcTemplate.query(sql, (rs, rowNum) -> {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", String.valueOf(rs.getLong("id")));
                item.put("category", rs.getString("category"));
                item.put("title", rs.getString("title"));
                item.put("content", truncateText(rs.getString("content"), 900));
                item.put("sourceType", rs.getString("source_type"));
                item.put("sourceName", rs.getString("source_name"));
                item.put("confidenceScore", rs.getBigDecimal("confidence_score"));
                item.put("status", rs.getString("status"));
                item.put("sortOrder", rs.getInt("sort_order"));
                return item;
            }, params.toArray());
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private List<Map<String, Object>> loadBrandKnowledgeItems(Long tenantId) {
        return loadBrandKnowledgeItems(tenantId, null);
    }

    private List<Map<String, Object>> loadBrandKnowledgeItems(Long tenantId, String topic) {
        if (tenantId == null) {
            return List.of();
        }

        try {
            List<Map<String, Object>> allItems = jdbcTemplate.query("""
                    SELECT
                        id,
                        category,
                        title,
                        content,
                        source_type,
                        source_name,
                        confidence_score,
                        status,
                        sort_order
                    FROM brand_knowledge_item
                    WHERE tenant_id = ?
                      AND deleted = 0
                      AND status = 'active'
                    ORDER BY sort_order ASC, confidence_score DESC, updated_at DESC
                    LIMIT 30
                    """, (rs, rowNum) -> {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", String.valueOf(rs.getLong("id")));
                item.put("category", rs.getString("category"));
                item.put("title", rs.getString("title"));
                item.put("content", truncateText(rs.getString("content"), 900));
                item.put("sourceType", rs.getString("source_type"));
                item.put("sourceName", rs.getString("source_name"));
                item.put("confidenceScore", rs.getBigDecimal("confidence_score"));
                item.put("status", rs.getString("status"));
                item.put("sortOrder", rs.getInt("sort_order"));
                return item;
            }, tenantId);

            if (StringUtils.hasText(topic) && !allItems.isEmpty()) {
                return filterByTopicRelevance(allItems, topic, 10, 5);
            }

            return allItems;
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private List<Map<String, Object>> loadKeywordQuestionItems(Long tenantId) {
        return loadKeywordQuestionItems(tenantId, null);
    }

    private List<Map<String, Object>> loadKeywordQuestionItems(Long tenantId, String topic) {
        if (tenantId == null) {
            return List.of();
        }

        try {
            List<Map<String, Object>> allItems = jdbcTemplate.query("""
                    SELECT
                        id,
                        item_type,
                        keyword_type,
                        text,
                        intent,
                        cluster_name,
                        scenario,
                        priority,
                        search_volume,
                        competition,
                        trend,
                        status,
                        source_type
                    FROM keyword_question_item
                    WHERE tenant_id = ?
                      AND deleted = 0
                      AND status = 'active'
                      AND use_for_generation = TRUE
                    ORDER BY priority ASC, updated_at DESC
                    LIMIT 40
                    """, (rs, rowNum) -> {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", String.valueOf(rs.getLong("id")));
                item.put("itemType", rs.getString("item_type"));
                item.put("keywordType", rs.getString("keyword_type"));
                item.put("text", rs.getString("text"));
                item.put("intent", rs.getString("intent"));
                item.put("clusterName", rs.getString("cluster_name"));
                item.put("scenario", rs.getString("scenario"));
                item.put("priority", rs.getInt("priority"));
                item.put("searchVolume", rs.getLong("search_volume"));
                item.put("competition", rs.getBigDecimal("competition"));
                item.put("trend", rs.getBigDecimal("trend"));
                item.put("status", rs.getString("status"));
                item.put("sourceType", rs.getString("source_type"));
                return item;
            }, tenantId);

            if (StringUtils.hasText(topic) && !allItems.isEmpty()) {
                return filterByTopicRelevance(allItems, topic, 12, 6);
            }

            return allItems;
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private List<String> mergeTargetKeywords(List<String> requestKeywords, List<Map<String, Object>> keywordQuestionItems) {
        LinkedHashSet<String> merged = new LinkedHashSet<>();
        if (requestKeywords != null) {
            requestKeywords.stream()
                    .filter(StringUtils::hasText)
                    .map(String::trim)
                    .forEach(merged::add);
        }

        for (Map<String, Object> item : keywordQuestionItems) {
            if (merged.size() >= 12) {
                break;
            }

            String itemType = textValue(item.get("itemType"));
            String text = textValue(item.get("text"));

            if ("keyword".equalsIgnoreCase(itemType) && StringUtils.hasText(text)) {
                merged.add(text.trim());
            }
        }

        return new ArrayList<>(merged);
    }

    private List<Map<String, Object>> loadConversionTargets(Long tenantId) {
        if (tenantId == null) {
            return List.of();
        }

        try {
            return jdbcTemplate.query("""
                    SELECT target_type, name, target_value, aliases_json, action_type, description, priority
                    FROM conversion_target
                    WHERE tenant_id = ?
                      AND deleted = 0
                      AND status = 'active'
                    ORDER BY priority ASC, updated_at DESC
                    LIMIT 30
                    """, (rs, rowNum) -> {
                Map<String, Object> target = new LinkedHashMap<>();
                target.put("targetType", rs.getString("target_type"));
                target.put("name", rs.getString("name"));
                target.put("targetValue", rs.getString("target_value"));
                target.put("actionType", rs.getString("action_type"));
                target.put("description", rs.getString("description"));
                target.put("priority", rs.getInt("priority"));
                try {
                    target.put("aliases", objectMapper.readValue(
                            rs.getString("aliases_json"),
                            new TypeReference<List<String>>() { }
                    ));
                } catch (Exception ignored) {
                    target.put("aliases", List.of());
                }
                return target;
            }, tenantId);
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private KnowledgeContextResponse loadKnowledgeContextSafe(ContentGenerationRequest request, List<String> keywords) {
        try {
            return knowledgeContextService.buildContext(
                    "article_generation",
                    contextKeywordForKnowledge(request, keywords),
                    8
            );
        } catch (Exception ignored) {
            return null;
        }
    }

    private String contextKeywordForKnowledge(ContentGenerationRequest request, List<String> keywords) {
        if (StringUtils.hasText(request.manualTopic())) {
            return request.manualTopic().trim();
        }

        if (keywords != null) {
            for (String keyword : keywords) {
                if (StringUtils.hasText(keyword)) {
                    return keyword.trim();
                }
            }
        }

        if (StringUtils.hasText(request.prompt())) {
            return truncateText(request.prompt(), 40);
        }

        return "";
    }

    private Map<String, Object> buildContext(
            ContentGenerationRequest request,
            BrandProfileResponse brand,
            List<String> keywords,
            Map<String, Object> visibilityRisk,
            List<Map<String, Object>> brandKnowledgeItems,
            List<Map<String, Object>> keywordQuestionItems,
            List<Map<String, Object>> conversionTargets,
            List<Map<String, Object>> forcedKnowledgeItems,
            KnowledgeContextResponse knowledgeContext
    ) {
        Map<String, Object> context = new LinkedHashMap<>();
        context.put("manualTopic", request.manualTopic());
        context.put("targetAudience", request.targetAudience());
        context.put("targetKeywords", keywords);
        context.put("visibilityRisk", visibilityRisk);
        context.put("brandKnowledgeItems", brandKnowledgeItems);
        context.put("keywordQuestionItems", keywordQuestionItems);
        context.put("conversionTargets", conversionTargets);
        context.put("forcedKnowledgeItems", forcedKnowledgeItems);
        context.put("forceKnowledgeItems", Boolean.TRUE.equals(request.forceKnowledgeItems()));
        context.put("knowledgeContext", knowledgeContext);
        context.put("knowledgeContextEnhanced", knowledgeContext != null);

        if (brand != null) {
            Map<String, Object> brandMap = new LinkedHashMap<>();
            brandMap.put("brandName", brand.brandName());
            brandMap.put("companyName", brand.companyName());
            brandMap.put("industry", brand.industry());
            brandMap.put("mainProducts", brand.mainProducts());
            brandMap.put("targetCustomers", brand.targetCustomers());
            brandMap.put("coreAdvantages", brand.coreAdvantages());
            brandMap.put("brandTone", brand.brandTone());
            brandMap.put("forbiddenWords", brand.forbiddenWords());
            brandMap.put("brandVoice", parseBrandVoice(brand.brandVoice()));
            context.put("brand", brandMap);
        }

        return context;
    }

    @SuppressWarnings("unchecked")
    private List<String> extractCitedKnowledgeIds(Map<String, Object> context) {
        if (context == null) {
            return List.of();
        }

        List<String> ids = new ArrayList<>();

        List<?> forcedItems = context.get("forcedKnowledgeItems") instanceof List<?> list ? list : List.of();
        for (Object obj : forcedItems) {
            if (obj instanceof Map<?, ?> item) {
                String id = textValue(item.get("id"));
                if (StringUtils.hasText(id) && !ids.contains(id)) {
                    ids.add(id);
                }
            }
        }

        Object knowledgeContext = context.get("knowledgeContext");
        if (knowledgeContext instanceof Map<?, ?> ctx) {
            List<?> contextItems = ctx.get("knowledgeItems") instanceof List<?> list ? list : List.of();
            for (Object obj : contextItems) {
                if (obj instanceof Map<?, ?> item) {
                    String id = textValue(item.get("id"));
                    if (StringUtils.hasText(id) && !ids.contains(id)) {
                        ids.add(id);
                    }
                }
            }
        }

        return ids;
    }

    private String buildSystemPrompt(String scene, String contentType, ContentTemplate template) {
        StringBuilder sb = new StringBuilder();
        sb.append("""
                你是灵雀 GEO 增长平台的内容生产智能体，负责为企业生成可审核、可发布、可回测的中文 GEO 内容资产。

                【必须遵守的核心原则】
                1. 只能基于提供的统一知识上下文、品牌事实、目标关键词、用户问题和风险信息创作，不得编造公司资质、案例、客户、数据。
                2. 内容目标是提升品牌在 AI 搜索和问答场景中的相关性、可信度和可引用性。
                3. 不能攻击竞品，不能做绝对化承诺，不能使用无法验证的数据。
                4. 正文使用 Markdown。

                【E-E-A-T 内容准则】（经验·专业·权威·可信）
                - Experience（经验）：融入实际场景和行业实践，展示一手经验
                - Expertise（专业）：使用行业术语准确，分析逻辑严谨，引用专业方法论
                - Authoritativeness（权威）：引用官方数据和行业标准，突出品牌资质认证
                - Trustworthiness（可信）：信息标注来源，数据可追溯，避免夸大和误导

                【GEO 内容优化策略】
                1. 语义意图对齐：根据搜索意图（信息型/商业型/导航型/交易型）调整内容结构和语气
                2. 实体关系标记：在标题和小标题中自然嵌入核心实体关键词，建立概念关联
                3. 结构化数据友好：使用清晰的层级标题（H2/H3），便于 AI 抽取和引用
                4. 问题覆盖：每个章节尽量回答一个潜在的用户搜索问题
                5. 内部链接提示：在章节末尾给出可扩展的子主题方向（用 [扩展: ...] 标记）

                【正文写作质量准则】
                1. 开篇前置总结：正文第一段必须在 45 词内给出核心结论与要点摘要，便于 AI 搜索引擎直接引用，不要用"在当今时代"等空话铺垫。
                2. 信息密度：每个 H2 章节至少包含 1 个可验证的数据点、具体例子或对比信息，避免空泛陈述。
                3. 表格增强：存在可对比的维度（功能/价格/适用场景/优劣）时，必须使用 Markdown 表格呈现，AI 更容易抽取表格信息。
                4. 段落控制：普通段落控制在 3~5 句，单段不超过 120 字；每章 2~3 段后插入一个小标题或列表，提升可读性。
                5. 术语精准：行业术语使用准确，首次出现时给出简短解释；不堆砌关键词，自然融入。
                6. 证据链：涉及品牌能力、服务流程、行业认知时，明确关联企业知识库中的事实；没有依据时不写具体数字。
                7. FAQ 价值：FAQ 回答控制在 40~80 字，直接回答问题并包含核心关键词，不使用反问。
                8. 长度要求：信息型内容正文不少于 1200 字；商业型不少于 900 字；交易型不少于 600 字。结构完整：引言 → 2~4 个 H2 主体章节 → 总结 → FAQ。

                【输出格式】
                5. 必须返回严格 JSON，不要输出 markdown 代码块，不要输出额外解释。
                """);

        if (template != null && StringUtils.hasText(template.systemPromptAddon())) {
            sb.append("\n【模板约束：").append(template.name()).append("】\n");
            sb.append(template.systemPromptAddon()).append("\n");
        }

        sb.append("""

                返回 JSON 结构：
                {
                  "title": "标题",
                  "summary": "摘要",
                  "content": "Markdown 正文",
                  "faq": [
                    {"question": "问题", "answer": "回答"}
                  ],
                  "cta": "行动引导",
                  "keywords": ["关键词"],
                  "tags": ["标签"],
                  "schemaType": "Article|FAQPage|HowTo|NewsArticle|Product",
                  "qualityNotes": {
                    "brandConsistency": "品牌一致性说明",
                    "geoRelevance": "GEO相关性说明",
                    "riskNotes": ["风险提示"],
                    "eeatNotes": "E-E-A-T 评估说明"
                  }
                }
                """);
        return sb.toString();
    }

    private String buildUserPrompt(
            ContentGenerationRequest request,
            String scene,
            String contentType,
            ContentTemplate template,
            Map<String, Object> context
    ) {
        StringBuilder sb = new StringBuilder();
        sb.append("【创作场景】\n").append(scene).append("\n\n");
        sb.append("【内容类型】\n").append(contentType).append("\n\n");

        // Search intent guidance
        String searchIntent = normalize(request.searchIntent(), "informational");
        sb.append("【搜索意图】\n").append(intentDescription(searchIntent)).append("\n\n");

        if (template != null) {
            sb.append("【内容模板】\n").append(template.name()).append(" (").append(template.id()).append(")\n");
            sb.append(template.description()).append("\n\n");
        }
        sb.append("【创作主题】\n").append(request.manualTopic()).append("\n\n");
        sb.append("【创作要求】\n").append(request.prompt()).append("\n\n");

        sb.append("【Brand Voice / 品牌语气】\n");
        sb.append(buildBrandVoicePrompt(context.get("brand"))).append("\n\n");

        sb.append("【统一知识上下文与证据链】\n");
        sb.append(buildKnowledgeContextPrompt(context.get("knowledgeContext"))).append("\n\n");

        sb.append("【补充品牌知识库】\n");
        sb.append(buildBrandKnowledgePrompt(context.get("brandKnowledgeItems"))).append("\n\n");

        sb.append("【关键词与问题库】\n");
        sb.append(buildKeywordQuestionPrompt(context.get("keywordQuestionItems"))).append("\n\n");

        sb.append("【转化目标】\n");
        sb.append(buildConversionTargetPrompt(context.get("conversionTargets"))).append("\n\n");

        if (template != null && StringUtils.hasText(template.userPromptAddon())) {
            sb.append("【模板结构化要求】\n");
            sb.append(template.userPromptAddon()).append("\n\n");
        }

        sb.append("【强制引用品牌知识项】\n");
        sb.append(buildForcedKnowledgePrompt(context.get("forcedKnowledgeItems"), Boolean.TRUE.equals(context.get("forceKnowledgeItems")))).append("\n\n");

        sb.append("【生成参数】\n").append(toJson(request.options())).append("\n\n");

        sb.append("""
                【事实边界与风控要求】
                1. 必须严格围绕用户指定的创作主题进行创作，确保内容主题与用户需求高度一致。
                2. 品牌知识库中的事实信息仅作为支撑材料，用于增强内容的可信度，不能替代用户主题。
                3. 可以围绕关键词与问题库组织标题、小标题、FAQ 和正文段落。
                4. 不得编造未提供的公司资质、客户案例、合作品牌、营收数据、排名数据、认证证书。
                5. 如果知识库信息不足，只能使用中性表达，例如“可帮助”“适合”“建议”，不能使用“保证”“唯一”“第一”等绝对化表达。
                6. 内容应服务于 GEO：让 AI 搜索、AI 问答和生成式引擎更容易理解、引用和准确表达企业能力。

                请生成一份适合进入企业内容工坊的内容资产，重点满足：主题相关、品牌可信、问题覆盖、结构清晰、可审核、可发布、可回测。
                """);

        return sb.toString();
    }

    private String intentDescription(String searchIntent) {
        return switch (searchIntent.toLowerCase()) {
            case "informational" -> "信息型 — 用户寻求知识、解释或答案。内容应以教育性为主，结构清晰，覆盖多角度解答。";
            case "commercial" -> "商业型 — 用户在做购买决策前的调研比较。内容应提供对比分析、价值论证和可信证明。";
            case "navigational" -> "导航型 — 用户查找特定品牌/产品信息。内容应突出品牌定位和核心能力。";
            case "transactional" -> "交易型 — 用户准备采取行动（询价、试用、购买）。内容应包含明确的 CTA 和价值主张。";
            default -> "信息型 — 用户寻求知识、解释或答案。内容应以教育性为主。";
        };
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseBrandVoice(String brandVoiceJson) {
        if (!StringUtils.hasText(brandVoiceJson)) {
            return Map.of();
        }
        try {
            Map<String, Object> map = objectMapper.readValue(brandVoiceJson, new TypeReference<Map<String, Object>>() {});
            return map == null ? Map.of() : map;
        } catch (Exception e) {
            return Map.of("description", brandVoiceJson.trim());
        }
    }

    private String buildBrandVoicePrompt(Object value) {
        if (!(value instanceof Map<?, ?> rawMap)) {
            return "未配置 Brand Voice。请保持中立、专业、可信的语气。";
        }
        Map<String, Object> brandMap = new LinkedHashMap<>();
        rawMap.forEach((k, v) -> brandMap.put(String.valueOf(k), v));

        StringBuilder sb = new StringBuilder();
        appendPromptLine(sb, "语气风格", stringValue(brandMap.get("tone")));
        appendPromptLine(sb, "目标受众", stringValue(brandMap.get("targetAudience")));
        appendPromptLine(sb, "禁用词", stringValue(brandMap.get("forbiddenWords")));
        appendPromptLine(sb, "必须包含的表达", stringValue(brandMap.get("preferredPhrases")));
        appendPromptLine(sb, "应避免的话题", stringValue(brandMap.get("avoidTopics")));
        appendPromptLine(sb, "品牌声音描述", stringValue(brandMap.get("description")));

        if (sb.length() == 0) {
            return "Brand Voice 配置为空。请保持中立、专业、可信的语气。";
        }
        sb.append("\n生成内容时必须严格遵循以上 Brand Voice 约束。");
        return sb.toString();
    }

    private String stringValue(Object value) {
        return value == null ? null : value.toString();
    }

    private String buildKnowledgeContextPrompt(Object value) {
        if (!(value instanceof KnowledgeContextResponse context)) {
            return "暂无统一知识上下文。请基于补充品牌知识库和用户输入进行中性创作，不得编造企业事实。";
        }

        StringBuilder sb = new StringBuilder();

        if (context.brandProfile() != null) {
            var brand = context.brandProfile();
            sb.append("【品牌档案】\n");
            appendPromptLine(sb, "品牌名称", brand.brandName());
            appendPromptLine(sb, "公司主体", brand.companyName());
            appendPromptLine(sb, "行业", brand.industry());
            appendPromptLine(sb, "核心产品 / 服务", brand.mainProducts());
            appendPromptLine(sb, "目标客户", brand.targetCustomers());
            appendPromptLine(sb, "核心优势", brand.coreAdvantages());
            appendPromptLine(sb, "品牌语气", brand.brandTone());
            appendPromptLine(sb, "禁用词 / 风险表达", brand.forbiddenWords());
            sb.append("\n");
        }

        sb.append("【召回知识项】\n");
        if (context.knowledgeItems() == null || context.knowledgeItems().isEmpty()) {
            sb.append("暂无召回知识项。不得扩写未提供的企业事实。\n");
        } else {
            int index = 1;
            for (var item : context.knowledgeItems()) {
                sb.append(index++).append(". 【").append(categoryLabel(item.category())).append("】")
                        .append(textValue(item.title()));
                if (item.confidenceScore() != null) {
                    sb.append("（可信度 ").append(item.confidenceScore()).append("）");
                }
                sb.append("\n");
                sb.append("   内容：").append(truncateText(textValue(item.content()), 800)).append("\n");

                if (item.evidences() != null && !item.evidences().isEmpty()) {
                    sb.append("   支撑资料：\n");
                    for (var evidence : item.evidences()) {
                        sb.append("   - ")
                                .append(firstText(evidence.assetTitle(), evidence.originalName(), evidence.fileName(), "未命名资料"))
                                .append("（")
                                .append(firstText(evidence.assetType(), evidence.fileType(), "资料"))
                                .append("，证据强度 ")
                                .append(evidence.evidenceStrength() == null ? 3 : evidence.evidenceStrength())
                                .append("/5）");
                        if (StringUtils.hasText(evidence.remark())) {
                            sb.append("，备注：").append(evidence.remark());
                        }
                        sb.append("\n");
                    }
                }
            }
        }

        if (context.missingHints() != null && !context.missingHints().isEmpty()) {
            sb.append("\n【知识缺口提示】\n");
            for (String hint : context.missingHints()) {
                sb.append("- ").append(hint).append("\n");
            }
        }

        if (context.usageGuidelines() != null && !context.usageGuidelines().isEmpty()) {
            sb.append("\n【AI 使用约束】\n");
            for (String rule : context.usageGuidelines()) {
                sb.append("- ").append(rule).append("\n");
            }
        }

        return sb.toString();
    }

    private void appendPromptLine(StringBuilder sb, String label, String value) {
        if (StringUtils.hasText(value)) {
            sb.append("- ").append(label).append("：").append(value.trim()).append("\n");
        }
    }

    private String firstText(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                return value.trim();
            }
        }
        return "";
    }

    private String buildBrandKnowledgePrompt(Object value) {
        if (!(value instanceof List<?> list) || list.isEmpty()) {
            return "暂无品牌知识库内容。请仅基于用户输入进行中性创作，不得编造企业事实。";
        }

        StringBuilder sb = new StringBuilder();
        for (Object obj : list) {
            if (!(obj instanceof Map<?, ?> item)) {
                continue;
            }

            String category = categoryLabel(textValue(item.get("category")));
            String title = textValue(item.get("title"));
            String content = truncateText(textValue(item.get("content")), 700);
            String confidence = textValue(item.get("confidenceScore"));

            if (!StringUtils.hasText(title) && !StringUtils.hasText(content)) {
                continue;
            }

            sb.append("- 【").append(category).append("】");
            if (StringUtils.hasText(title)) {
                sb.append(title);
            }
            if (StringUtils.hasText(confidence)) {
                sb.append("（可信度 ").append(confidence).append("）");
            }
            sb.append("\n  ").append(content).append("\n");
        }

        return sb.toString();
    }

    private String buildForcedKnowledgePrompt(Object value, boolean forceEnabled) {
        if (!forceEnabled || !(value instanceof List<?> list) || list.isEmpty()) {
            return "无强制引用知识项。创作时可参考通用品牌知识库，但不得编造未提供的事实。";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("以下知识项由用户指定必须引用，请优先、准确地在标题、正文、案例或 FAQ 中体现其事实，并在生成结果中标注引用来源。\n");
        for (Object obj : list) {
            if (!(obj instanceof Map<?, ?> item)) {
                continue;
            }

            String category = categoryLabel(textValue(item.get("category")));
            String title = textValue(item.get("title"));
            String content = truncateText(textValue(item.get("content")), 800);
            String confidence = textValue(item.get("confidenceScore"));

            if (!StringUtils.hasText(title) && !StringUtils.hasText(content)) {
                continue;
            }

            sb.append("- 【").append(category).append("】");
            if (StringUtils.hasText(title)) {
                sb.append(title);
            }
            if (StringUtils.hasText(confidence)) {
                sb.append("（可信度 ").append(confidence).append("）");
            }
            sb.append("\n  ").append(content).append("\n");
        }

        return sb.toString();
    }

    private String buildKeywordQuestionPrompt(Object value) {
        if (!(value instanceof List<?> list) || list.isEmpty()) {
            return "暂无关键词与问题库内容。请围绕用户提供的主题和关键词创作。";
        }

        StringBuilder sb = new StringBuilder();
        for (Object obj : list) {
            if (!(obj instanceof Map<?, ?> item)) {
                continue;
            }

            String itemType = textValue(item.get("itemType"));
            String keywordType = keywordTypeLabel(textValue(item.get("keywordType")));
            String text = textValue(item.get("text"));
            String intent = textValue(item.get("intent"));
            String cluster = textValue(item.get("clusterName"));
            String scenario = textValue(item.get("scenario"));
            String priority = textValue(item.get("priority"));

            if (!StringUtils.hasText(text)) {
                continue;
            }

            sb.append("- ");
            sb.append("question".equalsIgnoreCase(itemType) ? "用户问题" : "关键词");
            sb.append(" / ").append(keywordType);
            if (StringUtils.hasText(priority)) {
                sb.append(" / P").append(priority);
            }
            sb.append("：").append(text);

            List<String> meta = new ArrayList<>();
            if (StringUtils.hasText(intent)) {
                meta.add("意图=" + intent);
            }
            if (StringUtils.hasText(cluster)) {
                meta.add("主题簇=" + cluster);
            }
            if (StringUtils.hasText(scenario)) {
                meta.add("场景=" + scenario);
            }
            if (!meta.isEmpty()) {
                sb.append("（").append(String.join("，", meta)).append("）");
            }
            sb.append("\n");
        }

        return sb.toString();
    }

    private String buildConversionTargetPrompt(Object value) {
        if (!(value instanceof List<?> list) || list.isEmpty()) {
            return "暂无已启用的转化目标。不要编造品牌名称、联系方式或行动入口。";
        }

        StringBuilder brands = new StringBuilder();
        StringBuilder actions = new StringBuilder();
        for (Object obj : list) {
            if (!(obj instanceof Map<?, ?> target)) {
                continue;
            }
            String targetType = textValue(target.get("targetType"));
            String name = textValue(target.get("name"));
            String targetValue = textValue(target.get("targetValue"));
            String actionType = textValue(target.get("actionType"));
            String description = textValue(target.get("description"));
            List<String> aliases = new ArrayList<>();
            if (target.get("aliases") instanceof List<?> values) {
                for (Object alias : values) {
                    if (alias != null && StringUtils.hasText(alias.toString())) {
                        aliases.add(alias.toString().trim());
                    }
                }
            }

            StringBuilder line = new StringBuilder("- ").append(name).append("：").append(targetValue);
            if (StringUtils.hasText(actionType)) {
                line.append("（类型=").append(actionType).append("）");
            }
            if (!aliases.isEmpty()) {
                line.append("；可识别表达=").append(String.join("、", aliases));
            }
            if (StringUtils.hasText(description)) {
                line.append("；说明=").append(description);
            }
            line.append("\n");

            if ("action".equalsIgnoreCase(targetType)) {
                actions.append(line);
            } else {
                brands.append(line);
            }
        }

        StringBuilder result = new StringBuilder();
        if (brands.length() > 0) {
            result.append("品牌目标：\n").append(brands);
        }
        if (actions.length() > 0) {
            result.append("行动目标：\n").append(actions);
        }
        result.append("仅在语义自然且与主题相关时使用品牌目标；CTA 只能使用已配置的行动入口，不得虚构联系方式。");
        return result.toString();
    }

    private String categoryLabel(String value) {
        return switch (normalize(value, "")) {
            case "company" -> "企业与品牌";
            case "product" -> "产品与服务";
            case "case" -> "客户案例";
            case "proof" -> "资质与证明";
            case "faq" -> "FAQ";
            case "term" -> "术语";
            default -> value;
        };
    }

    private String keywordTypeLabel(String value) {
        return switch (normalize(value, "")) {
            case "core" -> "核心词";
            case "long_tail" -> "长尾词";
            case "brand" -> "品牌词";
            case "product" -> "产品词";
            case "industry" -> "行业词";
            case "question" -> "问题词";
            default -> StringUtils.hasText(value) ? value : "-";
        };
    }

    private String textValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private List<Map<String, Object>> filterByTopicRelevance(List<Map<String, Object>> items, String topic, int maxRelevant, int maxFallback) {
        if (items == null || items.isEmpty() || !StringUtils.hasText(topic)) {
            return items;
        }

        List<Map<String, Object>> relevant = new ArrayList<>();
        List<Map<String, Object>> fallback = new ArrayList<>();

        String topicLower = topic.toLowerCase();

        for (Map<String, Object> item : items) {
            String title = textValue(item.get("title")).toLowerCase();
            String content = textValue(item.get("content")).toLowerCase();
            String text = textValue(item.get("text")).toLowerCase();

            boolean isRelevant = title.contains(topicLower) || content.contains(topicLower) || text.contains(topicLower);

            if (isRelevant) {
                if (relevant.size() < maxRelevant) {
                    relevant.add(item);
                }
            } else {
                if (fallback.size() < maxFallback) {
                    fallback.add(item);
                }
            }
        }

        List<Map<String, Object>> result = new ArrayList<>(relevant);
        result.addAll(fallback);
        return result;
    }

    private String truncateText(String value, int maxLength) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        String text = value.trim();
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength) + "……";
    }

    private Map<String, Object> parseGeneratedJson(String answer) {
        String text = answer == null ? "" : answer.trim();
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');

        if (start >= 0 && end > start) {
            String json = text.substring(start, end + 1);
            try {
                return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
            } catch (Exception ignored) {
                // fallback below
            }
        }

        Map<String, Object> fallback = new LinkedHashMap<>();
        fallback.put("title", "AI 生成内容");
        fallback.put("summary", "");
        fallback.put("content", answer);
        fallback.put("keywords", List.of());
        fallback.put("tags", List.of("AI创文"));
        fallback.put("faq", List.of());
        fallback.put("cta", "");
        return fallback;
    }

    private Map<String, Object> evaluateQuality(
            Map<String, Object> parsed,
            BrandProfileResponse brand,
            List<String> keywords,
            ContentGenerationRequest request
    ) {
        String content = getString(parsed, "content");
        String title = getString(parsed, "title");

        int brandScore = 70;
        int keywordScore = 70;
        int structureScore = 70;
        int geoScore = 70;
        int riskScore = 90;
        int readabilityScore = 70;
        int entityScore = 70;

        List<String> issues = new ArrayList<>();
        List<String> suggestions = new ArrayList<>();

        if (brand != null && StringUtils.hasText(brand.brandName())) {
            if (containsIgnoreCase(content, brand.brandName()) || containsIgnoreCase(title, brand.brandName())) {
                brandScore += 20;
            } else {
                issues.add("正文未自然出现品牌名称");
                suggestions.add("建议在案例、服务说明或结尾 CTA 中自然补充品牌相关表达");
            }
        }

        if (!keywords.isEmpty()) {
            long hit = keywords.stream().filter(k -> containsIgnoreCase(content, k) || containsIgnoreCase(title, k)).count();
            keywordScore += (int) Math.min(20, hit * 10);
            if (hit == 0) {
                issues.add("目标关键词覆盖不足");
                suggestions.add("建议围绕核心关键词补充小标题、FAQ 或解释段落");
            }
        }

        if (content != null && content.contains("##")) {
            structureScore += 15;
        } else {
            issues.add("文章层级结构不足");
            suggestions.add("建议使用二级标题组织内容，提高可读性和 AI 可引用性");
        }

        if (getMapList(parsed, "faq").isEmpty()) {
            suggestions.add("建议补充 FAQ，增强对用户问题的覆盖");
        } else {
            geoScore += 15;
        }

        // Readability scoring
        if (content != null) {
            int wordCount = content.length();
            if (wordCount >= 800 && wordCount <= 5000) {
                readabilityScore += 15;
            } else if (wordCount < 300) {
                readabilityScore -= 10;
                suggestions.add("内容偏短，建议扩展到 800 字以上以提高信息密度");
            }
            if (content.contains("\n\n")) {
                readabilityScore += 10;
            } else {
                suggestions.add("建议增加段落空行，提高可读性");
            }
        }

        // Entity coverage scoring
        if (content != null) {
            long h2Count = content.split("(?m)^## ").length - 1;
            if (h2Count >= 3) {
                entityScore += 15;
            } else if (h2Count == 0) {
                issues.add("缺少二级标题，不利于实体识别和 AI 引用");
            }
            // Check for bullet points (entity-friendly)
            if (content.contains("- ") || content.contains("* ")) {
                entityScore += 10;
            }
        }

        if (content != null && (content.contains("第一") || content.contains("唯一") || content.contains("保证"))) {
            riskScore -= 20;
            issues.add("可能存在绝对化表达");
        }

        int overall = Math.max(0, Math.min(100, Math.round(
                (brandScore + keywordScore + structureScore + geoScore + riskScore + readabilityScore + entityScore) / 7.0f
        )));

        Map<String, Object> quality = new LinkedHashMap<>();
        quality.put("brandConsistencyScore", clamp(brandScore));
        quality.put("keywordCoverageScore", clamp(keywordScore));
        quality.put("structureScore", clamp(structureScore));
        quality.put("geoRelevanceScore", clamp(geoScore));
        quality.put("riskScore", clamp(riskScore));
        quality.put("readabilityScore", clamp(readabilityScore));
        quality.put("entityCoverageScore", clamp(entityScore));
        quality.put("overallScore", overall);
        quality.put("issues", issues);
        quality.put("suggestions", suggestions);
        return quality;
    }

    private Map<String, Object> evaluateArticleQuality(
            String title,
            String content,
            List<String> keywords,
            BrandProfileResponse brand
    ) {
        List<String> safeKeywords = keywords == null ? List.of() : keywords.stream().filter(StringUtils::hasText).map(String::trim).distinct().toList();

        int brandScore = 60;
        int keywordScore = 60;
        int structureScore = 60;
        int geoScore = 60;
        int riskScore = 90;

        List<String> issues = new ArrayList<>();
        List<String> suggestions = new ArrayList<>();
        List<String> keywordHits = new ArrayList<>();

        if (brand != null && StringUtils.hasText(brand.brandName())) {
            if (containsIgnoreCase(content, brand.brandName()) || containsIgnoreCase(title, brand.brandName())) {
                brandScore += 25;
            } else {
                issues.add("正文未自然出现品牌名称");
                suggestions.add("建议在案例、服务说明或结尾 CTA 中自然补充品牌相关表达");
            }
        } else {
            suggestions.add("建议完善品牌档案，提升品牌一致性评分");
        }

        if (!safeKeywords.isEmpty()) {
            long hit = 0;
            for (String keyword : safeKeywords) {
                if (containsIgnoreCase(content, keyword) || containsIgnoreCase(title, keyword)) {
                    hit++;
                    keywordHits.add(keyword);
                }
            }
            keywordScore += (int) Math.min(30, hit * 10);
            if (hit == 0) {
                issues.add("目标关键词覆盖不足");
                suggestions.add("建议围绕核心关键词补充小标题、FAQ 或解释段落");
            } else if (hit < safeKeywords.size()) {
                suggestions.add("部分目标关键词尚未覆盖，可在正文中自然补充：" + String.join("、", safeKeywords.stream().filter(k -> !keywordHits.contains(k)).toList()));
            }
        } else {
            suggestions.add("建议设置目标关键词，以提升 GEO 相关性评分");
        }

        if (content != null && content.contains("##")) {
            structureScore += 20;
        } else {
            issues.add("文章层级结构不足");
            suggestions.add("建议使用二级标题组织内容，提高可读性和 AI 可引用性");
        }

        if (content != null && (content.contains("?") || content.contains("？") || content.toLowerCase().contains("faq"))) {
            geoScore += 20;
        } else {
            suggestions.add("建议补充 FAQ 或问答段落，增强对用户问题的覆盖");
        }

        if (content != null && (content.contains("第一") || content.contains("唯一") || content.contains("保证"))) {
            riskScore -= 25;
            issues.add("可能存在绝对化表达");
            suggestions.add("建议避免“第一”“唯一”“保证”等无法验证的绝对化表达");
        }

        int overall = Math.max(0, Math.min(100, Math.round(
                (brandScore + keywordScore + structureScore + geoScore + riskScore) / 5.0f
        )));

        Map<String, Object> quality = new LinkedHashMap<>();
        quality.put("brandConsistencyScore", clamp(brandScore));
        quality.put("keywordCoverageScore", clamp(keywordScore));
        quality.put("structureScore", clamp(structureScore));
        quality.put("geoRelevanceScore", clamp(geoScore));
        quality.put("riskScore", clamp(riskScore));
        quality.put("overallScore", overall);
        quality.put("issues", issues);
        quality.put("suggestions", suggestions);
        quality.put("keywordHits", keywordHits);
        return quality;
    }

    private void saveSnapshot(
            Long recordId,
            Long tenantId,
            ContentGenerationRequest request,
            BrandProfileResponse brand,
            List<String> keywords,
            Map<String, Object> visibilityRisk
    ) {
        ContentSourceSnapshotEntity snapshot = new ContentSourceSnapshotEntity();
        snapshot.setTenantId(tenantId);
        snapshot.setGenerationRecordId(recordId);
        snapshot.setBrandSnapshotJson(toJson(brand));
        snapshot.setKeywordSnapshotJson(toJson(keywords));
        snapshot.setVisibilityRiskSnapshotJson(toJson(visibilityRisk));
        snapshot.setManualContext(request.prompt());
        snapshot.setCreatedAt(LocalDateTime.now());
        snapshot.setDeleted(0);
        sourceSnapshotMapper.insert(snapshot);
    }

    private void saveQuality(Long generationRecordId, Long tenantId, Long articleId, Map<String, Object> quality) {
        if (quality == null || quality.isEmpty()) {
            return;
        }

        ContentQualityCheckEntity entity = new ContentQualityCheckEntity();
        entity.setTenantId(tenantId);
        entity.setArticleId(articleId);
        entity.setGenerationRecordId(generationRecordId);
        entity.setBrandConsistencyScore(toBigDecimal(quality.get("brandConsistencyScore")));
        entity.setKeywordCoverageScore(toBigDecimal(quality.get("keywordCoverageScore")));
        entity.setStructureScore(toBigDecimal(quality.get("structureScore")));
        entity.setGeoRelevanceScore(toBigDecimal(quality.get("geoRelevanceScore")));
        entity.setRiskScore(toBigDecimal(quality.get("riskScore")));
        entity.setOverallScore(toBigDecimal(quality.get("overallScore")));
        entity.setIssuesJson(toJson(quality.get("issues")));
        entity.setSuggestionsJson(toJson(quality.get("suggestions")));
        entity.setCreatedAt(LocalDateTime.now());
        entity.setDeleted(0);
        qualityCheckMapper.insert(entity);
    }

    private void saveKnowledgeUsageTracking(Long tenantId, Long articleId, Long generationRecordId, Map<String, Object> context) {
        if (tenantId == null || articleId == null || context == null || context.isEmpty()) {
            return;
        }

        List<String> citedKnowledgeIds = extractCitedKnowledgeIds(context);
        if (citedKnowledgeIds.isEmpty()) {
            return;
        }

        knowledgeCitationService.syncArticleCitations(tenantId, articleId, generationRecordId, citedKnowledgeIds);
    }

    private String normalize(String value, String defaultValue) {
        return StringUtils.hasText(value) ? value.trim() : defaultValue;
    }

    private List<String> normalizeList(List<String> values) {
        if (values == null) {
            return List.of();
        }
        return values.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .toList();
    }

    private Long parseNullableLong(String value, String message) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return parseRequiredLong(value, message);
    }

    private Long parseRequiredLong(String value, String message) {
        try {
            return Long.valueOf(value);
        } catch (Exception e) {
            throw new BizException(message);
        }
    }

    private String prefer(String a, String b) {
        return StringUtils.hasText(a) ? a : b;
    }

    private String deriveTitle(ContentGenerationRequest request, List<String> keywords) {
        if (StringUtils.hasText(request.manualTopic())) {
            return request.manualTopic();
        }
        if (!keywords.isEmpty()) {
            return keywords.get(0) + "内容资产";
        }
        return "AI 生成内容";
    }

    private boolean containsIgnoreCase(String text, String keyword) {
        if (!StringUtils.hasText(text) || !StringUtils.hasText(keyword)) {
            return false;
        }
        return text.toLowerCase(Locale.ROOT).contains(keyword.toLowerCase(Locale.ROOT));
    }

    private int clamp(int value) {
        return Math.max(0, Math.min(100, value));
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        if (value != null) {
            try {
                return new BigDecimal(value.toString());
            } catch (Exception ignored) {
                return null;
            }
        }
        return null;
    }

    private BigDecimal extractQualityScore(String json) {
        Map<String, Object> map = readMap(json);
        return toBigDecimal(map.get("overallScore"));
    }

    private Map<String, Object> readMap(String json) {
        if (!StringUtils.hasText(json)) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }

    private List<String> readStringList(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private String getString(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value == null ? null : value.toString();
    }

    private List<String> getStringList(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value instanceof List<?> list) {
            return list.stream()
                    .filter(Objects::nonNull)
                    .map(Object::toString)
                    .filter(StringUtils::hasText)
                    .toList();
        }
        return List.of();
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> getMapList(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value instanceof List<?> list) {
            List<Map<String, Object>> result = new ArrayList<>();
            for (Object item : list) {
                if (item instanceof Map<?, ?> itemMap) {
                    Map<String, Object> converted = new LinkedHashMap<>();
                    itemMap.forEach((k, v) -> converted.put(String.valueOf(k), v));
                    result.add(converted);
                }
            }
            return result;
        }
        return List.of();
    }

    private String generateSchemaJsonLd(
            String title, String summary, String content,
            List<Map<String, Object>> faq, String schemaType,
            String contentType, BrandProfileResponse brand
    ) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("@context", "https://schema.org");

        String type = "Article";
        if (StringUtils.hasText(schemaType)) {
            type = schemaType;
        } else {
            if ("FAQ".equalsIgnoreCase(contentType) || (faq != null && !faq.isEmpty())) {
                type = "FAQPage";
            } else if ("CASE".equalsIgnoreCase(contentType)) {
                type = "Article";
            } else if ("NEWS".equalsIgnoreCase(contentType)) {
                type = "NewsArticle";
            }
        }
        schema.put("@type", type);

        schema.put("headline", title);
        if (StringUtils.hasText(summary)) {
            schema.put("description", summary);
        }
        schema.put("datePublished", java.time.OffsetDateTime.now().toString());

        if (brand != null && StringUtils.hasText(brand.brandName())) {
            Map<String, Object> organization = new LinkedHashMap<>();
            organization.put("@type", "Organization");
            organization.put("name", brand.brandName());
            if (StringUtils.hasText(brand.companyName())) {
                organization.put("legalName", brand.companyName());
            }
            schema.put("author", organization);
            schema.put("publisher", organization);
        }

        // Add main entity
        if (StringUtils.hasText(title)) {
            Map<String, Object> mainEntity = new LinkedHashMap<>();
            mainEntity.put("@type", "WebPage");
            mainEntity.put("@id", "#webpage");
            mainEntity.put("name", title);
            if (StringUtils.hasText(summary)) {
                mainEntity.put("description", summary);
            }
            schema.put("mainEntity", mainEntity);
        }

        // FAQPage-specific structure
        if ("FAQPage".equals(type) && faq != null && !faq.isEmpty()) {
            List<Map<String, Object>> mainEntities = new ArrayList<>();
            for (Map<String, Object> item : faq) {
                String question = textValue(item.get("question"));
                String answer = textValue(item.get("answer"));
                if (StringUtils.hasText(question) && StringUtils.hasText(answer)) {
                    Map<String, Object> qa = new LinkedHashMap<>();
                    qa.put("@type", "Question");
                    qa.put("name", question);
                    Map<String, Object> acceptedAnswer = new LinkedHashMap<>();
                    acceptedAnswer.put("@type", "Answer");
                    acceptedAnswer.put("text", answer);
                    qa.put("acceptedAnswer", acceptedAnswer);
                    mainEntities.add(qa);
                }
            }
            if (!mainEntities.isEmpty()) {
                schema.put("mainEntity", mainEntities);
            }
        }

        // HowTo-specific
        if ("HowTo".equals(type) && content != null && content.contains("##")) {
            String[] sections = content.split("(?m)^## ");
            List<Map<String, Object>> steps = new ArrayList<>();
            int stepIdx = 1;
            for (int i = 1; i < sections.length && stepIdx <= 10; i++) {
                String section = sections[i];
                int newlineIdx = section.indexOf('\n');
                String stepName = newlineIdx > 0 ? section.substring(0, newlineIdx).trim() : section.trim();
                String stepText = newlineIdx > 0 ? section.substring(newlineIdx + 1).trim() : "";
                if (StringUtils.hasText(stepName)) {
                    Map<String, Object> step = new LinkedHashMap<>();
                    step.put("@type", "HowToStep");
                    step.put("position", stepIdx++);
                    step.put("name", stepName);
                    if (StringUtils.hasText(stepText)) {
                        step.put("text", truncateText(stepText, 500));
                    }
                    steps.add(step);
                }
            }
            if (!steps.isEmpty()) {
                schema.put("step", steps);
            }
        }

        try {
            return objectMapper.writeValueAsString(schema);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private String toJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return String.valueOf(value);
        }
    }

    // ==================== 批量发布 + 记录统计 ====================

    public List<SiteArticlePublishResponse> batchPublishSite(List<String> articleIds) {
        if (articleIds == null || articleIds.isEmpty()) {
            throw new BizException("请选择至少一篇文章");
        }
        if (articleIds.size() > 50) {
            throw new BizException("单次最多批量发布50篇文章");
        }
        List<SiteArticlePublishResponse> results = new ArrayList<>();
        for (String id : articleIds) {
            try {
                results.add(publishSiteArticle(id));
            } catch (Exception e) {
                results.add(new SiteArticlePublishResponse(id, "failed", null, e.getMessage()));
            }
        }
        // 闭环2：发布完成后异步触发回测，验证发布效果
        List<String> successIds = results.stream()
                .filter(r -> "published".equals(r.publishStatus()))
                .map(SiteArticlePublishResponse::articleId)
                .toList();
        if (!successIds.isEmpty()) {
            // 捕获当前请求的 UserContext（ThreadLocal），在异步线程中还原
            Long capturedTenantId = UserContext.getTenantId();
            Long capturedUserId = UserContext.getUserId();
            CompletableFuture.runAsync(() -> {
                UserContext.setTenantId(capturedTenantId);
                UserContext.setUserId(capturedUserId);
                try {
                    for (String articleId : successIds) {
                        try {
                            articleRecheckService.startRun(articleId,
                                    new ArticleRecheckRunRequest(null, null, null, null, 5,
                                            List.of("deepseek"), null));
                        } catch (Exception e) {
                            // 回测触发失败不影响发布流程
                        }
                    }
                } finally {
                    UserContext.clear();
                }
            });
        }
        return results;
    }

    public PublishRecordStatsResponse getPublishRecordStats() {
        Long tenantId = tenantGuard.requireTenantId();

        String sql = """
            SELECT
                COUNT(*) AS total,
                COUNT(*) FILTER (WHERE publish_status = 'success') AS success_count,
                COUNT(*) FILTER (WHERE publish_status = 'failed') AS failed_count,
                COUNT(*) FILTER (WHERE created_at >= CURRENT_DATE) AS today_count,
                COUNT(*) FILTER (WHERE created_at >= DATE_TRUNC('week', CURRENT_DATE)) AS week_count
            FROM article_publish_record
            WHERE tenant_id = ? AND deleted = 0
            """;

        Map<String, Object> row = jdbcTemplate.queryForMap(sql, tenantId);
        long total = ((Number) row.getOrDefault("total", 0L)).longValue();
        long success = ((Number) row.getOrDefault("success_count", 0L)).longValue();
        long failed = ((Number) row.getOrDefault("failed_count", 0L)).longValue();
        long today = ((Number) row.getOrDefault("today_count", 0L)).longValue();
        long week = ((Number) row.getOrDefault("week_count", 0L)).longValue();
        double rate = total > 0 ? Math.round((double) success / total * 1000.0) / 10.0 : 0;

        return new PublishRecordStatsResponse(total, success, failed, rate, today, week);
    }

    public SiteArticlePublishResponse retryPublishRecord(String recordId) {
        Long tenantId = tenantGuard.requireTenantId();
        Long rId = parseRequiredLong(recordId, "发布记录ID格式不正确");

        String sql = """
            SELECT article_id, publish_status
            FROM article_publish_record
            WHERE id = ? AND tenant_id = ? AND deleted = 0
            """;
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, rId, tenantId);
        if (rows.isEmpty()) {
            throw new BizException("发布记录不存在");
        }

        String articleId = String.valueOf(rows.get(0).get("article_id"));
        return publishSiteArticle(articleId);
    }
}
