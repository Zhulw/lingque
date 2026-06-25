package com.lingque.geo.supplier;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class MeijieheziClient {
  private final MeijieheziProperties properties;
  private final RestClient restClient;

  public MeijieheziClient(MeijieheziProperties properties, RestClient.Builder builder) {
    this.properties = properties;
    this.restClient = builder.build();
  }

  public Map<String, Object> runtimeConfig() {
    Map<String, Object> config = new LinkedHashMap<>();
    config.put("code", "meijiehezi");
    config.put("name", "媒介盒子");
    config.put("baseUrl", properties.getBaseUrl());
    config.put("apiDocUrl", properties.getApiDocUrl());
    config.put("hasApiKey", properties.getApiKey() != null && !properties.getApiKey().isBlank());
    config.put("hasApiSecret", properties.getApiSecret() != null && !properties.getApiSecret().isBlank());
    config.put("signType", properties.getSignType());
    config.put("healthPath", properties.getHealthPath());
    config.put("mediaListPath", properties.getMediaListPath());
    config.put("orderCreatePath", properties.getOrderCreatePath());
    config.put("orderStatusPath", properties.getOrderStatusPath());
    return config;
  }

  public Map<String, Object> testConnection() {
    Instant start = Instant.now();
    URI uri = URI.create(properties.getBaseUrl() + properties.getHealthPath());
    String body = restClient.get()
        .uri(uri)
        .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_PLAIN)
        .retrieve()
        .body(String.class);
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("supplier", "媒介盒子");
    result.put("ok", true);
    result.put("endpoint", uri.toString());
    result.put("elapsedMs", Duration.between(start, Instant.now()).toMillis());
    result.put("response", body);
    result.put("note", "如果返回 code=201/error，通常表示该入口需要媒介盒子登录态或正式 API 权限。拿到 API_KEY/API_SECRET 和接口路径后即可继续联调媒体同步、下单和订单状态。");
    return result;
  }
}
