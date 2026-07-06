package com.lingque.geo.supplier;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class MeijieheziClient {
  private static final Logger logger = LoggerFactory.getLogger(MeijieheziClient.class);

  private final MeijieheziProperties properties;
  private final RestClient restClient;
  private final ObjectMapper objectMapper;

  public MeijieheziClient(MeijieheziProperties properties, RestClient.Builder builder, ObjectMapper objectMapper) {
    this.properties = properties;
    this.restClient = builder.build();
    this.objectMapper = objectMapper;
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

  public List<Map<String, Object>> syncMediaList(Map<String, Object> params) {
    if (properties.getApiKey() == null || properties.getApiKey().isBlank()) {
      throw new RuntimeException("媒介盒子API密钥未配置");
    }

    Instant start = Instant.now();
    URI uri = URI.create(properties.getBaseUrl() + properties.getMediaListPath());

    Map<String, Object> requestParams = new HashMap<>();
    requestParams.put("api_key", properties.getApiKey());
    requestParams.putAll(params);

    if (properties.getApiSecret() != null && !properties.getApiSecret().isBlank()) {
      String sign = generateSign(requestParams, properties.getApiSecret());
      requestParams.put("sign", sign);
    }

    String responseBody = restClient.post()
        .uri(uri)
        .contentType(MediaType.APPLICATION_JSON)
        .body(requestParams)
        .retrieve()
        .body(String.class);

    List<Map<String, Object>> mediaList = parseMediaListResponse(responseBody);

    logger.info("媒介盒子媒体列表同步完成，获取 {} 条数据，耗时 {}ms",
        mediaList.size(), Duration.between(start, Instant.now()).toMillis());

    return mediaList;
  }

  private List<Map<String, Object>> parseMediaListResponse(String responseBody) {
    List<Map<String, Object>> result = new ArrayList<>();
    try {
      JsonNode root = objectMapper.readTree(responseBody);

      JsonNode dataNode = findDataNode(root);
      JsonNode listNode = null;

      if (dataNode != null && dataNode.isArray()) {
        listNode = dataNode;
      } else if (dataNode != null && dataNode.has("list")) {
        listNode = dataNode.get("list");
      } else if (dataNode != null && dataNode.has("data")) {
        listNode = dataNode.get("data");
      } else if (root.has("list") && root.get("list").isArray()) {
        listNode = root.get("list");
      } else if (root.has("data") && root.get("data").isArray()) {
        listNode = root.get("data");
      }

      if (listNode != null && listNode.isArray()) {
        for (JsonNode itemNode : listNode) {
          Map<String, Object> item = objectMapper.convertValue(itemNode, new TypeReference<Map<String, Object>>() {});
          Map<String, Object> normalized = normalizeMediaItem(item);
          result.add(normalized);
        }
      }
    } catch (Exception e) {
      logger.error("解析媒介盒子媒体列表响应失败: {}", e.getMessage(), e);
      logger.debug("原始响应: {}", responseBody);
    }
    return result;
  }

  private Map<String, Object> normalizeMediaItem(Map<String, Object> item) {
    Map<String, Object> normalized = new HashMap<>();

    normalized.put("code", getFirstValue(item, "code", "media_code", "id", "media_id"));
    normalized.put("name", getFirstValue(item, "name", "media_name", "title"));
    normalized.put("category", getFirstValue(item, "category", "type", "media_type", "category_name"));
    normalized.put("region", getFirstValue(item, "region", "area", "province", "city"));
    normalized.put("price", getFirstValue(item, "price", "cost", "unit_price"));
    normalized.put("deliveryTime", getFirstValue(item, "deliveryTime", "delivery_time", "publish_time", "send_time"));
    normalized.put("notes", getFirstValue(item, "notes", "remark", "description", "desc"));
    normalized.put("isAvailable", getBooleanValue(item, "isAvailable", "available", "status", "is_available"));
    normalized.put("supportsUrl", getBooleanValue(item, "supportsUrl", "support_url", "can_url", "url_support"));
    normalized.put("supportsContact", getBooleanValue(item, "supportsContact", "support_contact", "can_contact", "contact_support"));
    normalized.put("supportsImage", getBooleanValue(item, "supportsImage", "support_image", "can_image", "image_support"));
    normalized.put("isSelfMedia", getBooleanValue(item, "isSelfMedia", "is_self_media", "self_media", "is_zimeiti"));

    Object tags = getFirstValue(item, "tags", "tag", "labels");
    if (tags != null) {
      normalized.put("tags", tags);
    }

    Object platforms = getFirstValue(item, "platforms", "platform", "platform_list");
    if (platforms != null) {
      normalized.put("platforms", platforms);
    }

    return normalized;
  }

  public Map<String, Object> createOrder(Map<String, Object> orderData) {
    if (properties.getApiKey() == null || properties.getApiKey().isBlank()) {
      throw new RuntimeException("媒介盒子API密钥未配置");
    }

    Instant start = Instant.now();
    URI uri = URI.create(properties.getBaseUrl() + properties.getOrderCreatePath());

    Map<String, Object> requestParams = new HashMap<>();
    requestParams.put("api_key", properties.getApiKey());
    requestParams.putAll(orderData);

    if (properties.getApiSecret() != null && !properties.getApiSecret().isBlank()) {
      String sign = generateSign(requestParams, properties.getApiSecret());
      requestParams.put("sign", sign);
    }

    String responseBody = restClient.post()
        .uri(uri)
        .contentType(MediaType.APPLICATION_JSON)
        .body(requestParams)
        .retrieve()
        .body(String.class);

    return parseCreateOrderResponse(responseBody, uri.toString(), Duration.between(start, Instant.now()).toMillis());
  }

  private Map<String, Object> parseCreateOrderResponse(String responseBody, String endpoint, long elapsedMs) {
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("supplier", "媒介盒子");
    result.put("endpoint", endpoint);
    result.put("elapsedMs", elapsedMs);
    result.put("rawResponse", responseBody);

    try {
      JsonNode root = objectMapper.readTree(responseBody);

      boolean success = isSuccess(root);
      result.put("success", success);

      String orderId = getStringValue(root, "orderId", "order_id", "id", "order_no");
      result.put("orderId", orderId != null ? orderId : "");

      String message = getStringValue(root, "message", "msg", "info");
      if (message != null) {
        result.put("message", message);
      }

      Integer code = getIntValue(root, "code", "status");
      if (code != null) {
        result.put("code", code);
      }

      JsonNode dataNode = findDataNode(root);
      if (dataNode != null && !dataNode.isArray()) {
        Map<String, Object> data = objectMapper.convertValue(dataNode, new TypeReference<Map<String, Object>>() {});
        result.put("data", data);
      }
    } catch (Exception e) {
      logger.error("解析媒介盒子创建订单响应失败: {}", e.getMessage(), e);
      result.put("success", false);
      result.put("orderId", "");
    }
    return result;
  }

  public Map<String, Object> queryOrderStatus(String orderId) {
    if (properties.getApiKey() == null || properties.getApiKey().isBlank()) {
      throw new RuntimeException("媒介盒子API密钥未配置");
    }

    Instant start = Instant.now();
    URI uri = URI.create(properties.getBaseUrl() + properties.getOrderStatusPath());

    Map<String, Object> requestParams = new HashMap<>();
    requestParams.put("api_key", properties.getApiKey());
    requestParams.put("order_id", orderId);

    if (properties.getApiSecret() != null && !properties.getApiSecret().isBlank()) {
      String sign = generateSign(requestParams, properties.getApiSecret());
      requestParams.put("sign", sign);
    }

    String responseBody = restClient.get()
        .uri(uriBuilder -> uriBuilder
            .path(properties.getOrderStatusPath())
            .queryParam("api_key", properties.getApiKey())
            .queryParam("order_id", orderId)
            .build())
        .accept(MediaType.APPLICATION_JSON)
        .retrieve()
        .body(String.class);

    return parseOrderStatusResponse(responseBody, orderId, Duration.between(start, Instant.now()).toMillis());
  }

  private Map<String, Object> parseOrderStatusResponse(String responseBody, String orderId, long elapsedMs) {
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("supplier", "媒介盒子");
    result.put("orderId", orderId);
    result.put("elapsedMs", elapsedMs);
    result.put("rawResponse", responseBody);

    try {
      JsonNode root = objectMapper.readTree(responseBody);

      String status = getStringValue(root, "status", "order_status", "state");
      if (status != null) {
        result.put("status", normalizeStatus(status));
      } else {
        JsonNode dataNode = findDataNode(root);
        if (dataNode != null) {
          String dataStatus = getStringValue(dataNode, "status", "order_status", "state");
          result.put("status", dataStatus != null ? normalizeStatus(dataStatus) : "UNKNOWN");
        } else {
          result.put("status", "UNKNOWN");
        }
      }

      String message = getStringValue(root, "message", "msg", "info");
      if (message != null) {
        result.put("message", message);
      }

      JsonNode dataNode = findDataNode(root);
      if (dataNode != null && !dataNode.isArray()) {
        Map<String, Object> data = objectMapper.convertValue(dataNode, new TypeReference<Map<String, Object>>() {});
        result.put("data", data);
      }
    } catch (Exception e) {
      logger.error("解析媒介盒子订单状态响应失败: {}", e.getMessage(), e);
      result.put("status", "UNKNOWN");
    }
    return result;
  }

  private boolean isSuccess(JsonNode root) {
    if (root.has("code")) {
      int code = root.get("code").asInt();
      return code == 200 || code == 0 || code == 1;
    }
    if (root.has("success")) {
      return root.get("success").asBoolean();
    }
    if (root.has("status")) {
      return "success".equalsIgnoreCase(root.get("status").asText());
    }
    return false;
  }

  private String normalizeStatus(String status) {
    if (status == null) return "UNKNOWN";
    String lower = status.toLowerCase();
    if (lower.contains("pending") || lower.contains("待") || lower.contains("排队")) return "PENDING";
    if (lower.contains("processing") || lower.contains("进行") || lower.contains("发布中")) return "PROCESSING";
    if (lower.contains("success") || lower.contains("完成") || lower.contains("成功") || lower.contains("已发布")) return "COMPLETED";
    if (lower.contains("fail") || lower.contains("失败") || lower.contains("拒绝")) return "FAILED";
    if (lower.contains("refund") || lower.contains("退款")) return "REFUNDED";
    return status.toUpperCase();
  }

  private JsonNode findDataNode(JsonNode root) {
    if (root.has("data")) {
      return root.get("data");
    }
    if (root.has("result")) {
      return root.get("result");
    }
    if (root.has("body")) {
      return root.get("body");
    }
    return null;
  }

  private Object getFirstValue(Map<String, Object> map, String... keys) {
    for (String key : keys) {
      Object value = map.get(key);
      if (value != null && !value.toString().isBlank()) {
        return value;
      }
    }
    return null;
  }

  private String getStringValue(JsonNode node, String... keys) {
    for (String key : keys) {
      if (node.has(key) && !node.get(key).isNull()) {
        return node.get(key).asText();
      }
    }
    JsonNode dataNode = findDataNode(node);
    if (dataNode != null) {
      for (String key : keys) {
        if (dataNode.has(key) && !dataNode.get(key).isNull()) {
          return dataNode.get(key).asText();
        }
      }
    }
    return null;
  }

  private Integer getIntValue(JsonNode node, String... keys) {
    for (String key : keys) {
      if (node.has(key) && !node.get(key).isNull()) {
        return node.get(key).asInt();
      }
    }
    return null;
  }

  private boolean getBooleanValue(Map<String, Object> map, String... keys) {
    for (String key : keys) {
      Object value = map.get(key);
      if (value != null) {
        if (value instanceof Boolean) {
          return (Boolean) value;
        }
        String str = value.toString().toLowerCase();
        if ("true".equals(str) || "1".equals(str) || "yes".equals(str) || "是".equals(str)) {
          return true;
        }
        if ("false".equals(str) || "0".equals(str) || "no".equals(str) || "否".equals(str)) {
          return false;
        }
      }
    }
    return false;
  }

  private String generateSign(Map<String, Object> params, String secret) {
    try {
      StringBuilder sb = new StringBuilder();
      params.entrySet().stream()
          .sorted(Map.Entry.comparingByKey())
          .forEach(entry -> {
            sb.append(entry.getKey()).append("=").append(entry.getValue()).append("&");
          });
      sb.append("key=").append(secret);

      MessageDigest md = MessageDigest.getInstance("MD5");
      byte[] digest = md.digest(sb.toString().getBytes("UTF-8"));

      StringBuilder hexString = new StringBuilder();
      for (byte b : digest) {
        String hex = Integer.toHexString(0xff & b);
        if (hex.length() == 1) hexString.append('0');
        hexString.append(hex);
      }

      return hexString.toString().toUpperCase();
    } catch (Exception e) {
      throw new RuntimeException("签名生成失败", e);
    }
  }
}
