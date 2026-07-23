package com.lingque.geo.notification;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.UserContext;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.notification.dto.*;
import com.lingque.geo.notification.entity.NotificationEntity;
import com.lingque.geo.notification.mapper.NotificationMapper;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService extends ServiceImpl<NotificationMapper, NotificationEntity> {

    /**
     * 创建通知
     */
    public NotificationResponse create(NotificationCreateRequest request) {
        Long tenantId = UserContext.getTenantId();

        NotificationEntity entity = new NotificationEntity();
        entity.tenantId = tenantId;
        entity.userId = request.userId();
        entity.type = request.type();
        entity.title = request.title();
        entity.content = request.content();
        entity.level = request.level();
        entity.isRead = false;
        entity.readAt = null;
        entity.relatedType = request.relatedType();
        entity.relatedId = request.relatedId();
        entity.actionUrl = request.actionUrl();
        entity.deleted = 0;

        save(entity);
        return NotificationResponse.from(entity);
    }

    /**
     * 批量创建通知（用于系统批量推送）
     */
    @Transactional
    public List<NotificationResponse> createBatch(List<NotificationCreateRequest> requests) {
        Long tenantId = UserContext.getTenantId();

        List<NotificationEntity> entities = requests.stream()
                .map(request -> {
                    NotificationEntity entity = new NotificationEntity();
                    entity.tenantId = tenantId;
                    entity.userId = request.userId();
                    entity.type = request.type();
                    entity.title = request.title();
                    entity.content = request.content();
                    entity.level = request.level();
                    entity.isRead = false;
                    entity.readAt = null;
                    entity.relatedType = request.relatedType();
                    entity.relatedId = request.relatedId();
                    entity.actionUrl = request.actionUrl();
                    entity.deleted = 0;
                    return entity;
                })
                .toList();

        saveBatch(entities);

        return entities.stream()
                .map(NotificationResponse::from)
                .toList();
    }

    /**
     * 获取用户的通知列表
     */
    public PageResponse<NotificationResponse> getUserNotifications(
            Long userId,
            long pageNo,
            long pageSize,
            String type,
            Boolean isRead
    ) {
        LambdaQueryWrapper<NotificationEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(NotificationEntity::getDeleted, 0)
                .eq(NotificationEntity::getUserId, userId);

        Long currentTenantId = UserContext.getTenantId();
        if (currentTenantId != null) {
            wrapper.eq(NotificationEntity::getTenantId, currentTenantId);
        }

        if (type != null && !type.isEmpty()) {
            wrapper.eq(NotificationEntity::getType, type);
        }

        if (isRead != null) {
            wrapper.eq(NotificationEntity::getIsRead, isRead);
        }

        wrapper.orderByDesc(NotificationEntity::getCreatedAt);

        Page<NotificationEntity> resultPage = page(new Page<>(pageNo, pageSize), wrapper);

        List<NotificationResponse> records = resultPage.getRecords()
                .stream()
                .map(NotificationResponse::from)
                .toList();

        return PageResponse.of(
                resultPage.getCurrent(),
                resultPage.getSize(),
                resultPage.getTotal(),
                records
        );
    }

    /**
     * 标记通知为已读
     */
    @Transactional
    public NotificationResponse markAsRead(String id) {
        Long notificationId;
        try {
            notificationId = Long.valueOf(id);
        } catch (NumberFormatException e) {
            throw new BizException("通知ID格式不正确");
        }

        NotificationEntity entity = getById(notificationId);
        if (entity == null || entity.deleted == 1) {
            throw new BizException("通知不存在");
        }

        Long currentUserId = UserContext.getUserId();
        if (currentUserId != null && !currentUserId.equals(entity.userId)) {
            throw new BizException("无权操作该通知");
        }

        entity.isRead = true;
        entity.readAt = OffsetDateTime.now();
        updateById(entity);

        return NotificationResponse.from(entity);
    }

    /**
     * 批量标记通知为已读
     */
    @Transactional
    public void markAllAsRead(Long userId) {
        LambdaQueryWrapper<NotificationEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(NotificationEntity::getDeleted, 0)
                .eq(NotificationEntity::getUserId, userId)
                .eq(NotificationEntity::getIsRead, false);

        Long currentTenantId = UserContext.getTenantId();
        if (currentTenantId != null) {
            wrapper.eq(NotificationEntity::getTenantId, currentTenantId);
        }

        List<NotificationEntity> entities = list(wrapper);
        OffsetDateTime now = OffsetDateTime.now();

        entities.forEach(entity -> {
            entity.isRead = true;
            entity.readAt = now;
        });

        updateBatchById(entities);
    }

    /**
     * 获取未读通知数量
     */
    public long getUnreadCount(Long userId) {
        LambdaQueryWrapper<NotificationEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(NotificationEntity::getDeleted, 0)
                .eq(NotificationEntity::getUserId, userId)
                .eq(NotificationEntity::getIsRead, false);

        Long currentTenantId = UserContext.getTenantId();
        if (currentTenantId != null) {
            wrapper.eq(NotificationEntity::getTenantId, currentTenantId);
        }

        return count(wrapper);
    }

    /**
     * 删除通知
     */
    public void delete(String id) {
        Long notificationId;
        try {
            notificationId = Long.valueOf(id);
        } catch (NumberFormatException e) {
            throw new BizException("通知ID格式不正确");
        }

        NotificationEntity entity = getById(notificationId);
        if (entity == null || entity.deleted == 1) {
            throw new BizException("通知不存在");
        }

        Long currentUserId = UserContext.getUserId();
        if (currentUserId != null && !currentUserId.equals(entity.userId)) {
            throw new BizException("无权删除该通知");
        }

        entity.deleted = 1;
        updateById(entity);
    }

    /**
     * 向特定用户推送通知（内部方法，供其他服务调用）
     */
    public void pushNotification(
            Long tenantId,
            Long userId,
            String type,
            String title,
            String content,
            String level,
            String relatedType,
            Long relatedId,
            String actionUrl
    ) {
        NotificationEntity entity = new NotificationEntity();
        entity.tenantId = tenantId;
        entity.userId = userId;
        entity.type = type;
        entity.title = title;
        entity.content = content;
        entity.level = level;
        entity.isRead = false;
        entity.readAt = null;
        entity.relatedType = relatedType;
        entity.relatedId = relatedId;
        entity.actionUrl = actionUrl;
        entity.deleted = 0;

        save(entity);
    }
}