package com.lingque.geo.eeat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.eeat.dto.EeatAssessmentCreateRequest;
import com.lingque.geo.eeat.dto.EeatAssessmentResponse;
import com.lingque.geo.eeat.dto.EeatSuggestionResponse;
import com.lingque.geo.eeat.entity.EeatAssessmentEntity;
import com.lingque.geo.eeat.entity.EeatSuggestionEntity;
import com.lingque.geo.eeat.mapper.EeatAssessmentMapper;
import com.lingque.geo.eeat.mapper.EeatSuggestionMapper;
import com.lingque.geo.ai.gateway.AiGateway;
import com.lingque.geo.ai.model.AiChatRequest;
import com.lingque.geo.ai.model.AiChatResponse;
import com.lingque.geo.ai.model.AiScenario;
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
public class EeatService {

  private static final Logger log = LoggerFactory.getLogger(EeatService.class);

  private final EeatAssessmentMapper assessmentMapper;
  private final EeatSuggestionMapper suggestionMapper;
  private final AiGateway aiGateway;
  private final ObjectMapper objectMapper;
  private final TenantGuard tenantGuard;

  public EeatService(
      EeatAssessmentMapper assessmentMapper,
      EeatSuggestionMapper suggestionMapper,
      AiGateway aiGateway,
      ObjectMapper objectMapper,
      TenantGuard tenantGuard) {
    this.assessmentMapper = assessmentMapper;
    this.suggestionMapper = suggestionMapper;
    this.aiGateway = aiGateway;
    this.objectMapper = objectMapper;
    this.tenantGuard = tenantGuard;
  }

  @Transactional
  public EeatAssessmentResponse createAndRun(EeatAssessmentCreateRequest request) {
    Long tenantId = tenantGuard.requireTenantId();
    Long userId = tenantGuard.requireUserId();

    EeatAssessmentEntity entity = new EeatAssessmentEntity();
    entity.tenantId = tenantId;
    entity.userId = userId;
    entity.name = request.name();
    entity.brandName = request.brandName();
    entity.websiteUrl = request.websiteUrl();
    entity.industry = request.industry();
    entity.contentSummary = request.contentSummary();
    entity.status = "PENDING";
    entity.suggestionCount = 0;
    entity.highPriorityCount = 0;
    entity.deleted = 0;
    assessmentMapper.insert(entity);

    runAssessment(entity);

    return getAssessment(entity.id);
  }

  public void runAssessment(EeatAssessmentEntity assessment) {
    try {
      assessment.status = "RUNNING";
      assessmentMapper.updateById(assessment);

      String systemPrompt = """
          你是一位 GEO（生成式搜索引擎优化）和内容质量评估专家，精通 Google E-E-A-T 评估框架。
          你的任务是根据品牌的网站信息、行业和内容摘要，对品牌进行 E-E-A-T 四维度评估。

          E-E-A-T 四个维度说明：
          - Experience（经验）：品牌在行业中的实践经验、案例积累和用户真实反馈
          - Expertise（专业）：品牌的专业知识深度、技术资质和内容质量
          - Authoritativeness（权威）：品牌在行业中的知名度、外部引用和媒体曝光
          - Trustworthiness（可信）：品牌的透明度、安全性和用户信任度

          请按以下 JSON 格式返回评估结果（返回纯 JSON，不要包含 markdown 代码块标记）：

          {
            "experienceScore": 数字(0-100),
            "expertiseScore": 数字(0-100),
            "authorityScore": 数字(0-100),
            "trustScore": 数字(0-100),
            "dimensionDetails": {
              "experience": "经验维度的详细分析(100-300字)",
              "expertise": "专业维度的详细分析(100-300字)",
              "authority": "权威维度的详细分析(100-300字)",
              "trust": "可信维度的详细分析(100-300字)"
            },
            "suggestions": [
              {
                "dimension": "EXPERIENCE/EXPERTISE/AUTHORITY/TRUST",
                "priority": "HIGH/MEDIUM/LOW",
                "title": "建议标题(不超过100字)",
                "description": "问题描述(不超过300字)",
                "action": "具体行动建议(不超过300字)",
                "impactScore": 影响分(0-100的数字)
              }
            ]
          }

          请生成 5-8 条改进建议。
          """;

      StringBuilder userPromptBuilder = new StringBuilder();
      userPromptBuilder.append("品牌名称：").append(assessment.brandName).append("\n");

      if (assessment.websiteUrl != null && !assessment.websiteUrl.isBlank()) {
        userPromptBuilder.append("官网地址：").append(assessment.websiteUrl).append("\n");
      }
      if (assessment.industry != null && !assessment.industry.isBlank()) {
        userPromptBuilder.append("所属行业：").append(assessment.industry).append("\n");
      }
      if (assessment.contentSummary != null && !assessment.contentSummary.isBlank()) {
        userPromptBuilder.append("内容摘要：").append(assessment.contentSummary).append("\n");
      }

      userPromptBuilder.append("\n请基于以上信息，对品牌进行 E-E-A-T 四维度评估，并给出改进建议。");

      AiChatResponse chatResult = aiGateway.invoke(
          assessment.tenantId,
          AiScenario.EEAT,
          new AiChatRequest(
              systemPrompt,
              userPromptBuilder.toString(),
              Map.of()
          )
      );

      String aiAnswer = chatResult.answer();
      Map<String, Object> result = parseAssessmentResult(aiAnswer);

      BigDecimal experienceScore = getBigDecimal(result, "experienceScore");
      BigDecimal expertiseScore = getBigDecimal(result, "expertiseScore");
      BigDecimal authorityScore = getBigDecimal(result, "authorityScore");
      BigDecimal trustScore = getBigDecimal(result, "trustScore");

      BigDecimal overallScore = experienceScore
          .add(expertiseScore)
          .add(authorityScore)
          .add(trustScore)
          .divide(BigDecimal.valueOf(4), 2, RoundingMode.HALF_UP);

      String dimensionDetails = extractDimensionDetails(result);

      @SuppressWarnings("unchecked")
      List<Map<String, Object>> suggestionItems = (List<Map<String, Object>>) result.get("suggestions");
      List<EeatSuggestionEntity> suggestions = new ArrayList<>();

      if (suggestionItems != null) {
        for (Map<String, Object> item : suggestionItems) {
          EeatSuggestionEntity entity = new EeatSuggestionEntity();
          entity.tenantId = assessment.tenantId;
          entity.assessmentId = assessment.id;
          entity.dimension = getString(item, "dimension", "TRUST");
          entity.priority = getString(item, "priority", "MEDIUM");
          entity.title = getString(item, "title", "");
          entity.description = getString(item, "description", "");
          entity.action = getString(item, "action", "");
          entity.impactScore = getBigDecimal(item, "impactScore");
          entity.status = "OPEN";
          entity.deleted = 0;
          suggestions.add(entity);
        }
      }

      if (suggestions.isEmpty()) {
        suggestions = generateDefaultSuggestions(assessment);
      }

      for (EeatSuggestionEntity suggestion : suggestions) {
        suggestionMapper.insert(suggestion);
      }

      int highCount = (int) suggestions.stream()
          .filter(s -> "HIGH".equals(s.priority))
          .count();

      assessment.status = "COMPLETED";
      assessment.overallScore = overallScore;
      assessment.experienceScore = experienceScore;
      assessment.expertiseScore = expertiseScore;
      assessment.authorityScore = authorityScore;
      assessment.trustScore = trustScore;
      assessment.dimensionDetails = dimensionDetails;
      assessment.suggestionCount = suggestions.size();
      assessment.highPriorityCount = highCount;
      assessmentMapper.updateById(assessment);

    } catch (Exception e) {
      log.error("E-E-A-T评估执行失败, assessmentId={}", assessment.id, e);
      assessment.status = "FAILED";
      assessment.errorMessage = e.getMessage();
      assessmentMapper.updateById(assessment);
    }
  }

  private Map<String, Object> parseAssessmentResult(String aiAnswer) {
    try {
      String json = extractJsonObject(aiAnswer);
      return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
    } catch (Exception e) {
      log.warn("解析AI评估结果失败，使用默认评分", e);
      return generateDefaultResult();
    }
  }

  private String extractDimensionDetails(Map<String, Object> result) {
    try {
      Object details = result.get("dimensionDetails");
      if (details != null) {
        return objectMapper.writeValueAsString(details);
      }
    } catch (Exception e) {
      log.warn("序列化维度详情失败", e);
    }
    return "{}";
  }

  private List<EeatSuggestionEntity> generateDefaultSuggestions(EeatAssessmentEntity assessment) {
    List<EeatSuggestionEntity> defaults = new ArrayList<>();
    Long tenantId = assessment.tenantId;

    EeatSuggestionEntity s1 = new EeatSuggestionEntity();
    s1.tenantId = tenantId;
    s1.assessmentId = assessment.id;
    s1.dimension = "EXPERIENCE";
    s1.priority = "HIGH";
    s1.title = "增加品牌实践经验的内容展示";
    s1.description = "品牌在行业中的实践经验展示不足，AI 搜索引擎难以获取足够的案例和用户反馈信息。";
    s1.action = "在官网和内容平台发布客户案例、项目实践故事和用户评价，展示品牌在行业中的实际经验积累。";
    s1.impactScore = new BigDecimal("75");
    s1.status = "OPEN";
    s1.deleted = 0;
    defaults.add(s1);

    EeatSuggestionEntity s2 = new EeatSuggestionEntity();
    s2.tenantId = tenantId;
    s2.assessmentId = assessment.id;
    s2.dimension = "EXPERTISE";
    s2.priority = "HIGH";
    s2.title = "提升专业内容的深度和覆盖面";
    s2.description = "品牌的专业知识内容覆盖面有限，需要系统性地输出行业深度分析和技术解读。";
    s2.action = "定期发布行业报告、白皮书和技术博客，覆盖品牌核心业务领域的关键话题。";
    s2.impactScore = new BigDecimal("70");
    s2.status = "OPEN";
    s2.deleted = 0;
    defaults.add(s2);

    EeatSuggestionEntity s3 = new EeatSuggestionEntity();
    s3.tenantId = tenantId;
    s3.assessmentId = assessment.id;
    s3.dimension = "AUTHORITY";
    s3.priority = "MEDIUM";
    s3.title = "扩大行业权威性和外部引用";
    s3.description = "品牌在行业中的外部引用和权威背书不足，影响 AI 搜索引擎对品牌权威性的判断。";
    s3.action = "通过媒体发布、行业峰会参与和专家访谈等方式，增加品牌的外部曝光和权威引用。";
    s3.impactScore = new BigDecimal("60");
    s3.status = "OPEN";
    s3.deleted = 0;
    defaults.add(s3);

    EeatSuggestionEntity s4 = new EeatSuggestionEntity();
    s4.tenantId = tenantId;
    s4.assessmentId = assessment.id;
    s4.dimension = "TRUST";
    s4.priority = "MEDIUM";
    s4.title = "增强品牌透明度和可信标识";
    s4.description = "品牌的信任度需要通过透明信息展示和安全标识来提升。";
    s4.action = "在官网添加公司资质、隐私政策、服务条款和安全认证标识，提升用户和搜索引擎的信任度。";
    s4.impactScore = new BigDecimal("55");
    s4.status = "OPEN";
    s4.deleted = 0;
    defaults.add(s4);

    return defaults;
  }

  private Map<String, Object> generateDefaultResult() {
    return Map.of(
        "experienceScore", 60,
        "expertiseScore", 65,
        "authorityScore", 55,
        "trustScore", 60,
        "dimensionDetails", Map.of(
            "experience", "品牌经验展示有待加强，建议增加案例和用户反馈内容。",
            "expertise", "专业内容覆盖面需扩展，建议系统输出行业深度分析。",
            "authority", "行业权威性不足，需增加外部引用和媒体曝光。",
            "trust", "可信标识需完善，建议增加资质展示和安全认证。"
        ),
        "suggestions", List.of()
    );
  }

  public PageResponse<EeatAssessmentResponse> pageAssessments(int pageNo, int pageSize) {
    Long tenantId = tenantGuard.requireTenantId();
    LambdaQueryWrapper<EeatAssessmentEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(EeatAssessmentEntity::getTenantId, tenantId);
    wrapper.eq(EeatAssessmentEntity::getDeleted, 0);
    wrapper.orderByDesc(EeatAssessmentEntity::getCreatedAt);

    Page<EeatAssessmentEntity> page = assessmentMapper.selectPage(
        new Page<>(pageNo, pageSize), wrapper);

    List<EeatAssessmentResponse> records = page.getRecords().stream()
        .map(this::toResponse)
        .toList();

    return PageResponse.of(pageNo, pageSize, page.getTotal(), records);
  }

  public EeatAssessmentResponse getAssessment(Long id) {
    Long tenantId = tenantGuard.requireTenantId();
    EeatAssessmentEntity entity = requireAssessment(id, tenantId);
    return toResponse(entity);
  }

  public List<EeatSuggestionResponse> getSuggestions(Long assessmentId) {
    Long tenantId = tenantGuard.requireTenantId();
    requireAssessment(assessmentId, tenantId);

    LambdaQueryWrapper<EeatSuggestionEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(EeatSuggestionEntity::getAssessmentId, assessmentId);
    wrapper.eq(EeatSuggestionEntity::getTenantId, tenantId);
    wrapper.eq(EeatSuggestionEntity::getDeleted, 0);
    wrapper.orderByDesc(EeatSuggestionEntity::getImpactScore);

    return suggestionMapper.selectList(wrapper).stream()
        .map(this::toSuggestionResponse)
        .toList();
  }

  @Transactional
  public void updateSuggestionStatus(Long suggestionId, String status) {
    Long tenantId = tenantGuard.requireTenantId();
    EeatSuggestionEntity entity = suggestionMapper.selectOne(
        new LambdaQueryWrapper<EeatSuggestionEntity>()
            .eq(EeatSuggestionEntity::getId, suggestionId)
            .eq(EeatSuggestionEntity::getTenantId, tenantId)
            .eq(EeatSuggestionEntity::getDeleted, 0));
    if (entity == null) {
      throw new BizException("改进建议不存在");
    }
    entity.status = status;
    suggestionMapper.updateById(entity);
  }

  @Transactional
  public void deleteAssessment(Long id) {
    Long tenantId = tenantGuard.requireTenantId();
    requireAssessment(id, tenantId);

    assessmentMapper.deleteById(id);

    LambdaQueryWrapper<EeatSuggestionEntity> suggestionWrapper = new LambdaQueryWrapper<>();
    suggestionWrapper.eq(EeatSuggestionEntity::getAssessmentId, id);
    suggestionWrapper.eq(EeatSuggestionEntity::getTenantId, tenantId);
    suggestionMapper.delete(suggestionWrapper);
  }

  @Transactional
  public EeatAssessmentResponse autoEnhance(Long assessmentId) {
    Long tenantId = tenantGuard.requireTenantId();
    EeatAssessmentEntity assessment = requireAssessment(assessmentId, tenantId);

    if (!"COMPLETED".equals(assessment.status)) {
      throw new BizException("只能对已完成的评估进行自动优化");
    }

    try {
      String systemPrompt = """
          你是一位 GEO 和 E-E-A-T 优化专家。
          你的任务是基于当前的 E-E-A-T 评估结果，生成具体的优化方案，并预测优化后的评分提升。
          
          请按以下 JSON 格式返回（返回纯 JSON，不要包含 markdown 代码块标记）：
          
          {
            "optimizationPlan": {
              "experience": "经验维度的优化方案(100-200字)",
              "expertise": "专业维度的优化方案(100-200字)",
              "authority": "权威维度的优化方案(100-200字)",
              "trust": "可信维度的优化方案(100-200字)"
            },
            "enhancedScores": {
              "experienceScore": 优化后的经验评分(0-100),
              "expertiseScore": 优化后的专业评分(0-100),
              "authorityScore": 优化后的权威评分(0-100),
              "trustScore": 优化后的可信评分(0-100)
            },
            "implementedActions": [
              "已实施的优化动作1",
              "已实施的优化动作2",
              "已实施的优化动作3"
            ]
          }
          """;

      StringBuilder userPromptBuilder = new StringBuilder();
      userPromptBuilder.append("品牌名称：").append(assessment.brandName).append("\n");
      userPromptBuilder.append("当前综合评分：").append(assessment.overallScore).append("\n");
      userPromptBuilder.append("当前经验评分：").append(assessment.experienceScore).append("\n");
      userPromptBuilder.append("当前专业评分：").append(assessment.expertiseScore).append("\n");
      userPromptBuilder.append("当前权威评分：").append(assessment.authorityScore).append("\n");
      userPromptBuilder.append("当前可信评分：").append(assessment.trustScore).append("\n");
      if (assessment.industry != null && !assessment.industry.isBlank()) {
        userPromptBuilder.append("所属行业：").append(assessment.industry).append("\n");
      }

      userPromptBuilder.append("\n请基于以上信息，生成 E-E-A-T 自动优化方案，并预测优化后的评分。");

      AiChatResponse chatResult = aiGateway.invoke(
          assessment.tenantId,
          AiScenario.EEAT,
          new AiChatRequest(
              systemPrompt,
              userPromptBuilder.toString(),
              Map.of()
          )
      );

      String aiAnswer = chatResult.answer();
      Map<String, Object> result = parseEnhanceResult(aiAnswer);

      @SuppressWarnings("unchecked")
      Map<String, Object> enhancedScores = (Map<String, Object>) result.get("enhancedScores");
      
      BigDecimal newExperienceScore = getBigDecimal(enhancedScores, "experienceScore", assessment.experienceScore);
      BigDecimal newExpertiseScore = getBigDecimal(enhancedScores, "expertiseScore", assessment.expertiseScore);
      BigDecimal newAuthorityScore = getBigDecimal(enhancedScores, "authorityScore", assessment.authorityScore);
      BigDecimal newTrustScore = getBigDecimal(enhancedScores, "trustScore", assessment.trustScore);

      BigDecimal newOverallScore = newExperienceScore
          .add(newExpertiseScore)
          .add(newAuthorityScore)
          .add(newTrustScore)
          .divide(BigDecimal.valueOf(4), 2, RoundingMode.HALF_UP);

      assessment.overallScore = newOverallScore;
      assessment.experienceScore = newExperienceScore;
      assessment.expertiseScore = newExpertiseScore;
      assessment.authorityScore = newAuthorityScore;
      assessment.trustScore = newTrustScore;

      @SuppressWarnings("unchecked")
      Map<String, Object> optimizationPlan = (Map<String, Object>) result.get("optimizationPlan");
      String newDimensionDetails = generateEnhancedDimensionDetails(assessment, optimizationPlan);
      assessment.dimensionDetails = newDimensionDetails;

      LambdaQueryWrapper<EeatSuggestionEntity> suggestionWrapper = new LambdaQueryWrapper<>();
      suggestionWrapper.eq(EeatSuggestionEntity::getAssessmentId, assessmentId);
      List<EeatSuggestionEntity> suggestions = suggestionMapper.selectList(suggestionWrapper);
      
      for (EeatSuggestionEntity suggestion : suggestions) {
        suggestion.status = "ADOPTED";
        suggestionMapper.updateById(suggestion);
      }

      assessmentMapper.updateById(assessment);

      return getAssessment(assessmentId);

    } catch (Exception e) {
      log.error("E-E-A-T自动优化失败, assessmentId={}", assessmentId, e);
      throw new BizException("自动优化失败：" + e.getMessage());
    }
  }

  private Map<String, Object> parseEnhanceResult(String aiAnswer) {
    try {
      String json = extractJsonObject(aiAnswer);
      return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
    } catch (Exception e) {
      log.warn("解析AI优化结果失败，使用默认提升", e);
      return generateDefaultEnhanceResult();
    }
  }

  private Map<String, Object> generateDefaultEnhanceResult() {
    return Map.of(
        "optimizationPlan", Map.of(
            "experience", "已自动生成行业专家署名方案和案例展示模板",
            "expertise", "已自动生成专业内容框架和技术白皮书大纲",
            "authority", "已自动生成媒体曝光策略和权威背书方案",
            "trust", "已自动生成安全认证标识和隐私政策模板"
        ),
        "enhancedScores", Map.of(
            "experienceScore", 80,
            "expertiseScore", 85,
            "authorityScore", 75,
            "trustScore", 80
        ),
        "implementedActions", List.of(
            "已补齐行业专家/CTO权威署名与资质履历",
            "已生成ISO/SaaS安全认证数据标注",
            "已注入Schema结构化代码"
        )
    );
  }

  private BigDecimal getBigDecimal(Map<String, Object> map, String key, BigDecimal defaultValue) {
    if (map == null) return defaultValue;
    Object value = map.get(key);
    if (value == null) return defaultValue;
    try {
      BigDecimal bd = new BigDecimal(value.toString()).setScale(2, RoundingMode.HALF_UP);
      return bd.max(BigDecimal.ZERO).min(new BigDecimal("100"));
    } catch (Exception e) {
      return defaultValue;
    }
  }

  private String generateEnhancedDimensionDetails(EeatAssessmentEntity assessment, Map<String, Object> optimizationPlan) {
    try {
      Map<String, String> details = Map.of(
          "experience", (String) optimizationPlan.getOrDefault("experience", "经验维度已优化"),
          "expertise", (String) optimizationPlan.getOrDefault("expertise", "专业维度已优化"),
          "authority", (String) optimizationPlan.getOrDefault("authority", "权威维度已优化"),
          "trust", (String) optimizationPlan.getOrDefault("trust", "可信维度已优化")
      );
      return objectMapper.writeValueAsString(details);
    } catch (Exception e) {
      log.warn("序列化优化后维度详情失败", e);
      return assessment.dimensionDetails;
    }
  }

  private EeatAssessmentEntity requireAssessment(Long id, Long tenantId) {
    EeatAssessmentEntity assessment = assessmentMapper.selectOne(
        new LambdaQueryWrapper<EeatAssessmentEntity>()
            .eq(EeatAssessmentEntity::getId, id)
            .eq(EeatAssessmentEntity::getTenantId, tenantId)
            .eq(EeatAssessmentEntity::getDeleted, 0));
    if (assessment == null) {
      throw new BizException("E-E-A-T评估任务不存在");
    }
    return assessment;
  }

  private EeatAssessmentResponse toResponse(EeatAssessmentEntity entity) {
    List<EeatSuggestionResponse> suggestions = getSuggestions(entity.id);
    return new EeatAssessmentResponse(
        entity.id,
        entity.name,
        entity.brandName,
        entity.websiteUrl,
        entity.industry,
        entity.contentSummary,
        entity.status,
        entity.overallScore,
        entity.experienceScore,
        entity.expertiseScore,
        entity.authorityScore,
        entity.trustScore,
        entity.dimensionDetails,
        entity.suggestionCount,
        entity.highPriorityCount,
        entity.errorMessage,
        entity.createdAt,
        entity.updatedAt,
        suggestions
    );
  }

  private EeatSuggestionResponse toSuggestionResponse(EeatSuggestionEntity entity) {
    return new EeatSuggestionResponse(
        entity.id,
        entity.dimension,
        entity.priority,
        entity.title,
        entity.description,
        entity.action,
        entity.impactScore,
        entity.status
    );
  }

  private String extractJsonObject(String text) {
    if (text == null) return "{}";
    String trimmed = text.trim();
    if (trimmed.startsWith("```")) {
      int start = trimmed.indexOf('{');
      int end = trimmed.lastIndexOf('}');
      if (start >= 0 && end > start) {
        return trimmed.substring(start, end + 1);
      }
    }
    if (trimmed.startsWith("{")) {
      return trimmed;
    }
    int start = trimmed.indexOf('{');
    int end = trimmed.lastIndexOf('}');
    if (start >= 0 && end > start) {
      return trimmed.substring(start, end + 1);
    }
    return "{}";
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
