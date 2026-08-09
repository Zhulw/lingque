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
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

@Service
public class IntegrationConfigService extends ServiceImpl<IntegrationConfigMapper, IntegrationConfigEntity> {

  private static final String STATUS_NOT_CONNECTED = "not_connected";
  private static final String STATUS_CONNECTED = "connected";
  private static final String STATUS_FAILED = "failed";

  private final TenantGuard tenantGuard;
  private final ObjectMapper objectMapper;
  private final RestTemplate restTemplate = new RestTemplate();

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
    entity.enabled = Boolean.TRUE.equals(request.enabled()) ? 1 : 1;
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
    entity.enabled = Boolean.TRUE.equals(request.enabled()) ? 1 : 1;
    entity.configJson = toJson(request.config());
    if (STATUS_CONNECTED.equals(entity.status)) {
      entity.status = STATUS_NOT_CONNECTED;
    }
    updateById(entity);
    return IntegrationConfigResponse.from(entity, objectMapper);
  }

  public void delete(Long id) {
    Long tenantId = tenantGuard.requireTenantId();
    IntegrationConfigEntity entity = requireOwned(id, tenantId);
    removeById(entity.id);
  }

  /** 连通性测试：对 Webhook/机器人类集成发送一条探针消息 */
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
      message = ok ? "连接成功" : "连接失败：目标未返回成功状态";
    } catch (Exception e) {
      ok = false;
      message = e instanceof BizException biz ? biz.getMessage() : "测试异常：" + e.getMessage();
    }

    entity.status = ok ? STATUS_CONNECTED : STATUS_FAILED;
    entity.lastTestAt = OffsetDateTime.now();
    entity.lastTestMessage = message;
    updateById(entity);
    return IntegrationConfigResponse.from(entity, objectMapper);
  }

  private boolean ping(String url) {
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    HttpEntity<String> entity = new HttpEntity<>("{\"type\":\"probe\",\"message\":\"灵雀 GEO 集成连通性测试\"}", headers);
    try {
      ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);
      return response.getStatusCode().is2xxSuccessful();
    } catch (Exception e) {
      // 部分 Webhook 服务（如钉钉/企业微信）即使返回错误码也视为已连通
      if (e instanceof org.springframework.web.client.HttpClientErrorException httpErr) {
        return httpErr.getStatusCode().is4xxClientError() || httpErr.getStatusCode().is5xxServerError();
      }
      return false;
    }
  }

  private void validate(IntegrationConfigRequest request) {
    if (!StringUtils.hasText(request.type())) {
      throw new BizException("集成类型不能为空");
    }
    if (!StringUtils.hasText(request.name())) {
      throw new BizException("集成名称不能为空");
    }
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
}
