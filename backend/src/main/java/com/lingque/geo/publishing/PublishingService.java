package com.lingque.geo.publishing;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.publishing.dto.*;
import com.lingque.geo.publishing.entity.PublishingTaskEntity;
import com.lingque.geo.publishing.mapper.PublishingTaskMapper;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class PublishingService extends ServiceImpl<PublishingTaskMapper, PublishingTaskEntity> {

  private final TenantGuard tenantGuard;
  private final JdbcTemplate jdbcTemplate;

  public PublishingService(TenantGuard tenantGuard, JdbcTemplate jdbcTemplate) {
    this.tenantGuard = tenantGuard;
    this.jdbcTemplate = jdbcTemplate;
  }

  public PublishingTaskResponse create(PublishingTaskCreateRequest request) {
    Long tenantId = tenantGuard.requireTenantId();
    Long userId = tenantGuard.requireUserId();

    assertArticleBelongsToCurrentTenant(request.articleId(), tenantId);
    assertMediaOutletBelongsToCurrentTenant(request.mediaOutletId(), tenantId);

    PublishingTaskEntity entity = new PublishingTaskEntity();
    entity.tenantId = tenantId;
    entity.articleId = request.articleId();
    entity.mediaOutletId = request.mediaOutletId();
    entity.title = request.title();
    entity.content = request.content();
    entity.price = request.price();
    entity.publisherId = userId;
    entity.status = "READY";
    entity.deleted = 0;

    save(entity);
    return PublishingTaskResponse.from(entity);
  }

  public Map<String, Object> createTask(Map<String, Object> request) {
    Long tenantId = tenantGuard.requireTenantId();
    Long userId = tenantGuard.requireUserId();

    Long articleId = parseOptionalLong(request.get("articleId"), "文章ID格式不正确");
    Long mediaOutletId = parseOptionalLong(request.get("mediaOutletId"), "媒体ID格式不正确");

    assertArticleBelongsToCurrentTenant(articleId, tenantId);
    assertMediaOutletBelongsToCurrentTenant(mediaOutletId, tenantId);

    PublishingTaskEntity entity = new PublishingTaskEntity();
    entity.tenantId = tenantId;
    entity.articleId = articleId;
    entity.mediaOutletId = mediaOutletId;
    entity.title = stringValue(request.get("title"));
    entity.content = stringValue(request.get("content"));
    entity.price = parseOptionalBigDecimal(request.get("price"), "价格格式不正确");
    entity.publisherId = userId;
    entity.status = "READY";
    entity.deleted = 0;

    save(entity);

    return Map.of(
        "id", entity.id.toString(),
        "status", entity.status,
        "source", "JAVA_BACKEND",
        "request", request
    );
  }

  public PublishingTaskResponse getById(String id) {
    PublishingTaskEntity entity = loadForCurrentTenant(id);
    return PublishingTaskResponse.from(entity);
  }

  public PageResponse<PublishingTaskResponse> page(
      long pageNo,
      long pageSize,
      Long articleId,
      Long mediaOutletId,
      String status,
      String keyword
  ) {
    Long tenantId = tenantGuard.requireTenantId();

    LambdaQueryWrapper<PublishingTaskEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(PublishingTaskEntity::getTenantId, tenantId);
    wrapper.eq(PublishingTaskEntity::getDeleted, 0);

    if (articleId != null) {
      wrapper.eq(PublishingTaskEntity::getArticleId, articleId);
    }

    if (mediaOutletId != null) {
      wrapper.eq(PublishingTaskEntity::getMediaOutletId, mediaOutletId);
    }

    if (StringUtils.hasText(status)) {
      wrapper.eq(PublishingTaskEntity::getStatus, status.trim());
    }

    if (StringUtils.hasText(keyword)) {
      String q = keyword.trim();
      wrapper.and(w -> w
          .like(PublishingTaskEntity::getTitle, q)
          .or()
          .like(PublishingTaskEntity::getContent, q)
      );
    }

    wrapper.orderByDesc(PublishingTaskEntity::getCreatedAt);

    Page<PublishingTaskEntity> resultPage = page(new Page<>(pageNo, pageSize), wrapper);

    List<PublishingTaskResponse> records = resultPage.getRecords()
        .stream()
        .map(PublishingTaskResponse::from)
        .toList();

    return PageResponse.of(
        resultPage.getCurrent(),
        resultPage.getSize(),
        resultPage.getTotal(),
        records
    );
  }

  public PublishingTaskResponse update(String id, PublishingTaskUpdateRequest request) {
    PublishingTaskEntity entity = loadForCurrentTenant(id);

    if (StringUtils.hasText(request.status())) {
      entity.status = request.status();
    }
    if (StringUtils.hasText(request.title())) {
      entity.title = request.title();
    }
    if (StringUtils.hasText(request.content())) {
      entity.content = request.content();
    }
    if (request.price() != null) {
      entity.price = request.price();
    }
    if (StringUtils.hasText(request.publishUrl())) {
      entity.publishUrl = request.publishUrl();
    }
    if (StringUtils.hasText(request.errorMessage())) {
      entity.errorMessage = request.errorMessage();
    }
    if (StringUtils.hasText(request.supplierOrderId())) {
      entity.supplierOrderId = request.supplierOrderId();
    }

    updateById(entity);
    return PublishingTaskResponse.from(entity);
  }

  public void delete(String id) {
    PublishingTaskEntity entity = loadForCurrentTenant(id);
    entity.deleted = 1;
    updateById(entity);
  }

  private PublishingTaskEntity loadForCurrentTenant(String id) {
    Long taskId = parseRequiredLong(id, "任务ID格式不正确");
    Long tenantId = tenantGuard.requireTenantId();

    PublishingTaskEntity entity = getOne(new LambdaQueryWrapper<PublishingTaskEntity>()
        .eq(PublishingTaskEntity::getId, taskId)
        .eq(PublishingTaskEntity::getTenantId, tenantId)
        .eq(PublishingTaskEntity::getDeleted, 0));

    if (entity == null) {
      throw new BizException("任务不存在");
    }

    return entity;
  }

  private void assertArticleBelongsToCurrentTenant(Long articleId, Long tenantId) {
    if (articleId == null) {
      return;
    }

    Long count = jdbcTemplate.queryForObject(
        "SELECT COUNT(1) FROM article WHERE id = ? AND tenant_id = ? AND deleted = 0",
        Long.class,
        articleId,
        tenantId
    );

    if (count == null || count <= 0) {
      throw new BizException("文章不存在或无权发布该文章");
    }
  }

  private void assertMediaOutletBelongsToCurrentTenant(Long mediaOutletId, Long tenantId) {
    if (mediaOutletId == null) {
      return;
    }

    Long count = jdbcTemplate.queryForObject(
        "SELECT COUNT(1) FROM media_outlet WHERE id = ? AND tenant_id = ? AND deleted = 0",
        Long.class,
        mediaOutletId,
        tenantId
    );

    if (count == null || count <= 0) {
      throw new BizException("媒体资源不存在或无权使用该媒体资源");
    }
  }

  private Long parseRequiredLong(String value, String message) {
    try {
      return Long.valueOf(value);
    } catch (Exception e) {
      throw new BizException(message);
    }
  }

  private Long parseOptionalLong(Object value, String message) {
    if (value == null) {
      return null;
    }

    String text = String.valueOf(value).trim();
    if (!StringUtils.hasText(text)) {
      return null;
    }

    try {
      return Long.valueOf(text);
    } catch (Exception e) {
      throw new BizException(message);
    }
  }

  private BigDecimal parseOptionalBigDecimal(Object value, String message) {
    if (value == null) {
      return null;
    }

    String text = String.valueOf(value).trim();
    if (!StringUtils.hasText(text)) {
      return null;
    }

    try {
      return new BigDecimal(text);
    } catch (Exception e) {
      throw new BizException(message);
    }
  }

  private String stringValue(Object value) {
    return value == null ? null : String.valueOf(value);
  }
}
