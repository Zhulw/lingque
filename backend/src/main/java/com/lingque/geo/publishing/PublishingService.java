package com.lingque.geo.publishing;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.publishing.dto.*;
import com.lingque.geo.publishing.entity.PublishingTaskEntity;
import com.lingque.geo.publishing.mapper.PublishingTaskMapper;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class PublishingService extends ServiceImpl<PublishingTaskMapper, PublishingTaskEntity> {

  public PublishingTaskResponse create(PublishingTaskCreateRequest request) {
    Long tenantId = UserContext.getTenantId();
    Long userId = UserContext.getUserId();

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
    Long tenantId = UserContext.getTenantId();
    Long userId = UserContext.getUserId();

    PublishingTaskEntity entity = new PublishingTaskEntity();
    entity.tenantId = tenantId;
    entity.title = (String) request.get("title");
    entity.content = (String) request.get("content");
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
    Long taskId;
    try {
      taskId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("任务ID格式不正确");
    }

    PublishingTaskEntity entity = getById(taskId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("任务不存在");
    }

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null && !currentTenantId.equals(entity.tenantId)) {
      throw new BizException("无权访问该任务");
    }

    return PublishingTaskResponse.from(entity);
  }

  public PageResponse<PublishingTaskResponse> page(long pageNo, long pageSize, Long articleId, Long mediaOutletId, String status, String keyword) {
    LambdaQueryWrapper<PublishingTaskEntity> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(PublishingTaskEntity::getDeleted, 0);

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null) {
      wrapper.eq(PublishingTaskEntity::getTenantId, currentTenantId);
    }

    if (articleId != null) {
      wrapper.eq(PublishingTaskEntity::getArticleId, articleId);
    }

    if (mediaOutletId != null) {
      wrapper.eq(PublishingTaskEntity::getMediaOutletId, mediaOutletId);
    }

    if (StringUtils.hasText(status)) {
      wrapper.eq(PublishingTaskEntity::getStatus, status);
    }

    if (StringUtils.hasText(keyword)) {
      wrapper.and(w -> w
          .like(PublishingTaskEntity::getTitle, keyword.trim())
          .or()
          .like(PublishingTaskEntity::getContent, keyword.trim())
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
    Long taskId;
    try {
      taskId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("任务ID格式不正确");
    }

    PublishingTaskEntity entity = getById(taskId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("任务不存在");
    }

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null && !currentTenantId.equals(entity.tenantId)) {
      throw new BizException("无权修改该任务");
    }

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
    Long taskId;
    try {
      taskId = Long.valueOf(id);
    } catch (NumberFormatException e) {
      throw new BizException("任务ID格式不正确");
    }

    PublishingTaskEntity entity = getById(taskId);
    if (entity == null || entity.deleted == 1) {
      throw new BizException("任务不存在");
    }

    Long currentTenantId = UserContext.getTenantId();
    if (currentTenantId != null && !currentTenantId.equals(entity.tenantId)) {
      throw new BizException("无权删除该任务");
    }

    entity.deleted = 1;
    updateById(entity);
  }
}
