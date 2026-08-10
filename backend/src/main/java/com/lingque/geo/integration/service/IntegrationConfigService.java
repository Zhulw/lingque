package com.lingque.geo.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.integration.dto.IntegrationConfigRequest;
import com.lingque.geo.integration.dto.IntegrationConfigResponse;
import com.lingque.geo.integration.entity.IntegrationConfigEntity;
import com.lingque.geo.integration.mapper.IntegrationConfigMapper;
import com.lingque.geo.knowledge.security.PublicHttpUrlValidator;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class IntegrationConfigService extends ServiceImpl<IntegrationConfigMapper, IntegrationConfigEntity> {

  private static final String STATUS_NOT_CONNECTED = "not_connected";
  private static final String STATUS_CONNECTED = "connected";
  private static final String STATUS_FAILED = "failed";

  private final TenantGuard tenantGuard;
  private final ObjectMapper objectMapper;
  private final HttpClient httpClient = HttpClient.newBuilder()
      .connectTimeout(Duration.ofSeconds(8))
      .followRedirects(HttpClient.Redirect.NEVER)
      .build();

  public IntegrationConfigService(TenantGuard tenantGuard, ObjectMapper objectMapper) {
    this.tenantGuard = tenantGuard;
    this.objectMapper = objectMapper;
  }

  public List<IntegrationConfigResponse> listConfigs() {
    Long tenantId = tenantGuard.requireTenantId();
    return list(new LambdaQueryWrapper<IntegrationConfigEntity>()
            .eq(IntegrationConfigEntity::getTenantId, tenantId)
            .orderByDesc(IntegrationConfigEntity::getCreatedAt))
        .stream()
        .map(entity -> IntegrationConfigResponse.from(entity, objectMapper))
        .toList();
  }

  public IntegrationConfigResponse create(IntegrationConfigRequest request) {
    Long tenantId = tenantGuard.requireTenantId();
    Long userId = tenantGuard.requireUserId();
    validate(request);

    IntegrationConfigEntity entity = new IntegrationConfigEntity();
    entity.tenantId = tenantId;
    entity.userId = userId;
    entity.type = request.type().trim();
    entity.name = request.name().trim();
    entity.enabled = Boolean.FALSE.equals(request.enabled()) ? 0 : 1;
    entity.configJson = toJson(request.config());
    entity.status = STATUS_NOT_CONNECTED;
    entity.deleted = 0;
    save(entity);
    return IntegrationConfigResponse.from(entity, objectMapper);
  }

  public IntegrationConfigResponse update(Long id, IntegrationConfigRequest request) {
    Long tenantId = tenantGuard.requireTenantId();
    IntegrationConfigEntity entity = requireOwned(id, tenantId);
    validate(request);

    entity.type = request.type().trim();
    entity.name = request.name().trim();
    entity.enabled = Boolean.FALSE.equals(request.enabled()) ? 0 : 1;
    entity.configJson = toJson(request.config());
    entity.status = STATUS_NOT_CONNECTED;
    updateById(entity);
    return IntegrationConfigResponse.from(entity, objectMapper);
  }

  public void delete(Long id) {
    Long tenantId = tenantGuard.requireTenantId();
    IntegrationConfigEntity entity = requireOwned(id, tenantId);
    removeById(entity.id);
  }

  public IntegrationConfigResponse test(Long id) {
    Long tenantId = tenantGuard.requireTenantId();
    IntegrationConfigEntity entity = requireOwned(id, tenantId);

    String message;
    boolean ok;
    try {
      Map<String, Object> config = parseConfig(entity);
      String url = config.get("url") == null ? null : String.valueOf(config.get("url"));
      if (!StringUtils.hasText(url)) {
        throw new BizException("缺少 Webhook 地址（config.url）");
      }
      ok = ping(url);
      message = ok ? "连接成功" : "连接失败：目标未返回 2xx 成功状态";
    } catch (Exception e) {
      ok = false;
      message = e instanceof BizException biz ? biz.getMessage() : "测试异常：" + safeMessage(e);
    }

    entity.status = ok ? STATUS_CONNECTED : STATUS_FAILED;
    entity.lastTestAt = OffsetDateTime.now();
    entity.lastTestMessage = message;
    updateById(entity);
    return IntegrationConfigResponse.from(entity, objectMapper);
  }

  private boolean ping(String rawUrl) throws Exception {
    URI uri = validateWebhookUrl(rawUrl);
    HttpRequest request = HttpRequest.newBuilder(uri)
        .timeout(Duration.ofSeconds(10))
        .header("Content-Type", "application/json;charset=UTF-8")
        .POST(HttpRequest.BodyPublishers.ofString(
            "{\"type\":\"probe\",\"message\":\"灵雀 GEO 集成连通性测试\"}"))
        .build();
    HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
    return response.statusCode() >= 200 && response.statusCode() < 300;
  }

  private void validate(IntegrationConfigRequest request) {
    if (!StringUtils.hasText(request.type())) {
      throw new BizException("集成类型不能为空");
    }
    if (!StringUtils.hasText(request.name())) {
      throw new BizException("集成名称不能为空");
    }
    if (request.config() != null && request.config().get("url") != null) {
      validateWebhookUrl(String.valueOf(request.config().get("url")));
    }
  }

  private URI validateWebhookUrl(String url) {
    URI uri = PublicHttpUrlValidator.validate(url);
    if (!"https".equalsIgnoreCase(uri.getScheme())) {
      throw new BizException("生产 Webhook 必须使用 HTTPS 地址");
    }
    return uri;
  }

  private IntegrationConfigEntity requireOwned(Long id, Long tenantId) {
    IntegrationConfigEntity entity = getOne(new LambdaQueryWrapper<IntegrationConfigEntity>()
        .eq(IntegrationConfigEntity::getId, id)
        .eq(IntegrationConfigEntity::getTenantId, tenantId));
    if (entity == null) {
      throw new BizException("集成配置不存在或无权访问");
    }
    return entity;
  }

  private String toJson(Map<String, Object> config) {
    if (config == null || config.isEmpty()) {
      return "{}";
    }
    try {
      return objectMapper.writeValueAsString(config);
    } catch (Exception e) {
      throw new BizException("集成配置格式不正确");
    }
  }

  @SuppressWarnings("unchecked")
  private Map<String, Object> parseConfig(IntegrationConfigEntity entity) {
    if (entity.configJson == null || entity.configJson.isBlank()) {
      return Map.of();
    }
    try {
      return objectMapper.readValue(entity.configJson, Map.class);
    } catch (Exception e) {
      throw new BizException("集成配置解析失败");
    }
  }

  private String safeMessage(Exception e) {
    return StringUtils.hasText(e.getMessage()) ? e.getMessage() : e.getClass().getSimpleName();
  }
}
