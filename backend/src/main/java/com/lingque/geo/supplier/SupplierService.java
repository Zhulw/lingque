package com.lingque.geo.supplier;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.common.security.SecretEncryptionService;
import com.lingque.geo.supplier.dto.SupplierCreateRequest;
import com.lingque.geo.supplier.dto.SupplierResponse;
import com.lingque.geo.supplier.dto.SupplierUpdateRequest;
import com.lingque.geo.supplier.entity.SupplierEntity;
import com.lingque.geo.supplier.mapper.SupplierMapper;

@Service
public class SupplierService extends ServiceImpl<SupplierMapper, SupplierEntity> {
  private final MeijieheziClient meijieheziClient;
  private final MeijieheziProperties properties;
  private final SecretEncryptionService secretEncryptionService;

  public SupplierService(MeijieheziClient meijieheziClient, MeijieheziProperties properties,
                         SecretEncryptionService secretEncryptionService) {
    this.meijieheziClient = meijieheziClient;
    this.properties = properties;
    this.secretEncryptionService = secretEncryptionService;
  }

  public SupplierResponse create(SupplierCreateRequest request) {
    LambdaQueryWrapper<SupplierEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SupplierEntity::getCode, request.code())
        .eq(SupplierEntity::getDeleted, 0);
    if (count(wrapper) > 0) {
      throw new BizException("供应商编码已存在");
    }

    SupplierEntity entity = new SupplierEntity();
    entity.code = request.code();
    entity.name = request.name();
    entity.type = request.type();
    entity.baseUrl = request.baseUrl();
    entity.apiDocUrl = request.apiDocUrl();
    entity.apiKey = secretEncryptionService.encrypt(request.apiKey());
    entity.apiSecret = secretEncryptionService.encrypt(request.apiSecret());
    entity.signType = request.signType();
    entity.healthPath = request.healthPath();
    entity.mediaListPath = request.mediaListPath();
    entity.orderCreatePath = request.orderCreatePath();
    entity.orderStatusPath = request.orderStatusPath();
    entity.priority = request.priority() != null ? request.priority() : 0;
    entity.isActive = request.isActive() != null ? request.isActive() : true;
    entity.description = request.description();
    entity.deleted = 0;

    save(entity);
    return SupplierResponse.from(entity);
  }

  public SupplierResponse getById(String id) {
    Long supplierId;
    try {
      supplierId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("供应商ID格式不正确");
    }

    SupplierEntity entity = getById(supplierId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("供应商不存在");
    }

    return SupplierResponse.from(entity);
  }

  public PageResponse<SupplierResponse> page(long pageNo, long pageSize, String type, String status) {
    LambdaQueryWrapper<SupplierEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SupplierEntity::getDeleted, 0);

    if (StringUtils.hasText(type)) {
      wrapper.eq(SupplierEntity::getType, type);
    }

    if (StringUtils.hasText(status)) {
      if ("ACTIVE".equals(status)) {
        wrapper.eq(SupplierEntity::getIsActive, true);
      } else if ("INACTIVE".equals(status)) {
        wrapper.eq(SupplierEntity::getIsActive, false);
      }
    }

    wrapper.orderByDesc(SupplierEntity::getPriority)
        .orderByDesc(SupplierEntity::getCreatedAt);

    Page<SupplierEntity> resultPage = page(new Page<>(pageNo, pageSize), wrapper);

    List<SupplierResponse> records = resultPage.getRecords()
        .stream()
        .map(SupplierResponse::from)
        .toList();

    return PageResponse.of(
        resultPage.getCurrent(),
        resultPage.getSize(),
        resultPage.getTotal(),
        records
    );
  }

  public List<SupplierInfo> listActive() {
    LambdaQueryWrapper<SupplierEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SupplierEntity::getDeleted, 0)
        .eq(SupplierEntity::getIsActive, true)
        .orderByDesc(SupplierEntity::getPriority);

    List<SupplierInfo> suppliers = list(wrapper).stream()
        .map(entity -> new SupplierInfo(
            entity.code,
            entity.name,
            entity.type,
            entity.baseUrl,
            entity.apiDocUrl,
            entity.priority != null ? entity.priority : 0,
            entity.isActive != null ? entity.isActive : false,
            entity.apiKey != null && !entity.apiKey.isBlank(),
            entity.apiSecret != null && !entity.apiSecret.isBlank(),
            entity.description
        ))
        .collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new));

    suppliers.add(meijieheziSupplier());
    return suppliers;
  }

  public SupplierResponse update(String id, SupplierUpdateRequest request) {
    Long supplierId;
    try {
      supplierId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("供应商ID格式不正确");
    }

    SupplierEntity entity = getById(supplierId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("供应商不存在");
    }

    if (StringUtils.hasText(request.code())) {
      entity.code = request.code();
    }
    if (StringUtils.hasText(request.name())) {
      entity.name = request.name();
    }
    if (StringUtils.hasText(request.type())) {
      entity.type = request.type();
    }
    if (StringUtils.hasText(request.baseUrl())) {
      entity.baseUrl = request.baseUrl();
    }
    if (StringUtils.hasText(request.apiDocUrl())) {
      entity.apiDocUrl = request.apiDocUrl();
    }
    if (request.apiKey() != null) {
      entity.apiKey = secretEncryptionService.encrypt(request.apiKey());
    }
    if (request.apiSecret() != null) {
      entity.apiSecret = secretEncryptionService.encrypt(request.apiSecret());
    }
    if (StringUtils.hasText(request.signType())) {
      entity.signType = request.signType();
    }
    if (StringUtils.hasText(request.healthPath())) {
      entity.healthPath = request.healthPath();
    }
    if (StringUtils.hasText(request.mediaListPath())) {
      entity.mediaListPath = request.mediaListPath();
    }
    if (StringUtils.hasText(request.orderCreatePath())) {
      entity.orderCreatePath = request.orderCreatePath();
    }
    if (StringUtils.hasText(request.orderStatusPath())) {
      entity.orderStatusPath = request.orderStatusPath();
    }
    if (request.priority() != null) {
      entity.priority = request.priority();
    }
    if (request.isActive() != null) {
      entity.isActive = request.isActive();
    }
    if (request.description() != null) {
      entity.description = request.description();
    }

    updateById(entity);
    return SupplierResponse.from(entity);
  }

  public void delete(String id) {
    Long supplierId;
    try {
      supplierId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("供应商ID格式不正确");
    }

    SupplierEntity entity = getById(supplierId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("供应商不存在");
    }

    removeById(entity);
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

  /**
   * 同步媒介盒子媒体资源
   */
  public List<Map<String, Object>> syncMeijieheziMedia(Map<String, Object> params) {
    return meijieheziClient.syncMediaList(params);
  }

  /**
   * 通过媒介盒子创建订单
   */
  public Map<String, Object> createMeijieheziOrder(Map<String, Object> orderData) {
    return meijieheziClient.createOrder(orderData);
  }

  /**
   * 查询媒介盒子订单状态
   */
  public Map<String, Object> queryMeijieheziOrderStatus(String orderId) {
    return meijieheziClient.queryOrderStatus(orderId);
  }
}
