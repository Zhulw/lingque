package com.lingque.geo.supplier;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class SupplierService {
  private final MeijieheziClient meijieheziClient;
  private final MeijieheziProperties properties;

  public SupplierService(MeijieheziClient meijieheziClient, MeijieheziProperties properties) {
    this.meijieheziClient = meijieheziClient;
    this.properties = properties;
  }

  public List<SupplierInfo> list() {
    return List.of(meijieheziSupplier());
  }

  public SupplierInfo configureMeijiehezi() {
    return meijieheziSupplier();
  }

  public Map<String, Object> meijieheziConfig() {
    return meijieheziClient.runtimeConfig();
  }

  public Map<String, Object> testMeijiehezi() {
    return meijieheziClient.testConnection();
  }

  private SupplierInfo meijieheziSupplier() {
    return new SupplierInfo(
        "meijiehezi",
        "媒介盒子",
        "API",
        properties.getBaseUrl(),
        properties.getApiDocUrl(),
        10,
        true,
        properties.getApiKey() != null && !properties.getApiKey().isBlank(),
        properties.getApiSecret() != null && !properties.getApiSecret().isBlank(),
        "管理端专用供应商；用于同步真实媒体资源、报价、投稿订单、订单状态和发布链接。"
    );
  }
}
