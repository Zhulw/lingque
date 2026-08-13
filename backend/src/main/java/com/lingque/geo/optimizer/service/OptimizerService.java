package com.lingque.geo.optimizer.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.collaboration.dto.CollaborationDtos.TaskCreateRequest;
import com.lingque.geo.collaboration.service.CollaborationService;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.optimizer.dto.OptimizerSuggestionResponse;
import com.lingque.geo.optimizer.dto.OptimizerTaskCreateRequest;
import com.lingque.geo.optimizer.dto.OptimizerTaskResponse;
import com.lingque.geo.optimizer.entity.OptimizerSuggestionEntity;
import com.lingque.geo.optimizer.entity.OptimizerTaskEntity;
import com.lingque.geo.optimizer.mapper.OptimizerSuggestionMapper;
import com.lingque.geo.optimizer.mapper.OptimizerTaskMapper;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class OptimizerService {

  private static final Logger log = LoggerFactory.getLogger(OptimizerService.class);

  private final OptimizerTaskMapper taskMapper;
  private final OptimizerSuggestionMapper suggestionMapper;
  private final AiGateway aiGateway;
  private final ObjectMapper objectMapper;
  private final TenantGuard tenantGuard;
  private final CollaborationService collaborationService;

  public OptimizerService(
      OptimizerTaskMapper taskMapper,
      OptimizerSuggestionMapper suggestionMapper,
      AiGateway aiGateway,
      ObjectMapper objectMapper,
      TenantGuard tenantGuard,
      CollaborationService collaborationService) {
    this.taskMapper = taskMapper;
    this.suggestionMapper = suggestionMapper;
    this.aiGateway = aiGateway;
    this.objectMapper = objectMapper;
    this.tenantGuard = tenantGuard;
    this.collaborationService = collaborationService;
  }

  @Transactional
  public OptimizerTaskResponse createAndRun(OptimizerTaskCreateRequest request) {
    Long tenantId = tenantGuard.requireTenantId();
    Long userId = tenantGuard.requireUserId();

        OptimizerTaskEntity task = new OptimizerTaskEntity();
        task.tenantId = tenantId;
        task.userId = userId;
        task.name = request.name();
        task.brandName = request.brandName();
        task.industry = request.industry();
        task.targetKeywords = toJson(request.targetKeywords());
        task.status = "PENDING";
        task.suggestionCount = 0;
        task.highPriorityCount = 0;
        task.visibilityRunId = request.visibilityRunId();
        task.deleted = 0;
        taskMapper.insert(task);

        runOptimization(task);

        return getTask(task.id);
    }

    /**
     * 闭环1：从 VisibilityRun 自动创建的优化任务直接入库并异步执行。
     * 不依赖 UserContext，由系统自动触发。
     */
    @Transactional
    public void createAndRunFromEntity(OptimizerTaskEntity task) {
        taskMapper.insert(task);
        Runnable asyncWork = () -> CompletableFuture.runAsync(() -> {
          UserContext.setTenantId(task.tenantId);
          UserContext.setUserId(task.userId);
          try {
            runOptimization(task);
          } finally {
            UserContext.clear();
          }
        });

        if (TransactionSynchronizationManager.isActualTransactionActive()) {
          TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
              asyncWork.run();
            }
          });
        } else {
          asyncWork.run();
        }
    }

  public void runOptimization(OptimizerTaskEntity task) {
    try {
      task.status = "RUNNING";
      taskMapper.updateById(task);

      Long tenantId = task.tenantId;

      String systemPrompt = """
          你是一位 GEO（生成式搜索引擎优化）专家。
          你的任务是根据品牌的可见度数据、行业信息和目标关键词，
          生成具体的优化建议，帮助品牌提升在 AI 搜索结果中的可见度。

          请按以下 JSON 数组格式返回建议，每条建议包含：
          - category: 分类（CONTENT/META/TECHNICAL/COMPETITOR/KEYWORD）
          - priority: 优先级（HIGH/MEDIUM/LOW）
          - title: 建议标题（不超过100字）
          - description: 问题描述（不超过300字）
          - action: 具体行动建议（不超过300字）
          - impactScore: 影响分（0-100的数字）

          返回纯 JSON 数组，不要包含 markdown 代码块标记。
          生成 5-8 条建议。
          """;

      StringBuilder userPromptBuilder = new StringBuilder();
      userPromptBuilder.append("品牌名称：").append(task.brandName).append("\n");

      if (task.industry != null && !task.industry.isBlank()) {
        userPromptBuilder.append("行业：").append(task.industry).append("\n");
      }

      List<String> keywords = fromJson(task.targetKeywords);
      if (!keywords.isEmpty()) {
        userPromptBuilder.append("目标关键词：").append(String.join("、", keywords)).append("\n");
      }

      if (task.visibilityRunId != null) {
        userPromptBuilder.append("关联可见度监测任务ID：").append(task.visibilityRunId).append("\n");
      }

      userPromptBuilder.append("\n请基于以上信息，分析品牌在 AI 搜索中可能存在的问题，并给出优化建议。");

      AiChatResponse chatResult = aiGateway.invoke(
          tenantId,
          AiScenario.OPTIMIZER,
          new AiChatRequest(
              systemPrompt,
              userPromptBuilder.toString(),
              Map.of()
          )
      );

      List<OptimizerSuggestionEntity> suggestions = parseSuggestions(chatResult.answer(), task);

      for (OptimizerSuggestionEntity suggestion : suggestions) {
        suggestionMapper.insert(suggestion);
      }

      int highCount = (int) suggestions.stream()
          .filter(s -> "HIGH".equals(s.priority))
          .count();

      BigDecimal overallScore = calculateOverallScore(suggestions);

      task.status = "COMPLETED";
      task.suggestionCount = suggestions.size();
      task.highPriorityCount = highCount;
      task.overallScore = overallScore;
      taskMapper.updateById(task);

    } catch (Exception e) {
      log.error("优化任务执行失败, taskId={}", task.id, e);
      task.status = "FAILED";
      task.errorMessage = e.getMessage();
      taskMapper.updateById(task);
    }
  }

  private List<OptimizerSuggestionEntity> parseSuggestions(
      String aiAnswer, OptimizerTaskEntity task) {
    try {
      String json = extractJson(aiAnswer);
      List<Map<String, Object>> items = objectMapper.readValue(
          json, new TypeReference<List<Map<String, Object>>>() {});

      List<OptimizerSuggestionEntity> result = new ArrayList<>();
      Long tenantId = task.tenantId;

      for (Map<String, Object> item : items) {
        OptimizerSuggestionEntity entity = new OptimizerSuggestionEntity();
        entity.tenantId = tenantId;
        entity.taskId = task.id;
        entity.category = getString(item, "category", "CONTENT");
        entity.priority = getString(item, "priority", "MEDIUM");
        entity.title = getString(item, "title", "");
        entity.description = getString(item, "description", "");
        entity.action = getString(item, "action", "");
        entity.impactScore = getBigDecimal(item, "impactScore");
        entity.status = "OPEN";
        entity.deleted = 0;
        result.add(entity);
      }

      return result;
    } catch (Exception e) {
      log.warn("解析AI优化建议失败，使用默认建议", e);
      return generateDefaultSuggestions(task);
    }
  }

  private List<OptimizerSuggestionEntity> generateDefaultSuggestions(OptimizerTaskEntity task) {
    List<OptimizerSuggestionEntity> defaults = new ArrayList<>();
    Long tenantId = task.tenantId;
    List<String> keywords = fromJson(task.targetKeywords);

    OptimizerSuggestionEntity s1 = new OptimizerSuggestionEntity();
    s1.tenantId = tenantId;
    s1.taskId = task.id;
    s1.category = "CONTENT";
    s1.priority = "HIGH";
    s1.title = "增加品牌相关的高质量内容产出";
    s1.description = "当前品牌在 AI 搜索中的内容覆盖不足，需要围绕核心关键词持续产出专业内容。";
    s1.action = "针对每个目标关键词创建至少1篇深度文章，确保内容结构清晰、信息量充足。";
    s1.impactScore = new BigDecimal("75");
    s1.status = "OPEN";
    s1.deleted = 0;
    defaults.add(s1);

    OptimizerSuggestionEntity s2 = new OptimizerSuggestionEntity();
    s2.tenantId = tenantId;
    s2.taskId = task.id;
    s2.category = "KEYWORD";
    s2.priority = "HIGH";
    s2.title = "优化关键词布局策略";
    s2.description = "需要系统性地在标题、摘要和正文中布局目标关键词，提升 AI 模型的识别概率。";
    s2.action = "梳理" + (keywords.isEmpty() ? "目标关键词" : String.join("、", keywords)) + "，在内容中自然融入。";
    s2.impactScore = new BigDecimal("70");
    s2.status = "OPEN";
    s2.deleted = 0;
    defaults.add(s2);

    OptimizerSuggestionEntity s3 = new OptimizerSuggestionEntity();
    s3.tenantId = tenantId;
    s3.taskId = task.id;
    s3.category = "META";
    s3.priority = "MEDIUM";
    s3.title = "完善品牌知识库的结构化信息";
    s3.description = "品牌知识库信息越完整，AI 模型越容易在回答中引用品牌。";
    s3.action = "在品牌知识库中补充公司简介、核心优势、产品详情等结构化信息。";
    s3.impactScore = new BigDecimal("55");
    s3.status = "OPEN";
    s3.deleted = 0;
    defaults.add(s3);

    OptimizerSuggestionEntity s4 = new OptimizerSuggestionEntity();
    s4.tenantId = tenantId;
    s4.taskId = task.id;
    s4.category = "COMPETITOR";
    s4.priority = "MEDIUM";
    s4.title = "分析竞品内容策略并差异化布局";
    s4.description = "需要了解竞品在 AI 搜索中的表现，找到差异化内容切入点。";
    s4.action = "通过 AI 可见度监测功能分析竞品表现，找到品牌独有的优势维度。";
    s4.impactScore = new BigDecimal("50");
    s4.status = "OPEN";
    s4.deleted = 0;
    defaults.add(s4);

    return defaults;
  }

  private BigDecimal calculateOverallScore(List<OptimizerSuggestionEntity> suggestions) {
    if (suggestions.isEmpty()) {
      return BigDecimal.ZERO;
    }
    double avg = suggestions.stream()
        .filter(s -> s.impactScore != null)
        .mapToDouble(s -> s.impactScore.doubleValue())
        .average()
        .orElse(0);
    return BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP);
  }

  public PageResponse<OptimizerTaskResponse> pageTasks(int pageNo, int pageSize) {
    Long tenantId = tenantGuard.requireTenantId();
    LambdaQueryWrapper<OptimizerTaskEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(OptimizerTaskEntity::getTenantId, tenantId);
    wrapper.eq(OptimizerTaskEntity::getDeleted, 0);
    wrapper.orderByDesc(OptimizerTaskEntity::getCreatedAt);

    Page<OptimizerTaskEntity> page = taskMapper.selectPage(
        new Page<>(pageNo, pageSize), wrapper);

    List<OptimizerTaskResponse> records = page.getRecords().stream()
        .map(this::toResponse)
        .toList();

    return PageResponse.of(pageNo, pageSize, page.getTotal(), records);
  }

  public OptimizerTaskResponse getTask(Long id) {
    Long tenantId = tenantGuard.requireTenantId();
    OptimizerTaskEntity task = taskMapper.selectOne(new LambdaQueryWrapper<OptimizerTaskEntity>()
        .eq(OptimizerTaskEntity::getId, id)
        .eq(OptimizerTaskEntity::getTenantId, tenantId)
        .eq(OptimizerTaskEntity::getDeleted, 0));
    if (task == null) {
      throw new BizException("优化任务不存在");
    }

    return toResponse(task);
  }

  public List<OptimizerSuggestionResponse> getSuggestions(Long taskId) {
    Long tenantId = tenantGuard.requireTenantId();
    requireTask(taskId, tenantId);

    LambdaQueryWrapper<OptimizerSuggestionEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(OptimizerSuggestionEntity::getTaskId, taskId);
    wrapper.eq(OptimizerSuggestionEntity::getTenantId, tenantId);
    wrapper.eq(OptimizerSuggestionEntity::getDeleted, 0);
    wrapper.orderByDesc(OptimizerSuggestionEntity::getImpactScore);

    return suggestionMapper.selectList(wrapper).stream()
        .map(this::toSuggestionResponse)
        .toList();
  }

  @Transactional
  public void updateSuggestionStatus(Long suggestionId, String status) {
    Long tenantId = tenantGuard.requireTenantId();
    OptimizerSuggestionEntity entity = suggestionMapper.selectOne(
        new LambdaQueryWrapper<OptimizerSuggestionEntity>()
            .eq(OptimizerSuggestionEntity::getId, suggestionId)
            .eq(OptimizerSuggestionEntity::getTenantId, tenantId)
            .eq(OptimizerSuggestionEntity::getDeleted, 0));
    if (entity == null) {
      throw new BizException("优化建议不存在");
    }
    entity.status = status;
    suggestionMapper.updateById(entity);
  }

  /**
   * 将优化建议一键转为协作任务（建议转任务率提升）。
   * title 用建议标题，description 用建议 description+action，assignerId 用当前用户。
   */
  @Transactional
  public Long convertSuggestionToTask(Long suggestionId, Long assigneeId, String dueAt) {
    Long tenantId = tenantGuard.requireTenantId();
    OptimizerSuggestionEntity entity = suggestionMapper.selectOne(
        new LambdaQueryWrapper<OptimizerSuggestionEntity>()
            .eq(OptimizerSuggestionEntity::getId, suggestionId)
            .eq(OptimizerSuggestionEntity::getTenantId, tenantId)
            .eq(OptimizerSuggestionEntity::getDeleted, 0));
    if (entity == null) {
      throw new BizException("优化建议不存在");
    }

    String description = entity.description;
    if (entity.action != null && !entity.action.isBlank()) {
      description = (description == null || description.isBlank() ? "" : description) + "\n行动建议：" + entity.action;
    }

    TaskCreateRequest request = new TaskCreateRequest(
        entity.title, description, assigneeId, dueAt, null);
    return collaborationService.createTask(request).id();
  }

  @Transactional
  public void deleteTask(Long id) {
    Long tenantId = tenantGuard.requireTenantId();
    requireTask(id, tenantId);

    taskMapper.deleteById(id);

    LambdaQueryWrapper<OptimizerSuggestionEntity> suggestionWrapper = new LambdaQueryWrapper<>();
    suggestionWrapper.eq(OptimizerSuggestionEntity::getTaskId, id);
    suggestionWrapper.eq(OptimizerSuggestionEntity::getTenantId, tenantId);
    suggestionMapper.delete(suggestionWrapper);
  }

  private OptimizerTaskEntity requireTask(Long id, Long tenantId) {
    OptimizerTaskEntity task = taskMapper.selectOne(new LambdaQueryWrapper<OptimizerTaskEntity>()
        .eq(OptimizerTaskEntity::getId, id)
        .eq(OptimizerTaskEntity::getTenantId, tenantId)
        .eq(OptimizerTaskEntity::getDeleted, 0));
    if (task == null) {
      throw new BizException("优化任务不存在");
    }
    return task;
  }

  private OptimizerTaskResponse toResponse(OptimizerTaskEntity task) {
    List<OptimizerSuggestionResponse> suggestions = getSuggestions(task.id);
    return new OptimizerTaskResponse(
        task.id,
        task.name,
        task.brandName,
        task.industry,
        fromJson(task.targetKeywords),
        task.status,
        task.overallScore,
        task.suggestionCount,
        task.highPriorityCount,
        task.visibilityRunId,
        task.errorMessage,
        task.createdAt,
        task.updatedAt,
        suggestions
    );
  }

  private OptimizerSuggestionResponse toSuggestionResponse(OptimizerSuggestionEntity entity) {
    return new OptimizerSuggestionResponse(
        entity.id,
        entity.category,
        entity.priority,
        entity.title,
        entity.description,
        entity.action,
        entity.impactScore,
        entity.status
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

  private String extractJson(String text) {
    if (text == null) return "[]";
    String trimmed = text.trim();
    if (trimmed.startsWith("```")) {
      int start = trimmed.indexOf('[');
      int end = trimmed.lastIndexOf(']');
      if (start >= 0 && end > start) {
        return trimmed.substring(start, end + 1);
      }
    }
    if (trimmed.startsWith("[")) {
      return trimmed;
    }
    int start = trimmed.indexOf('[');
    int end = trimmed.lastIndexOf(']');
    if (start >= 0 && end > start) {
      return trimmed.substring(start, end + 1);
    }
    return "[]";
  }

  private String getString(Map<String, Object> map, String key, String defaultValue) {
    Object value = map.get(key);
    return value != null ? value.toString() : defaultValue;
  }

  private BigDecimal getBigDecimal(Map<String, Object> map, String key) {
    Object value = map.get(key);
    if (value == null) return BigDecimal.ZERO;
    try {
      return new BigDecimal(value.toString()).setScale(2, RoundingMode.HALF_UP);
    } catch (Exception e) {
      return BigDecimal.ZERO;
    }
  }
}
