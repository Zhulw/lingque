package com.lingque.geo.site.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.site.dto.SiteConfigCreateRequest;
import com.lingque.geo.site.dto.SiteConfigResponse;
import com.lingque.geo.site.dto.SiteConfigUpdateRequest;
import com.lingque.geo.site.entity.SiteConfigEntity;
import com.lingque.geo.site.mapper.SiteConfigMapper;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class SiteConfigService extends ServiceImpl<SiteConfigMapper, SiteConfigEntity> {

  private final TenantGuard tenantGuard;

  public SiteConfigService(TenantGuard tenantGuard) {
    this.tenantGuard = tenantGuard;
  }

  public SiteConfigResponse create(SiteConfigCreateRequest request) {
    Long tenantId = tenantGuard.requireTenantId();

    SiteConfigEntity entity = new SiteConfigEntity();
    entity.tenantId = tenantId;
    entity.domain = request.domain();
    entity.siteName = request.siteName();
    entity.siteDescription = request.siteDescription();
    entity.logoUrl = request.logoUrl();
    entity.faviconUrl = request.faviconUrl();
    entity.seoKeywords = request.seoKeywords();
    entity.seoDescription = request.seoDescription();
    entity.socialLinks = request.socialLinks();
    entity.contactInfo = request.contactInfo();
    entity.customCss = request.customCss();
    entity.customJs = request.customJs();
    entity.isActive = request.isActive() != null ? request.isActive() : true;
    entity.deleted = 0;

    save(entity);
    return SiteConfigResponse.from(entity);
  }

  public SiteConfigResponse getById(String id) {
    Long configId;
    try {
      configId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("站点配置ID格式不正确");
    }

    Long tenantId = tenantGuard.requireTenantId();
    SiteConfigEntity entity = getOne(new LambdaQueryWrapper<SiteConfigEntity>()
        .eq(SiteConfigEntity::getId, configId)
        .eq(SiteConfigEntity::getTenantId, tenantId)
        .eq(SiteConfigEntity::getDeleted, 0));
    if (entity == null) {
      throw new BizException("站点配置不存在");
    }

    return SiteConfigResponse.from(entity);
  }

  public SiteConfigResponse getCurrent() {
    Long tenantId = tenantGuard.requireTenantId();
    LambdaQueryWrapper<SiteConfigEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SiteConfigEntity::getTenantId, tenantId);
    wrapper.eq(SiteConfigEntity::getDeleted, 0);
    wrapper.orderByDesc(SiteConfigEntity::getCreatedAt);
    wrapper.last("LIMIT 1");

    SiteConfigEntity entity = getOne(wrapper);
    if (entity == null) {
      throw new BizException("站点配置不存在");
    }

    return SiteConfigResponse.from(entity);
  }

  public PageResponse<SiteConfigResponse> page(long pageNo, long pageSize, Boolean isActive) {
    LambdaQueryWrapper<SiteConfigEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SiteConfigEntity::getDeleted, 0);

    Long tenantId = tenantGuard.requireTenantId();
    wrapper.eq(SiteConfigEntity::getTenantId, tenantId);

    if (isActive != null) {
      wrapper.eq(SiteConfigEntity::getIsActive, isActive);
    }

    wrapper.orderByDesc(SiteConfigEntity::getCreatedAt);

    Page<SiteConfigEntity> resultPage = page(new Page<>(pageNo, pageSize), wrapper);

    List<SiteConfigResponse> records = resultPage.getRecords()
        .stream()
        .map(SiteConfigResponse::from)
        .toList();

    return PageResponse.of(
        resultPage.getCurrent(),
        resultPage.getSize(),
        resultPage.getTotal(),
        records
    );
  }

  public SiteConfigResponse update(String id, SiteConfigUpdateRequest request) {
    Long configId;
    try {
      configId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("站点配置ID格式不正确");
    }

    Long tenantId = tenantGuard.requireTenantId();
    SiteConfigEntity entity = getOne(new LambdaQueryWrapper<SiteConfigEntity>()
        .eq(SiteConfigEntity::getId, configId)
        .eq(SiteConfigEntity::getTenantId, tenantId)
        .eq(SiteConfigEntity::getDeleted, 0));
    if (entity == null) {
      throw new BizException("站点配置不存在");
    }

    if (StringUtils.hasText(request.domain())) {
      entity.domain = request.domain();
    }
    if (StringUtils.hasText(request.siteName())) {
      entity.siteName = request.siteName();
    }
    if (StringUtils.hasText(request.siteDescription())) {
      entity.siteDescription = request.siteDescription();
    }
    if (StringUtils.hasText(request.logoUrl())) {
      entity.logoUrl = request.logoUrl();
    }
    if (StringUtils.hasText(request.faviconUrl())) {
      entity.faviconUrl = request.faviconUrl();
    }
    if (StringUtils.hasText(request.seoKeywords())) {
      entity.seoKeywords = request.seoKeywords();
    }
    if (StringUtils.hasText(request.seoDescription())) {
      entity.seoDescription = request.seoDescription();
    }
    if (StringUtils.hasText(request.socialLinks())) {
      entity.socialLinks = request.socialLinks();
    }
    if (StringUtils.hasText(request.contactInfo())) {
      entity.contactInfo = request.contactInfo();
    }
    if (StringUtils.hasText(request.customCss())) {
      entity.customCss = request.customCss();
    }
    if (StringUtils.hasText(request.customJs())) {
      entity.customJs = request.customJs();
    }
    if (request.isActive() != null) {
      entity.isActive = request.isActive();
    }

    updateById(entity);
    return SiteConfigResponse.from(entity);
  }

  public void delete(String id) {
    Long configId;
    try {
      configId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("站点配置ID格式不正确");
    }

    Long tenantId = tenantGuard.requireTenantId();
    SiteConfigEntity entity = getOne(new LambdaQueryWrapper<SiteConfigEntity>()
        .eq(SiteConfigEntity::getId, configId)
        .eq(SiteConfigEntity::getTenantId, tenantId)
        .eq(SiteConfigEntity::getDeleted, 0));
    if (entity == null) {
      throw new BizException("站点配置不存在");
    }

    entity.deleted = 1;
    updateById(entity);
  }
}
