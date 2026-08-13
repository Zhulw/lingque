package com.lingque.geo.brand.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.brand.dto.*;
import com.lingque.geo.brand.entity.BrandProfileEntity;
import com.lingque.geo.brand.mapper.BrandProfileMapper;
import com.lingque.geo.common.config.RedisCacheConfig;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import java.util.List;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class BrandProfileService extends ServiceImpl<BrandProfileMapper, BrandProfileEntity> {

  private final TenantGuard tenantGuard;
  private final JdbcTemplate jdbcTemplate;

  public BrandProfileService(TenantGuard tenantGuard, JdbcTemplate jdbcTemplate) {
    this.tenantGuard = tenantGuard;
    this.jdbcTemplate = jdbcTemplate;
  }

  public BrandProfileResponse create(BrandProfileCreateRequest request) {
    Long tenantId = tenantGuard.requireTenantId();
    validateLogoFile(tenantId, request.logoFileId());

    BrandProfileEntity entity = new BrandProfileEntity();
    entity.tenantId = tenantId;
    entity.brandName = request.brandName();
    entity.companyName = request.companyName();
    entity.logoFileId = request.logoFileId();
    entity.logoUrl = request.logoUrl();
    entity.website = request.website();
    entity.industry = request.industry();
    entity.mainProducts = request.mainProducts();
    entity.targetCustomers = request.targetCustomers();
    entity.coreAdvantages = request.coreAdvantages();
    entity.competitors = request.competitors();
    entity.brandTone = request.brandTone();
    entity.forbiddenWords = request.forbiddenWords();
    entity.brandVoice = request.brandVoice();
    entity.status = "ACTIVE";
    entity.deleted = 0;

    save(entity);
    return BrandProfileResponse.from(entity);
  }

  public BrandProfileResponse getById(String id) {
    return BrandProfileResponse.from(loadForCurrentTenant(id));
  }

  @Cacheable(value = RedisCacheConfig.CACHE_BRAND_PROFILE, key = "'tenant:' + #tenantId")
  public BrandProfileResponse getCurrentTenantBrand(Long tenantId) {
    BrandProfileEntity entity = getOne(new LambdaQueryWrapper<BrandProfileEntity>()
        .eq(BrandProfileEntity::getTenantId, tenantId)
        .eq(BrandProfileEntity::getDeleted, 0)
        .orderByDesc(BrandProfileEntity::getCreatedAt)
        .last("LIMIT 1"));

    if (entity == null) {
      throw new BizException("当前客户未设置品牌画像");
    }

    return BrandProfileResponse.from(entity);
  }

  public PageResponse<BrandProfileResponse> page(long pageNo, long pageSize, String keyword) {
    Long tenantId = tenantGuard.requireTenantId();

    LambdaQueryWrapper<BrandProfileEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(BrandProfileEntity::getTenantId, tenantId);
    wrapper.eq(BrandProfileEntity::getDeleted, 0);

    if (StringUtils.hasText(keyword)) {
      String q = keyword.trim();
      wrapper.and(w -> w
          .like(BrandProfileEntity::getBrandName, q)
          .or()
          .like(BrandProfileEntity::getCompanyName, q)
      );
    }

    wrapper.orderByDesc(BrandProfileEntity::getCreatedAt);

    Page<BrandProfileEntity> resultPage = page(new Page<>(pageNo, pageSize), wrapper);

    List<BrandProfileResponse> records = resultPage.getRecords()
        .stream()
        .map(BrandProfileResponse::from)
        .toList();

    return PageResponse.of(resultPage.getCurrent(), resultPage.getSize(), resultPage.getTotal(), records);
  }

  public BrandProfileResponse update(String id, BrandProfileUpdateRequest request) {
    Long tenantId = tenantGuard.requireTenantId();
    BrandProfileEntity entity = loadForCurrentTenant(id);
    validateLogoFile(tenantId, request.logoFileId());

    if (StringUtils.hasText(request.brandName())) entity.brandName = request.brandName();
    if (StringUtils.hasText(request.companyName())) entity.companyName = request.companyName();
    if (request.logoFileId() != null) entity.logoFileId = request.logoFileId();
    if (StringUtils.hasText(request.logoUrl())) entity.logoUrl = request.logoUrl();
    if (StringUtils.hasText(request.website())) entity.website = request.website();
    if (StringUtils.hasText(request.industry())) entity.industry = request.industry();
    if (StringUtils.hasText(request.mainProducts())) entity.mainProducts = request.mainProducts();
    if (StringUtils.hasText(request.targetCustomers())) entity.targetCustomers = request.targetCustomers();
    if (StringUtils.hasText(request.coreAdvantages())) entity.coreAdvantages = request.coreAdvantages();
    if (StringUtils.hasText(request.competitors())) entity.competitors = request.competitors();
    if (StringUtils.hasText(request.brandTone())) entity.brandTone = request.brandTone();
    if (StringUtils.hasText(request.forbiddenWords())) entity.forbiddenWords = request.forbiddenWords();
    if (StringUtils.hasText(request.brandVoice())) entity.brandVoice = request.brandVoice();
    if (StringUtils.hasText(request.status())) entity.status = request.status();

    updateById(entity);
    return BrandProfileResponse.from(entity);
  }

  public void delete(String id) {
    BrandProfileEntity entity = loadForCurrentTenant(id);
    removeById(entity);
  }

  private BrandProfileEntity loadForCurrentTenant(String id) {
    Long brandId = parseId(id);
    Long tenantId = tenantGuard.requireTenantId();

    BrandProfileEntity entity = getOne(new LambdaQueryWrapper<BrandProfileEntity>()
        .eq(BrandProfileEntity::getId, brandId)
        .eq(BrandProfileEntity::getTenantId, tenantId)
        .eq(BrandProfileEntity::getDeleted, 0));

    if (entity == null) {
      throw new BizException("品牌不存在");
    }

    return entity;
  }

  private void validateLogoFile(Long tenantId, Long logoFileId) {
    if (logoFileId == null) return;

    Long count = jdbcTemplate.queryForObject("""
        SELECT COUNT(*)
        FROM file_record
        WHERE id = ?
          AND tenant_id = ?
          AND deleted = 0
          AND lower(file_type) IN ('jpg', 'jpeg', 'png', 'webp', 'gif')
        """, Long.class, logoFileId, tenantId);

    if (count == null || count == 0) {
      throw new BizException("品牌Logo文件不存在或类型不支持");
    }
  }

  private Long parseId(String id) {
    try {
      return Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("品牌ID格式不正确");
    }
  }
}
