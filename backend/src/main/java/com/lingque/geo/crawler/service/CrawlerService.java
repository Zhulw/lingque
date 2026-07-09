package com.lingque.geo.crawler.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.subscription.service.SubscriptionService;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.crawler.dto.CrawlerResultResponse;
import com.lingque.geo.crawler.dto.CrawlerTaskCreateRequest;
import com.lingque.geo.crawler.dto.CrawlerTaskResponse;
import com.lingque.geo.crawler.entity.CrawlerResultEntity;
import com.lingque.geo.crawler.entity.CrawlerTaskEntity;
import com.lingque.geo.crawler.mapper.CrawlerResultMapper;
import com.lingque.geo.crawler.mapper.CrawlerTaskMapper;
import com.lingque.geo.visibility.analyzer.BrandMentionAnalyzer;
import com.lingque.geo.visibility.dto.AiChatRequest;
import com.lingque.geo.visibility.dto.AiChatResult;
import com.lingque.geo.visibility.provider.AiProvider;
import com.lingque.geo.visibility.provider.AiProviderFactory;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CrawlerService {

  private static final Logger log = LoggerFactory.getLogger(CrawlerService.class);

  private final CrawlerTaskMapper taskMapper;
  private final CrawlerResultMapper resultMapper;
  private final AiProviderFactory aiProviderFactory;
  private final BrandMentionAnalyzer brandMentionAnalyzer;
  private final ObjectMapper objectMapper;
  private final SubscriptionService subscriptionService;

  public CrawlerService(
      CrawlerTaskMapper taskMapper,
      CrawlerResultMapper resultMapper,
      AiProviderFactory aiProviderFactory,
      BrandMentionAnalyzer brandMentionAnalyzer,
      ObjectMapper objectMapper,
      SubscriptionService subscriptionService) {
    this.taskMapper = taskMapper;
    this.resultMapper = resultMapper;
    this.aiProviderFactory = aiProviderFactory;
    this.brandMentionAnalyzer = brandMentionAnalyzer;
    this.objectMapper = objectMapper;
    this.subscriptionService = subscriptionService;
  }

  @Transactional
  public CrawlerTaskResponse createAndRun(CrawlerTaskCreateRequest request) {
    Long tenantId = UserContext.getTenantId();
    Long userId = UserContext.getUserId();

    List<String> providers = request.providers();
    if (providers == null || providers.isEmpty()) {
      providers = List.of("deepseek");
    }

    long totalQueries = (long) request.questions().size() * providers.size();
    if (!subscriptionService.checkAndConsumeQuota("CRAWLER_TASK", totalQueries)) {
      throw new BizException("爬虫抓取额度不足");
    }

    CrawlerTaskEntity task = new CrawlerTaskEntity();
    task.tenantId = tenantId;
    task.userId = userId;
    task.name = request.name();
    task.brandName = request.brandName();
    task.brandDomain = request.brandDomain();
    task.questionsJson = toJson(request.questions());
    task.providersJson = toJson(providers);
    task.status = "PENDING";
    task.totalQueries = request.questions().size() * providers.size();
    task.indexedCount = 0;
    task.notIndexedCount = 0;
    task.deleted = 0;
    taskMapper.insert(task);

    runCrawl(task, request.questions(), providers);

    return getTask(task.id);
  }

  public void runCrawl(CrawlerTaskEntity task, List<String> questions, List<String> providers) {
    try {
      task.status = "RUNNING";
      taskMapper.updateById(task);

      int indexedCount = 0;
      int notIndexedCount = 0;

      for (String providerCode : providers) {
        AiProvider provider;
        try {
          provider = aiProviderFactory.getProvider(providerCode);
        } catch (Exception e) {
          log.warn("Provider不可用: {}", providerCode, e);
          continue;
        }

        for (String question : questions) {
          CrawlerResultEntity result = crawlSingleQuestion(
              task, provider, providerCode, question);
          resultMapper.insert(result);

          if (Boolean.TRUE.equals(result.brandMentioned)) {
            indexedCount++;
          } else {
            notIndexedCount++;
          }
        }
      }

      int total = indexedCount + notIndexedCount;
      BigDecimal coverageRate = BigDecimal.ZERO;
      if (total > 0) {
        coverageRate = BigDecimal.valueOf(indexedCount)
            .multiply(BigDecimal.valueOf(100))
            .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
      }

      task.status = "COMPLETED";
      task.indexedCount = indexedCount;
      task.notIndexedCount = notIndexedCount;
      task.coverageRate = coverageRate;
      taskMapper.updateById(task);

    } catch (Exception e) {
      log.error("抓取任务执行失败, taskId={}", task.id, e);
      task.status = "FAILED";
      task.errorMessage = e.getMessage();
      taskMapper.updateById(task);
    }
  }

  private CrawlerResultEntity crawlSingleQuestion(
      CrawlerTaskEntity task, AiProvider provider, String providerCode, String question) {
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
          """;

      AiChatResult chatResult = provider.chat(new AiChatRequest(
          systemPrompt,
          question,
          Map.of()
      ));

      String answer = chatResult.answer();
      result.answer = answer;
      result.model = chatResult.model();
      result.answerLength = answer != null ? answer.length() : 0;

      BrandMentionAnalyzer.BrandMentionResult mentionResult =
          brandMentionAnalyzer.analyze(answer, task.brandName, List.of(), task.brandDomain);

      result.brandMentioned = mentionResult.mentioned();
      result.mentionCount = mentionResult.mentionCount();
      result.rankPosition = mentionResult.firstPosition();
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

  public PageResponse<CrawlerTaskResponse> pageTasks(int pageNo, int pageSize) {
    Long tenantId = UserContext.getTenantId();
    LambdaQueryWrapper<CrawlerTaskEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(CrawlerTaskEntity::getTenantId, tenantId);
    wrapper.orderByDesc(CrawlerTaskEntity::getCreatedAt);

    Page<CrawlerTaskEntity> page = taskMapper.selectPage(
        new Page<>(pageNo, pageSize), wrapper);

    List<CrawlerTaskResponse> records = page.getRecords().stream()
        .map(this::toResponse)
        .toList();

    return PageResponse.of(pageNo, pageSize, page.getTotal(), records);
  }

  public CrawlerTaskResponse getTask(Long id) {
    Long tenantId = UserContext.getTenantId();
    CrawlerTaskEntity task = taskMapper.selectById(id);
    if (task == null || (tenantId != null && !tenantId.equals(task.tenantId))) {
      throw new BizException("抓取任务不存在");
    }
    return toResponse(task);
  }

  public List<CrawlerResultResponse> getResults(Long taskId) {
    Long tenantId = UserContext.getTenantId();
    LambdaQueryWrapper<CrawlerResultEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(CrawlerResultEntity::getTaskId, taskId);
    if (tenantId != null) {
      wrapper.eq(CrawlerResultEntity::getTenantId, tenantId);
    }
    wrapper.orderByDesc(CrawlerResultEntity::getCreatedAt);

    return resultMapper.selectList(wrapper).stream()
        .map(this::toResultResponse)
        .toList();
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
        task.errorMessage,
        task.createdAt,
        task.updatedAt
    );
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
        entity.createdAt
    );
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
}
