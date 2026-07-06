package com.lingque.geo.supplier;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "lingque.meijiehezi")
public class MeijieheziProperties {
  private String baseUrl;
  private String apiDocUrl;
  private String apiKey;
  private String apiSecret;
  private String signType;
  private String healthPath;
  private String mediaListPath;
  private String orderCreatePath;
  private String orderStatusPath;

  public String getBaseUrl() { return baseUrl; }
  public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
  public String getApiDocUrl() { return apiDocUrl; }
  public void setApiDocUrl(String apiDocUrl) { this.apiDocUrl = apiDocUrl; }
  public String getApiKey() { return apiKey; }
  public void setApiKey(String apiKey) { this.apiKey = apiKey; }
  public String getApiSecret() { return apiSecret; }
  public void setApiSecret(String apiSecret) { this.apiSecret = apiSecret; }
  public String getSignType() { return signType; }
  public void setSignType(String signType) { this.signType = signType; }
  public String getHealthPath() { return healthPath; }
  public void setHealthPath(String healthPath) { this.healthPath = healthPath; }
  public String getMediaListPath() { return mediaListPath; }
  public void setMediaListPath(String mediaListPath) { this.mediaListPath = mediaListPath; }
  public String getOrderCreatePath() { return orderCreatePath; }
  public void setOrderCreatePath(String orderCreatePath) { this.orderCreatePath = orderCreatePath; }
  public String getOrderStatusPath() { return orderStatusPath; }
  public void setOrderStatusPath(String orderStatusPath) { this.orderStatusPath = orderStatusPath; }
}
