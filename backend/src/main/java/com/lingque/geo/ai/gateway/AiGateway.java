package com.lingque.geo.ai.gateway;

import com.lingque.geo.ai.config.AiProviderConfig;
import com.lingque.geo.ai.config.AiProviderRegistry;
import com.lingque.geo.ai.exception.AiException;
import com.lingque.geo.ai.fallback.AiFallbackRegistry;
import com.lingque.geo.ai.gateway.AiCircuitBreakerWrapper;
import com.lingque.geo.ai.metrics.AiMetrics;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.ai.provider.AiProvider;
import com.lingque.geo.ai.service.AiProviderConfigService;
import com.lingque.geo.ai.usage.AiApiUsageService;
import com.lingque.geo.subscription.enums.QuotaResourceType;
import com.lingque.geo.subscription.service.SubscriptionService;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * AI 调用统一网关。
 *
 * <p>收敛所有 LLM 调用入口，提供：
 * <ul>
 *   <li>按场景选择 Provider 列表（主备 / 多模型）</li>
 *   <li>本地并发限流（按 provider + scenario）</li>
 *   <li>失败重试（仅对 retryable 异常）</li>
 *   <li>主 Provider 失败后备到其他 Provider</li>
 *   <li>统一记录 API 调用与成本</li>
 *   <li>业务场景允许时返回降级结果</li>
 * </ul>
 */
@Component
public class AiGateway {

    private static final Logger logger = LoggerFactory.getLogger(AiGateway.class);

    private final AiProviderConfigService configService;
    private final AiProviderRegistry providerRegistry;
    private final AiApiUsageService usageService;
    private final AiFallbackRegistry fallbackRegistry;
    private final AiMetrics metrics;
    private final SubscriptionService subscriptionService;
    private final JdbcTemplate jdbcTemplate;
    private final AiCircuitBreakerWrapper circuitBreakerWrapper;

    /**
     * 本地并发限流器：key = provider:scenario，value = Semaphore。
     * <p>多实例部署时不共享，后续可升级为 Redis 分布式限流。
     */
    private final Map<String, Semaphore> limiters = new ConcurrentHashMap<>();

    /**
     * AI 场景到套餐额度资源类型的映射。
     */
    private static final EnumMap<AiScenario, QuotaResourceType> SCENARIO_QUOTA_MAP = new EnumMap<>(AiScenario.class);

    static {
        SCENARIO_QUOTA_MAP.put(AiScenario.VISIBILITY, QuotaResourceType.AI_VISIBILITY_CHECK);
        SCENARIO_QUOTA_MAP.put(AiScenario.CONTENT_GENERATION, QuotaResourceType.ARTICLE_GENERATE);
        SCENARIO_QUOTA_MAP.put(AiScenario.KEYWORD_EXPAND, QuotaResourceType.API_REQUEST);
        SCENARIO_QUOTA_MAP.put(AiScenario.EEAT, QuotaResourceType.EEAT_ASSESSMENT);
        SCENARIO_QUOTA_MAP.put(AiScenario.RECHECK, QuotaResourceType.API_REQUEST);
        SCENARIO_QUOTA_MAP.put(AiScenario.ASSISTANT, QuotaResourceType.API_REQUEST);
        SCENARIO_QUOTA_MAP.put(AiScenario.CRAWLER, QuotaResourceType.CRAWLER_TASK);
        SCENARIO_QUOTA_MAP.put(AiScenario.OPTIMIZER, QuotaResourceType.CONTENT_OPTIMIZER);
        SCENARIO_QUOTA_MAP.put(AiScenario.WEB_CRAWL, QuotaResourceType.API_REQUEST);
        SCENARIO_QUOTA_MAP.put(AiScenario.GEO_WORKBENCH, QuotaResourceType.CONTENT_OPTIMIZER);
    }

    public AiGateway(AiProviderConfigService configService,
                     AiProviderRegistry providerRegistry,
                     AiApiUsageService usageService,
                     AiFallbackRegistry fallbackRegistry,
                     AiMetrics metrics,
                     SubscriptionService subscriptionService,
                     JdbcTemplate jdbcTemplate,
                     AiCircuitBreakerWrapper circuitBreakerWrapper) {
        this.configService = configService;
        this.providerRegistry = providerRegistry;
        this.usageService = usageService;
        this.fallbackRegistry = fallbackRegistry;
        this.metrics = metrics;
        this.subscriptionService = subscriptionService;
        this.jdbcTemplate = jdbcTemplate;
        this.circuitBreakerWrapper = circuitBreakerWrapper;
    }

    /**
     * 调用 AI，按场景自动选择可用 Provider。
     */
    public AiChatResponse invoke(Long tenantId, AiScenario scenario, AiChatRequest request) {
        return invoke(tenantId, scenario, request, null);
    }

    /**
     * 调用 AI，可指定首选 Provider。
     */
    public AiChatResponse invoke(Long tenantId,
                                 AiScenario scenario,
                                 AiChatRequest request,
                                 String preferredProvider) {
        return invokeInternal(tenantId, scenario, request, preferredProvider, false);
    }

    /**
     * Executes a call whose batch quota was already reserved by the business
     * service, avoiding a second charge for every item in that batch.
     */
    public AiChatResponse invokeWithReservedQuota(Long tenantId,
                                                  AiScenario scenario,
                                                  AiChatRequest request,
                                                  String preferredProvider) {
        return invokeInternal(tenantId, scenario, request, preferredProvider, true);
    }

    private AiChatResponse invokeInternal(Long tenantId,
                                          AiScenario scenario,
                                          AiChatRequest request,
                                          String preferredProvider,
                                          boolean quotaReserved) {
        if (scenario == null) {
            throw new IllegalArgumentException("AI 调用场景不能为空");
        }
        AiChatRequest actualRequest = request.scenario() == null ? request.withScenario(scenario) : request;
        String traceId = actualRequest.traceId();

        // Track whether we consumed quota so we can refund on total failure.
        final boolean quotaConsumed;
        if (quotaReserved) {
            quotaConsumed = false; // caller already reserved, we don't touch quota here
        } else {
            quotaConsumed = !consumeQuota(tenantId, scenario);
            if (quotaConsumed) {
                // Quota was not available (already depleted) — try fallback before giving up.
                if (fallbackRegistry.supports(scenario)) {
                    AiChatResponse fallback = fallbackRegistry.fallback(scenario, actualRequest);
                    if (fallback != null) {
                        usageService.recordSuccess(tenantId, null, scenario, traceId, null, fallback);
                        metrics.recordCall(fallback.provider(), fallback.model(), scenario, "QUOTA_FALLBACK", 0L);
                        logger.info("AI 调用因额度不足已降级: scenario={}, traceId={}", scenario, traceId);
                        return fallback;
                    }
                }
                throw new AiException(
                        "套餐额度不足，场景=" + scenario,
                        preferredProvider,
                        scenario,
                        null,
                        false,
                        0L
                );
            }
        }

        List<AiProviderConfig> candidates = resolveCandidates(tenantId, scenario, preferredProvider);
        if (candidates.isEmpty()) {
            // 无可用 Provider 时，优先尝试业务降级，避免直接抛出异常导致前端 500/400
            if (fallbackRegistry.supports(scenario)) {
                AiChatResponse fallback = fallbackRegistry.fallback(scenario, actualRequest);
                if (fallback != null) {
                    usageService.recordSuccess(tenantId, null, scenario, traceId, null, fallback);
                    metrics.recordCall(fallback.provider(), fallback.model(), scenario, "NO_PROVIDER_FALLBACK", fallback.durationMs() == null ? 0L : fallback.durationMs());
                    logger.info("AI 调用无可用 Provider，已降级: scenario={}, traceId={}", scenario, traceId);
                    return fallback;
                }
            }
            throw new AiException(
                    "没有可用的 AI Provider，场景=" + scenario,
                    preferredProvider,
                    scenario,
                    null,
                    false,
                    0L
            );
        }

        List<Throwable> failures = new ArrayList<>();
        long gatewayStart = System.currentTimeMillis();

        for (AiProviderConfig config : candidates) {
            AiProvider provider = providerRegistry.get(config.provider());
            if (provider == null) {
                logger.warn("Provider 未注册: {}", config.provider());
                continue;
            }

            AiChatResponse response = tryProviderWithRetries(tenantId, scenario, traceId, config, provider, actualRequest, failures);
            if (response != null) {
                return response;
            }
        }

        // 全部 Provider 失败，尝试业务降级
        if (fallbackRegistry.supports(scenario)) {
            long durationMs = System.currentTimeMillis() - gatewayStart;
            AiChatResponse fallback = fallbackRegistry.fallback(scenario, actualRequest);
            if (fallback != null) {
                usageService.recordSuccess(tenantId, null, scenario, traceId, null, fallback);
                metrics.recordCall(fallback.provider(), fallback.model(), scenario, "FALLBACK", fallback.durationMs() == null ? 0L : fallback.durationMs());
                logger.info("AI 调用已降级: scenario={}, traceId={}", scenario, traceId);
                return fallback;
            }
        }

        // 无降级策略，抛出聚合异常
        long totalDurationMs = System.currentTimeMillis() - gatewayStart;
        String message = buildFailureMessage(failures, candidates);
        throw new AiException(
                message,
                preferredProvider,
                scenario,
                null,
                isAnyRetryable(failures),
                totalDurationMs
        );
    }

    private List<AiProviderConfig> resolveCandidates(Long tenantId, AiScenario scenario, String preferredProvider) {
        List<AiProviderConfig> available = configService.resolveAvailable(tenantId, scenario);
        // 健康感知：跳过最近健康探测失败或调用刚失败的引擎（首选引擎除外，避免用户显式选择被无视）
        List<AiProviderConfig> healthy = new ArrayList<>();
        for (AiProviderConfig config : available) {
            if (preferredProvider != null && preferredProvider.equalsIgnoreCase(config.provider())) {
                healthy.add(config);
                continue;
            }
            if (isRecentlyFailed(config.provider())) {
                logger.warn("Provider {} 最近探测/调用失败，自动切换备用引擎", config.provider());
                continue;
            }
            healthy.add(config);
        }
        if (healthy.isEmpty()) {
            // 全部被过滤时仍按原候选尝试，避免引擎全部故障时业务完全不可用
            healthy = available;
        }
        if (preferredProvider == null || preferredProvider.isBlank()) {
            return healthy;
        }
        AiProviderConfig preferred = healthy.stream()
                .filter(c -> preferredProvider.equalsIgnoreCase(c.provider()))
                .findFirst()
                .orElse(null);
        if (preferred == null) {
            logger.warn("首选 Provider {} 不可用，将使用其他可用 Provider", preferredProvider);
            return healthy;
        }
        List<AiProviderConfig> ordered = new ArrayList<>();
        ordered.add(preferred);
        healthy.stream()
                .filter(c -> !preferredProvider.equalsIgnoreCase(c.provider()))
                .forEach(ordered::add);
        return ordered;
    }

    /** 6 小时内有健康探测失败记录或运行时失败记录的引擎视为故障，参与候选排序时优先跳过 */
    private boolean isRecentlyFailed(String provider) {
        try {
            List<String> errors = jdbcTemplate.query(
                    "SELECT last_error_message FROM visibility_provider_config"
                            + " WHERE tenant_id = 0 AND user_id = 0 AND provider = ? AND deleted = 0"
                            + " AND last_error_message IS NOT NULL AND last_error_message <> ''"
                            + " AND last_verified_at > NOW() - INTERVAL '6 hours'"
                            + " ORDER BY updated_at DESC LIMIT 1",
                    (rs, i) -> rs.getString(1), provider);
            return !errors.isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    /** 运行时失败也同步到健康表，让后续调用立即可感知，无需等待下一轮探测 */
    private void recordProviderFailure(String provider, String error) {
        try {
            jdbcTemplate.update("""
                    UPDATE visibility_provider_config
                    SET last_error_message = ?, last_verified_at = NOW(), updated_at = NOW()
                    WHERE tenant_id = 0 AND user_id = 0 AND provider = ? AND deleted = 0
                    """, error, provider);
        } catch (Exception e) {
            logger.debug("记录 AI Provider 运行失败状态异常 provider={}: {}", provider, e.getMessage());
        }
    }

    private AiChatResponse tryProviderWithRetries(Long tenantId,
                                                  AiScenario scenario,
                                                  String traceId,
                                                  AiProviderConfig config,
                                                  AiProvider provider,
                                                  AiChatRequest request,
                                                  List<Throwable> failures) {
        int maxRetries = config.maxRetries() == null || config.maxRetries() < 0 ? 0 : config.maxRetries();
        int totalAttempts = maxRetries + 1;
        Semaphore semaphore = acquireLimiter(config);

        for (int attempt = 1; attempt <= totalAttempts; attempt++) {
            boolean acquired = false;
            long callStart = System.currentTimeMillis();
            try {
                acquired = semaphore.tryAcquire(config.timeoutSeconds() == null ? 60 : config.timeoutSeconds(), TimeUnit.SECONDS);
                if (!acquired) {
                    throw new AiException(
                            config.provider() + " 并发限流，无法获取执行许可",
                            config.provider(),
                            scenario,
                            429,
                            true,
                            System.currentTimeMillis() - callStart
                    );
                }

                AiChatResponse response = circuitBreakerWrapper.execute(
                        config.provider(),
                        scenario,
                        actualRequest,
                        () -> provider.chat(actualRequest)
                );
                usageService.recordSuccess(tenantId, null, scenario, traceId, config, response);
                recordMetrics(config, scenario, response, response.fallback() ? "FALLBACK" : "SUCCESS");
                logger.debug("AI 调用成功: provider={}, scenario={}, traceId={}", config.provider(), scenario, traceId);
                return response;
            } catch (AiException e) {
                failures.add(e);
                long durationMs = System.currentTimeMillis() - callStart;
                if (attempt == totalAttempts || !e.retryable()) {
                    usageService.recordFailure(tenantId, null, scenario, traceId,
                            config.provider(), config.model(), durationMs,
                            String.valueOf(e.statusCode()), e.getMessage());
                    metrics.recordCall(config.provider(), config.model(), scenario, "FAILED", durationMs);
                    recordProviderFailure(config.provider(), e.getMessage());
                    logger.warn("AI 调用最终失败: provider={}, scenario={}, status={}, retryable={}",
                            config.provider(), scenario, e.statusCode(), e.retryable());
                    return null;
                }
                logger.warn("AI 调用失败，将重试: provider={}, scenario={}, attempt={}/{}, error={}",
                        config.provider(), scenario, attempt, totalAttempts, e.getMessage());
            } catch (Exception e) {
                failures.add(e);
                long durationMs = System.currentTimeMillis() - callStart;
                usageService.recordFailure(tenantId, null, scenario, traceId,
                        config.provider(), config.model(), durationMs,
                        null, e.getMessage());
                metrics.recordCall(config.provider(), config.model(), scenario, "FAILED", durationMs);
                recordProviderFailure(config.provider(), e.getMessage());
                logger.warn("AI 调用非预期异常: provider={}, scenario={}", config.provider(), scenario, e);
                return null;
            } finally {
                if (acquired) {
                    semaphore.release();
                }
            }
        }
        return null;
    }

    private Semaphore acquireLimiter(AiProviderConfig config) {
        String key = config.provider() + ":" + (config.scenario() == null ? "default" : config.scenario().name());
        int concurrency = config.concurrencyLimit() == null || config.concurrencyLimit() <= 0 ? 1 : config.concurrencyLimit();
        return limiters.computeIfAbsent(key, k -> new Semaphore(concurrency));
    }

    /**
     * 按场景消耗套餐额度。tenantId 为空时（如可用性探测）跳过检查。
     */
    private boolean consumeQuota(Long tenantId, AiScenario scenario) {
        if (tenantId == null || subscriptionService == null) {
            return true;
        }
        QuotaResourceType resourceType = SCENARIO_QUOTA_MAP.get(scenario);
        if (resourceType == null) {
            return true;
        }
        return subscriptionService.checkAndConsumeQuota(tenantId, resourceType.getCode(), 1L);
    }

    private String buildFailureMessage(List<Throwable> failures, List<AiProviderConfig> candidates) {
        if (failures.isEmpty()) {
            return "所有 AI Provider 均不可用: " + candidates.stream().map(AiProviderConfig::provider).toList();
        }
        Throwable last = failures.get(failures.size() - 1);
        return "AI 调用全部失败，最后一个异常: " + last.getMessage();
    }

    private boolean isAnyRetryable(List<Throwable> failures) {
        return failures.stream().anyMatch(t -> t instanceof AiException e && e.retryable());
    }

    private void recordMetrics(AiProviderConfig config, AiScenario scenario, AiChatResponse response, String status) {
        long durationMs = response.durationMs() == null ? 0L : response.durationMs();
        metrics.recordCall(response.provider(), response.model(), scenario, status, durationMs);
        if (!response.fallback()) {
            if (response.promptTokens() != null && response.promptTokens() > 0) {
                metrics.recordTokens(response.provider(), response.model(), "prompt", response.promptTokens());
            }
            if (response.completionTokens() != null && response.completionTokens() > 0) {
                metrics.recordTokens(response.provider(), response.model(), "completion", response.completionTokens());
            }
        }
    }
}
