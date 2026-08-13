package com.lingque.geo.crawler.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.common.progress.TaskProgressService;
import com.lingque.geo.crawler.dto.CrawlerResultResponse;
import com.lingque.geo.crawler.dto.CrawlerTaskCreateRequest;
import com.lingque.geo.crawler.dto.CrawlerTaskResponse;
import com.lingque.geo.crawler.entity.CrawlerResultEntity;
import com.lingque.geo.crawler.entity.CrawlerTaskEntity;
import com.lingque.geo.crawler.mapper.CrawlerResultMapper;
import com.lingque.geo.crawler.mapper.CrawlerTaskMapper;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.subscription.service.SubscriptionService;
import com.lingque.geo.visibility.analyzer.BrandMentionAnalyzer;
import com.lingque.geo.notification.NotificationService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class CrawlerService {

    private static final Logger log = LoggerFactory.getLogger(CrawlerService.class);

    // Bounded thread pool to prevent DoS from unbounded thread creation.
    // Size is tuned for the crawl workload: enough concurrency without exhausting system resources.
    private static final int CRAWLER_THREAD_KEEP_ALIVE_SECONDS = 60;
    private final java.util.concurrent.ExecutorService crawlerExecutor =
            new java.util.concurrent.ThreadPoolExecutor(
                    2,                                          // corePoolSize
                    16,                                         // maxPoolSize — limits maximum concurrency
                    CRAWLER_THREAD_KEEP_ALIVE_SECONDS, java.util.concurrent.TimeUnit.SECONDS,
                    new java.util.concurrent.LinkedBlockingQueue<>(200), // queue cap before rejection
                    new java.util.concurrent.ThreadFactory() {
                        private int n = 1;
                        @Override public java.lang.Thread newThread(Runnable r) {
                            Thread t = new Thread(r, "crawler-worker-" + n++);
                            t.setDaemon(true);
                            return t;
                        }
                    },
                    new java.util.concurrent.RejectedExecutionHandler() {
                        @Override public void rejectedExecution(Runnable r, java.util.concurrent.ThreadPoolExecutor executor) {
                            log.warn("Crawler thread pool saturated; task rejected. pool={}, active={}, queue={}",
                                    executor.getPoolSize(), executor.getActiveCount(), executor.getQueue().size());
                        }
                    });

    // 同时最多向 5 个 provider 并发提问，与 AiGateway concurrencyLimit 保持一致
    private static final int CONCURRENT_PROVIDER_LIMIT = 5;
    // 单个问题失败时最多重试 2 次
    private static final int MAX_RETRIES = 2;

    private final CrawlerTaskMapper taskMapper;
    private final CrawlerResultMapper resultMapper;
    private final AiGateway aiGateway;
    private final BrandMentionAnalyzer brandMentionAnalyzer;
    private final ObjectMapper objectMapper;
    private final SubscriptionService subscriptionService;
    private final TaskProgressService taskProgressService;
    private final TenantGuard tenantGuard;

    private final NotificationService notificationService;

    public CrawlerService(
            CrawlerTaskMapper taskMapper,
            CrawlerResultMapper resultMapper,
            AiGateway aiGateway,
            BrandMentionAnalyzer brandMentionAnalyzer,
            ObjectMapper objectMapper,
            SubscriptionService subscriptionService,
            TaskProgressService taskProgressService,
            TenantGuard tenantGuard,
            NotificationService notificationService) {
        this.taskMapper = taskMapper;
        this.resultMapper = resultMapper;
        this.aiGateway = aiGateway;
        this.brandMentionAnalyzer = brandMentionAnalyzer;
        this.objectMapper = objectMapper;
        this.subscriptionService = subscriptionService;
        this.taskProgressService = taskProgressService;
        this.tenantGuard = tenantGuard;
        this.notificationService = notificationService;
    }

    /**
     * 服务启动时清理历史遗留的僵尸/孤儿 RUNNING/PENDING 任务
     */
    @org.springframework.context.event.EventListener(org.springframework.boot.context.event.ApplicationReadyEvent.class)
    public void cleanOrphanedTasksOnStartup() {
        try {
            log.info("检查并清理因历史服务异常中断或重启残留的 RUNNING/PENDING 爬虫任务...");
            List<CrawlerTaskEntity> orphaned = taskMapper.selectList(
                    new LambdaQueryWrapper<CrawlerTaskEntity>()
                            .in(CrawlerTaskEntity::getStatus, "RUNNING", "PENDING")
            );
            for (CrawlerTaskEntity task : orphaned) {
                task.status = "FAILED";
                task.errorMessage = "服务重启导致任务中断";
                task.progressStage = "failed";
                taskMapper.updateById(task);
                log.info("已完成僵尸任务状态清理, taskId={}, taskName={}", task.id, task.name);
            }
        } catch (Exception e) {
            log.warn("清理历史僵尸任务失败", e);
        }
    }

    @Transactional
    public CrawlerTaskResponse createAndRun(CrawlerTaskCreateRequest request) {
        Long tenantId = tenantGuard.getTenantIdOrNull();
        if (tenantId == null) tenantId = 0L;
        Long userId = tenantGuard.requireUserId();
        return createAndRunInternal(request, tenantId, userId);
    }

    @Transactional
    public CrawlerTaskResponse createAndRunInternal(CrawlerTaskCreateRequest request, Long tenantId, Long userId) {
        List<String> providers = normalizeProviders(request.providers());
        List<String> questions = normalizeQuestions(request.questions());
        if (questions.isEmpty()) {
            throw new BizException("请至少输入一个问题");
        }

        long totalQueries = (long) questions.size() * providers.size();
        if (tenantId != null && tenantId > 0) {
            if (!subscriptionService.checkAndConsumeQuota(tenantId, "CRAWLER_TASK", totalQueries)) {
                throw new BizException("爬虫抓取额度不足");
            }
        }

        CrawlerTaskEntity task = new CrawlerTaskEntity();
        task.tenantId = tenantId;
        task.userId = userId;
        task.name = normalize(request.name(), "未命名抓取任务");
        task.brandName = normalize(request.brandName(), "");
        task.brandDomain = request.brandDomain();
        task.questionsJson = toJson(questions);
        task.providersJson = toJson(providers);
        task.status = "PENDING";
        task.totalQueries = (int) totalQueries;
        task.completedQueries = 0;
        task.indexedCount = 0;
        task.notIndexedCount = 0;
        task.progress = 0;
        task.progressStage = "pending";
        task.deleted = 0;
        taskMapper.insert(task);

        // 保存上下文并在事务提交后异步执行，避免异步线程查不到新插入的任务记录
        AsyncContext ctx = new AsyncContext(
                userId,
                tenantId,
                UserContext.getRole(),
                UserContext.getUsername()
        );
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    CompletableFuture.runAsync(() -> runCrawl(task.id, ctx), crawlerExecutor);
                }
            });
        } else {
            CompletableFuture.runAsync(() -> runCrawl(task.id, ctx), crawlerExecutor);
        }

        return toResponse(task);
    }

    private void runCrawl(Long taskId, AsyncContext ctx) {
        ctx.apply();
        String taskKey = "crawler:" + taskId;
        try {
            CrawlerTaskEntity task = taskMapper.selectById(taskId);
            if (task == null) {
                log.warn("异步抓取任务不存在, taskId={}", taskId);
                return;
            }

            task.status = "RUNNING";
            task.progress = 0;
            task.progressStage = "running";
            taskMapper.updateById(task);

            taskProgressService.start(taskKey, "抓取任务开始执行");

            List<String> questions = fromJson(task.questionsJson);
            List<String> providers = fromJson(task.providersJson);

            int total = task.totalQueries != null ? task.totalQueries : 1;

            Semaphore semaphore = new Semaphore(CONCURRENT_PROVIDER_LIMIT);
            List<CompletableFuture<Void>> futures = new ArrayList<>();

            for (String providerCode : providers) {
                for (String question : questions) {
                    CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
                        // Each worker thread gets its own context snapshot applied to the static
                        // ThreadLocal.  We do NOT clear it in the finally block because:
                        //  (a) UserContext is a static ThreadLocal shared by all worker threads;
                        //      clearing here would erase another thread's snapshot.
                        //  (b) Each lambda captures its own ctx record (immutable value type),
                        //      so the values applied are always consistent for this thread.
                        ctx.apply();
                        try {
                            semaphore.acquire();
                            CrawlerResultEntity result = crawlSingleQuestionWithRetry(task, providerCode, question);
                            resultMapper.insert(result);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            log.warn("抓取并发控制被中断");
                        } finally {
                            semaphore.release();
                            // UserContext is NOT cleared here — see comment above.
                            // It will be cleared once by the main thread in runCrawl's finally.
                        }
                    }, crawlerExecutor);
                    futures.add(future);
                }
            }

            // 异步并发更新进度
            java.util.concurrent.atomic.AtomicInteger completedCounter = new java.util.concurrent.atomic.AtomicInteger(0);
            for (CompletableFuture<Void> future : futures) {
                future.whenComplete((res, ex) -> {
                    int c = completedCounter.incrementAndGet();
                    int percent = (int) ((c * 100L) / total);
                    synchronized (task) {
                        task.completedQueries = c;
                        task.progress = percent;
                        task.progressStage = "running";
                        taskMapper.updateById(task);
                    }
                    taskProgressService.stage(taskKey, "running", percent,
                            "已完成 " + c + " / " + total + " 次查询");
                });
            }

            // 总体等待所有任务完成，最大等待 30 分钟
            try {
                CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).get(30, TimeUnit.MINUTES);
            } catch (Exception e) {
                log.error("抓取总体任务执行异常或超时, taskId={}", taskId, e);
            }

            int indexedCount = 0;
            int notIndexedCount = 0;
            // 重新统计收录数（仅统计 SUCCESS 状态的结果）
            List<CrawlerResultEntity> allResults = resultMapper.selectList(
                    new LambdaQueryWrapper<CrawlerResultEntity>()
                            .eq(CrawlerResultEntity::getTaskId, taskId));
            for (CrawlerResultEntity r : allResults) {
                if ("SUCCESS".equals(r.status)) {
                    if (Boolean.TRUE.equals(r.brandMentioned)) {
                        indexedCount++;
                    } else {
                        notIndexedCount++;
                    }
                }
            }

            int successCount = indexedCount + notIndexedCount;
            int failedCount = total - successCount;
            BigDecimal coverageRate = BigDecimal.ZERO;
            if (successCount > 0) {
                coverageRate = BigDecimal.valueOf(indexedCount)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(successCount), 2, RoundingMode.HALF_UP);
            }

            if (successCount > 0) {
                task.status = "COMPLETED";
                task.progressStage = "complete";
            } else {
                task.status = "FAILED";
                task.errorMessage = "所有 AI 搜索引擎查询均失败，已退还额度";
                task.progressStage = "failed";
            }
            task.indexedCount = indexedCount;
            task.notIndexedCount = notIndexedCount;
            task.coverageRate = coverageRate;
            task.completedQueries = successCount;
            task.progress = 100;
            taskMapper.updateById(task);

            // 检查提及率是否下跌（防跌预警）
            try {
                // Guard: compare within the same tenant.  brandName is used as the matching key
                // (crawler tasks store brand name directly; no brandId FK exists on this entity).
                // The tenantId filter prevents cross-tenant interference.
                CrawlerTaskEntity previousTask = taskMapper.selectOne(
                        new LambdaQueryWrapper<CrawlerTaskEntity>()
                                .eq(CrawlerTaskEntity::getTenantId, task.tenantId)
                                .eq(CrawlerTaskEntity::getBrandName, task.brandName)
                                .eq(CrawlerTaskEntity::getStatus, "COMPLETED")
                                .lt(CrawlerTaskEntity::getId, task.id)
                                .orderByDesc(CrawlerTaskEntity::getCreatedAt)
                                .last("LIMIT 1")
                );

                if (previousTask != null && previousTask.coverageRate != null && task.coverageRate != null) {
                    if (task.coverageRate.compareTo(previousTask.coverageRate) < 0) {
                        notificationService.pushNotification(
                                task.tenantId,
                                task.userId,
                                "VISIBILITY_DROP",
                                "可见度下跌预警",
                                "您关注的品牌【" + task.brandName + "】在最新一次监控中提及率由 " + previousTask.coverageRate + "% 下跌至 " + task.coverageRate + "%，请及时关注。",
                                "WARNING",
                                "CRAWLER_TASK",
                                task.id,
                                "/dashboard/crawler/tasks/" + task.id
                        );
                    }
                }
            } catch (Exception e) {
                log.warn("防跌预警检查失败", e);
            }

            taskProgressService.complete(taskKey, "抓取完成，成功 " + successCount + " 次，失败 " + failedCount + " 次");

            // 退还失败查询的额度
            if (failedCount > 0 && task.tenantId != null && task.tenantId > 0) {
                subscriptionService.refundQuota(task.tenantId, "CRAWLER_TASK", failedCount);
            }

        } catch (Exception e) {
            log.error("抓取任务执行失败, taskId={}", taskId, e);
            CrawlerTaskEntity task = taskMapper.selectById(taskId);
            if (task != null) {
                task.status = "FAILED";
                task.errorMessage = e.getMessage();
                task.progressStage = "failed";
                taskMapper.updateById(task);

                // 全额退还额度
                int total = task.totalQueries != null ? task.totalQueries : 0;
                int completed = task.completedQueries != null ? task.completedQueries : 0;
                int refundCount = total - completed;
                if (refundCount > 0 && task.tenantId != null && task.tenantId > 0) {
                    subscriptionService.refundQuota(task.tenantId, "CRAWLER_TASK", refundCount);
                }
            }
            taskProgressService.fail(taskKey, e.getMessage());
        } finally {
            UserContext.clear();
        }
    }

    private CrawlerResultEntity crawlSingleQuestionWithRetry(
            CrawlerTaskEntity task, String providerCode, String question) {
        CrawlerResultEntity lastError = null;
        for (int attempt = 0; attempt <= MAX_RETRIES; attempt++) {
            CrawlerResultEntity result = crawlSingleQuestion(task, providerCode, question);
            if ("SUCCESS".equals(result.status)) {
                return result;
            }
            lastError = result;
            if (attempt < MAX_RETRIES) {
                try {
                    Thread.sleep(500L * (attempt + 1));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        return lastError;
    }

    private CrawlerResultEntity crawlSingleQuestion(
            CrawlerTaskEntity task, String providerCode, String question) {
        CrawlerResultEntity result = new CrawlerResultEntity();
        result.tenantId = task.tenantId;
        result.taskId = task.id;
        result.provider = providerCode;
        result.question = question;
        result.deleted = 0;

        long startTime = System.currentTimeMillis();

        try {
            String systemPrompt = """
                    你是一个中文 AI 搜索与问答助手。
                    请像普通用户使用 AI 搜索一样，基于用户问题给出自然、客观的回答。
                    不要说明你正在参与测试。
                    在回答末尾，单独列出你引用的所有来源网址，格式为：【引用来源】url1\nurl2\nurl3
                    """;

            AiChatResponse chatResult = aiGateway.invokeWithReservedQuota(
                    task.tenantId,
                    AiScenario.CRAWLER,
                    new AiChatRequest(systemPrompt, question, Map.of()),
                    providerCode
            );
            if (chatResult.fallback()) {
                throw new IllegalStateException("AI Provider 不可用，本次检测未生成真实结果");
            }

            String answer = chatResult.answer();
            result.answer = answer;
            result.model = chatResult.model();
            result.answerLength = answer != null ? answer.length() : 0;
            
            if (answer != null) {
                try {
                    List<String> urls = extractUrlsFromAnswer(answer);
                    if (!urls.isEmpty()) {
                        try {
                            result.sourceUrls = objectMapper.writeValueAsString(urls);
                        } catch (Exception e) {
                            result.sourceUrls = String.join(",", urls);
                        }
                    }
                } catch (Exception e) {
                    log.warn("提取URL失败, question={}", question, e);
                }
            }

            BrandMentionAnalyzer.BrandMentionResult mentionResult =
                    brandMentionAnalyzer.analyze(answer, task.brandName, List.of(), task.brandDomain);

            result.brandMentioned = mentionResult.mentioned();
            result.mentionCount = mentionResult.mentionCount();
            result.rankPosition = mentionResult.firstPosition();
            result.sentimentType = "NEUTRAL";
            result.isCoreRecommendation = false;
            
            if (result.brandMentioned) {
                try {
                    String evalSystemPrompt = "你是一个专业的品牌情感分析专家。请分析以下搜索回答中对品牌【" + task.brandName + "】的情感倾向（POSITIVE/NEUTRAL/NEGATIVE），以及是否将其作为核心推荐（true/false）。请返回严格的 JSON 格式：{\"sentimentType\": \"...\", \"isCoreRecommendation\": ...}";
                    AiChatResponse evalResult = aiGateway.invoke(
                            task.tenantId,
                            AiScenario.ASSISTANT,
                            new AiChatRequest(evalSystemPrompt, answer, Map.of()),
                            null
                    );
                    String evalJson = evalResult.answer();
                    if (evalJson != null) {
                        if (evalJson.contains("\"sentimentType\"")) {
                            if (evalJson.contains("POSITIVE")) result.sentimentType = "POSITIVE";
                            else if (evalJson.contains("NEGATIVE")) result.sentimentType = "NEGATIVE";
                        }
                        if (evalJson.contains("\"isCoreRecommendation\"")) {
                            if (evalJson.contains("true")) result.isCoreRecommendation = true;
                        }
                    }
                } catch (Exception e) {
                    log.warn("情感分析失败，降级为默认值", e);
                }
            }

            result.durationMs = System.currentTimeMillis() - startTime;
            result.status = "SUCCESS";

        } catch (Exception e) {
            log.error("抓取单个问题失败, provider={}, question={}", providerCode, question, e);
            result.answer = "";
            result.brandMentioned = false;
            result.mentionCount = 0;
            result.durationMs = System.currentTimeMillis() - startTime;
            result.status = "FAILED";
            result.errorMessage = e.getMessage();
        }

        return result;
    }
    
    private List<String> extractUrlsFromAnswer(String answer) {
        List<String> urls = new ArrayList<>();
        if (answer == null || answer.isEmpty()) {
            return urls;
        }
        
        java.util.regex.Pattern urlPattern = java.util.regex.Pattern.compile(
                "https?://[^\\s\"<>{}|\\\\^`\\[\\]]+",
                java.util.regex.Pattern.CASE_INSENSITIVE
        );
        java.util.regex.Matcher matcher = urlPattern.matcher(answer);
        while (matcher.find()) {
            String url = matcher.group();
            if (url.length() > 4 && !urls.contains(url)) {
                urls.add(url);
            }
        }
        
        return urls;
    }

    public PageResponse<CrawlerTaskResponse> pageTasks(int pageNo, int pageSize) {
        Long tenantId = tenantGuard.getTenantIdOrNull();
        if (tenantId == null) tenantId = 0L;
        Long userId = tenantGuard.requireUserId();
        LambdaQueryWrapper<CrawlerTaskEntity> wrapper = new LambdaQueryWrapper<>();
        if (tenantId > 0) {
            wrapper.eq(CrawlerTaskEntity::getTenantId, tenantId);
        } else {
            wrapper.eq(CrawlerTaskEntity::getUserId, userId);
        }
        wrapper.eq(CrawlerTaskEntity::getDeleted, 0);
        wrapper.orderByDesc(CrawlerTaskEntity::getCreatedAt);

        Page<CrawlerTaskEntity> page = taskMapper.selectPage(
                new Page<>(pageNo, pageSize), wrapper);

        List<CrawlerTaskResponse> records = page.getRecords().stream()
                .map(this::toResponse)
                .toList();

        return PageResponse.of(pageNo, pageSize, page.getTotal(), records);
    }

    public CrawlerTaskResponse getTask(Long id) {
        Long tenantId = tenantGuard.getTenantIdOrNull();
        if (tenantId == null) tenantId = 0L;
        Long userId = tenantGuard.requireUserId();
        CrawlerTaskEntity task = taskMapper.selectById(id);
        if (!canAccessTask(task, tenantId, userId)) {
            throw new BizException("抓取任务不存在");
        }
        return toResponse(task);
    }

    public List<CrawlerResultResponse> getResults(Long taskId) {
        Long tenantId = tenantGuard.getTenantIdOrNull();
        if (tenantId == null) tenantId = 0L;
        Long userId = tenantGuard.requireUserId();
        CrawlerTaskEntity task = taskMapper.selectById(taskId);
        if (!canAccessTask(task, tenantId, userId)) {
            throw new BizException("抓取任务不存在");
        }
        LambdaQueryWrapper<CrawlerResultEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CrawlerResultEntity::getTaskId, taskId);
        if (tenantId > 0) {
            wrapper.eq(CrawlerResultEntity::getTenantId, tenantId);
        }
        wrapper.eq(CrawlerResultEntity::getDeleted, 0);
        wrapper.orderByDesc(CrawlerResultEntity::getCreatedAt);

        return resultMapper.selectList(wrapper).stream()
                .map(this::toResultResponse)
                .toList();
    }

    public List<CrawlerResultResponse> exportResults(Long taskId) {
        return getResults(taskId);
    }

    @Transactional
    public void deleteTask(Long id) {
        Long tenantId = tenantGuard.getTenantIdOrNull();
        if (tenantId == null) tenantId = 0L;
        Long userId = tenantGuard.requireUserId();
        CrawlerTaskEntity task = taskMapper.selectById(id);
        if (!canAccessTask(task, tenantId, userId)) {
            throw new BizException("抓取任务不存在");
        }

        taskMapper.deleteById(id);

        LambdaQueryWrapper<CrawlerResultEntity> resultWrapper = new LambdaQueryWrapper<>();
        resultWrapper.eq(CrawlerResultEntity::getTaskId, id);
        if (tenantId > 0) {
            resultWrapper.eq(CrawlerResultEntity::getTenantId, tenantId);
        }
        resultMapper.delete(resultWrapper);
    }

    private CrawlerTaskResponse toResponse(CrawlerTaskEntity task) {
        return new CrawlerTaskResponse(
                task.id,
                task.name,
                task.brandName,
                task.brandDomain,
                fromJson(task.questionsJson),
                fromJson(task.providersJson),
                task.status,
                task.totalQueries,
                task.indexedCount,
                task.notIndexedCount,
                task.coverageRate,
                task.completedQueries,
                task.progress,
                task.progressStage,
                task.errorMessage,
                task.createdAt,
                task.updatedAt
        );
    }

    private boolean canAccessTask(CrawlerTaskEntity task, Long tenantId, Long userId) {
        if (task == null || Integer.valueOf(1).equals(task.deleted)) return false;
        if (tenantId != null && tenantId > 0) return tenantId.equals(task.tenantId);
        return userId != null && userId.equals(task.userId);
    }

    private CrawlerResultResponse toResultResponse(CrawlerResultEntity entity) {
        return new CrawlerResultResponse(
                entity.id,
                entity.taskId,
                entity.provider,
                entity.model,
                entity.question,
                entity.answer,
                entity.brandMentioned,
                entity.mentionCount,
                entity.rankPosition,
                entity.answerLength,
                entity.durationMs,
                entity.status,
                entity.errorMessage,
                entity.createdAt,
                entity.sentimentType,
                entity.isCoreRecommendation,
                entity.sourceUrls
        );
    }

    private List<String> normalizeProviders(List<String> providers) {
        if (providers == null || providers.isEmpty()) {
            return List.of("deepseek");
        }
        return providers.stream().filter(p -> p != null && !p.isBlank()).distinct().toList();
    }

    private List<String> normalizeQuestions(List<String> questions) {
        if (questions == null) {
            return List.of();
        }
        return questions.stream().filter(q -> q != null && !q.isBlank()).distinct().toList();
    }

    private String normalize(String value, String defaultValue) {
        return value != null && !value.isBlank() ? value.trim() : defaultValue;
    }

    private String toJson(List<String> list) {
        try {
            return objectMapper.writeValueAsString(list != null ? list : List.of());
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<String> fromJson(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    /**
     * 保存当前线程的用户上下文，供异步任务恢复。
     */
    private record AsyncContext(Long userId, Long tenantId, String role, String username) {
        static AsyncContext capture() {
            return new AsyncContext(
                    UserContext.getUserId(),
                    UserContext.getTenantId(),
                    UserContext.getRole(),
                    UserContext.getUsername()
            );
        }

        void apply() {
            UserContext.clear();
            if (userId != null) UserContext.setUserId(userId);
            if (tenantId != null) UserContext.setTenantId(tenantId);
            if (role != null) UserContext.setRole(role);
            if (username != null) UserContext.setUsername(username);
        }
    }

    /** 查找任务（仅供分析报告使用） */
    @Transactional(readOnly = true)
    public CrawlerTaskEntity findTaskById(Long taskId, Long tenantId) {
        LambdaQueryWrapper<CrawlerTaskEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CrawlerTaskEntity::getId, taskId);
        if (tenantId != null && tenantId > 0) {
            wrapper.eq(CrawlerTaskEntity::getTenantId, tenantId);
        } else if (UserContext.getUserId() != null) {
            wrapper.eq(CrawlerTaskEntity::getUserId, UserContext.getUserId());
        }
        return taskMapper.selectOne(wrapper);
    }

    /** 查找结果（仅供分析报告使用） */
    @Transactional(readOnly = true)
    public List<CrawlerResultEntity> findResultsByTaskId(Long taskId, Long tenantId) {
        LambdaQueryWrapper<CrawlerResultEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CrawlerResultEntity::getTaskId, taskId);
        if (tenantId != null && tenantId > 0) {
            wrapper.eq(CrawlerResultEntity::getTenantId, tenantId);
        }
        wrapper.orderByDesc(CrawlerResultEntity::getCreatedAt);
        return resultMapper.selectList(wrapper);
    }
}
