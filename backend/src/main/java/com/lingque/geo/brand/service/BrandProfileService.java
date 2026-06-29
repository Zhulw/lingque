package com.lingque.geo.brand.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.brand.dto.*;
import com.lingque.geo.brand.entity.BrandProfileEntity;
import com.lingque.geo.brand.mapper.BrandProfileMapper;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class BrandProfileService extends ServiceImpl<BrandProfileMapper, BrandProfileEntity> {

  public BrandProfileResponse create(BrandProfileCreateRequest request) {
    Long tenantId = UserContext.getTenantId();

    BrandProfileEntity entity = new BrandProfileEntity();
    entity.tenantId = tenantId;
    entity.brandName = request.brandName();
    entity.companyName = request.companyName();
    entity.website = request.website();
    entity.industry = request.industry();
    entity.mainProducts = request.mainProducts();
    entity.targetCustomers = request.targetCustomers();
    entity.coreAdvantages = request.coreAdvantages();
    entity.competitors = request.competitors();
    entity.brandTone = request.brandTone();
    entity.forbiddenWords = request.forbiddenWords();
    entity.status = "ACTIVE";
    entity.deleted = 0;

    save(entity);
    return BrandProfileResponse.from(entity);
  }

  public BrandProfileResponse getById(String id) {
    Long brandId;
    try {
      brandId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("品牌ID格式不正确");
    }

    BrandProfileEntity entity = getById(brandId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("品牌不存在");
    }

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null && !currentTenantId.equals(entity.tenantId)) {
      throw new BizException("无权访问该品牌");
    }

    return BrandProfileResponse.from(entity);
  }

  public BrandProfileResponse getCurrentTenantBrand() {
    Long tenantId = UserContext.getTenantId();
    if (tenantId == null) {
      throw new BizException("未获取到租户信息");
    }

    LambdaQueryWrapper<BrandProfileEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(BrandProfileEntity::getTenantId, tenantId);
    wrapper.eq(BrandProfileEntity::getDeleted, 0);
    wrapper.orderByDesc(BrandProfileEntity::getCreatedAt);
    wrapper.last("LIMIT 1");

    BrandProfileEntity entity = getOne(wrapper);
    if (entity == null) {
      throw new BizException("当前租户未设置品牌画像");
    }

    return BrandProfileResponse.from(entity);
  }

  public PageResponse<BrandProfileResponse> page(long pageNo, long pageSize, String keyword) {
    LambdaQueryWrapper<BrandProfileEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(BrandProfileEntity::getDeleted, 0);

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null) {
      wrapper.eq(BrandProfileEntity::getTenantId, currentTenantId);
    }

    if (StringUtils.hasText(keyword)) {
      wrapper.and(w -> w
          .like(BrandProfileEntity::getBrandName, keyword)
          .or()
          .like(BrandProfileEntity::getCompanyName, keyword)
      );
    }

    wrapper.orderByDesc(BrandProfileEntity::getCreatedAt);

    Page<BrandProfileEntity> resultPage = page(new Page<>(pageNo, pageSize), wrapper);

    List<BrandProfileResponse> records = resultPage.getRecords()
        .stream()
        .map(BrandProfileResponse::from)
        .toList();

    return PageResponse.of(
        resultPage.getCurrent(),
        resultPage.getSize(),
        resultPage.getTotal(),
        records
    );
  }

  public BrandProfileResponse update(String id, BrandProfileUpdateRequest request) {
    Long brandId;
    try {
      brandId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("品牌ID格式不正确");
    }

    BrandProfileEntity entity = getById(brandId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("品牌不存在");
    }

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null && !currentTenantId.equals(entity.tenantId)) {
      throw new BizException("无权修改该品牌");
    }

    if (StringUtils.hasText(request.brandName())) {
      entity.brandName = request.brandName();
    }
    if (StringUtils.hasText(request.companyName())) {
      entity.companyName = request.companyName();
    }
    if (StringUtils.hasText(request.website())) {
      entity.website = request.website();
    }
    if (StringUtils.hasText(request.industry())) {
      entity.industry = request.industry();
    }
    if (StringUtils.hasText(request.mainProducts())) {
      entity.mainProducts = request.mainProducts();
    }
    if (StringUtils.hasText(request.targetCustomers())) {
      entity.targetCustomers = request.targetCustomers();
    }
    if (StringUtils.hasText(request.coreAdvantages())) {
      entity.coreAdvantages = request.coreAdvantages();
    }
    if (StringUtils.hasText(request.competitors())) {
      entity.competitors = request.competitors();
    }
    if (StringUtils.hasText(request.brandTone())) {
      entity.brandTone = request.brandTone();
    }
    if (StringUtils.hasText(request.forbiddenWords())) {
      entity.forbiddenWords = request.forbiddenWords();
    }
    if (StringUtils.hasText(request.status())) {
      entity.status = request.status();
    }

    updateById(entity);
    return BrandProfileResponse.from(entity);
  }

  public void delete(String id) {
    Long brandId;
    try {
      brandId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("品牌ID格式不正确");
    }

    BrandProfileEntity entity = getById(brandId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("品牌不存在");
    }

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null && !currentTenantId.equals(entity.tenantId)) {
      throw new BizException("无权删除该品牌");
    }

    entity.deleted = 1;
    updateById(entity);
  }
}
