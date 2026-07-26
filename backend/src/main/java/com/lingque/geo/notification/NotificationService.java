package com.lingque.geo.notification;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.notification.dto.NotificationCreateRequest;
import com.lingque.geo.notification.dto.NotificationResponse;
import com.lingque.geo.notification.entity.NotificationEntity;
import com.lingque.geo.notification.mapper.NotificationMapper;
import com.lingque.geo.user.entity.SysUserEntity;
import com.lingque.geo.user.mapper.SysUserMapper;
import java.time.Instant;
import java.util.List;
import java.sql.Timestamp;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService extends ServiceImpl<NotificationMapper, NotificationEntity> {

    private final TenantGuard tenantGuard;
    private final SysUserMapper userMapper;

    public NotificationService(TenantGuard tenantGuard, SysUserMapper userMapper) {
        this.tenantGuard = tenantGuard;
        this.userMapper = userMapper;
    }

    public NotificationResponse create(NotificationCreateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        assertUserBelongsToTenant(request.userId(), tenantId);

        NotificationEntity entity = new NotificationEntity();
        entity.setTenantId(tenantId);
        entity.setUserId(request.userId());
        entity.setType(request.type());
        entity.setTitle(request.title());
        entity.setContent(request.content());
        entity.setLevel(request.level());
        entity.setIsRead(false);
        entity.setReadAt(null);
        entity.setRelatedType(request.relatedType());
        entity.setRelatedId(request.relatedId());
        entity.setActionUrl(request.actionUrl());
        entity.setDeleted(0);

        save(entity);
        return buildResponse(entity);
    }

    @Transactional
    public List<NotificationResponse> createBatch(List<NotificationCreateRequest> requests) {
        Long tenantId = tenantGuard.requireTenantId();
        requests.forEach(request -> assertUserBelongsToTenant(request.userId(), tenantId));

        List<NotificationEntity> entities = requests.stream()
                .map(request -> {
                    NotificationEntity entity = new NotificationEntity();
                    entity.setTenantId(tenantId);
                    entity.setUserId(request.userId());
                    entity.setType(request.type());
                    entity.setTitle(request.title());
                    entity.setContent(request.content());
                    entity.setLevel(request.level());
                    entity.setIsRead(false);
                    entity.setReadAt(null);
                    entity.setRelatedType(request.relatedType());
                    entity.setRelatedId(request.relatedId());
                    entity.setActionUrl(request.actionUrl());
                    entity.setDeleted(0);
                    return entity;
                })
                .toList();

        saveBatch(entities);

        return entities.stream()
                .map(this::buildResponse)
                .toList();
    }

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

        assertCurrentUser(userId);
        Long currentTenantId = tenantGuard.requireTenantId();
        wrapper.eq(NotificationEntity::getTenantId, currentTenantId);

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
                .map(this::buildResponse)
                .toList();

        return PageResponse.of(
                resultPage.getCurrent(),
                resultPage.getSize(),
                resultPage.getTotal(),
                records
        );
    }

    @Transactional
    public NotificationResponse markAsRead(String id) {
        Long notificationId;
        try {
            notificationId = Long.valueOf(id);
        } catch (NumberFormatException e) {
            throw new BizException("通知ID格式不正确");
        }

        NotificationEntity entity = getById(notificationId);
        if (entity == null || entity.getDeleted() == 1) {
            throw new BizException("通知不存在");
        }

        Long currentUserId = tenantGuard.requireUserId();
        Long currentTenantId = tenantGuard.requireTenantId();
        if (!currentUserId.equals(entity.getUserId())
            || !currentTenantId.equals(entity.getTenantId())) {
            throw new BizException("无权操作该通知");
        }

        entity.setIsRead(true);
        entity.setReadAt(Timestamp.from(Instant.now()));
        updateById(entity);

        return buildResponse(entity);
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        assertCurrentUser(userId);
        LambdaQueryWrapper<NotificationEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(NotificationEntity::getDeleted, 0)
                .eq(NotificationEntity::getUserId, userId)
                .eq(NotificationEntity::getIsRead, false);

        Long currentTenantId = tenantGuard.requireTenantId();
        wrapper.eq(NotificationEntity::getTenantId, currentTenantId);

        List<NotificationEntity> entities = list(wrapper);
        Timestamp now = Timestamp.from(Instant.now());

        entities.forEach(entity -> {
            entity.setIsRead(true);
            entity.setReadAt(now);
        });

        updateBatchById(entities);
    }

    public long getUnreadCount(Long userId) {
        assertCurrentUser(userId);
        LambdaQueryWrapper<NotificationEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(NotificationEntity::getDeleted, 0)
                .eq(NotificationEntity::getUserId, userId)
                .eq(NotificationEntity::getIsRead, false);

        Long currentTenantId = tenantGuard.requireTenantId();
        wrapper.eq(NotificationEntity::getTenantId, currentTenantId);

        return count(wrapper);
    }

    public void delete(String id) {
        Long notificationId;
        try {
            notificationId = Long.valueOf(id);
        } catch (NumberFormatException e) {
            throw new BizException("通知ID格式不正确");
        }

        NotificationEntity entity = getById(notificationId);
        if (entity == null || entity.getDeleted() == 1) {
            throw new BizException("通知不存在");
        }

        Long currentUserId = tenantGuard.requireUserId();
        Long currentTenantId = tenantGuard.requireTenantId();
        if (!currentUserId.equals(entity.getUserId())
            || !currentTenantId.equals(entity.getTenantId())) {
            throw new BizException("无权删除该通知");
        }

        entity.setDeleted(1);
        updateById(entity);
    }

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
        entity.setTenantId(tenantId);
        entity.setUserId(userId);
        entity.setType(type);
        entity.setTitle(title);
        entity.setContent(content);
        entity.setLevel(level);
        entity.setIsRead(false);
        entity.setReadAt(null);
        entity.setRelatedType(relatedType);
        entity.setRelatedId(relatedId);
        entity.setActionUrl(actionUrl);
        entity.setDeleted(0);

        save(entity);
    }

    /**
     * 模拟可见度变化通知（用于测试验证），直接写入数据库不依赖 UserContext
     */
    public NotificationResponse simulateVisibilityChange(Long tenantId, Long userId,
                                                         String brandName, String changeType,
                                                         double oldValue, double newValue,
                                                         String keyword, String competitorName) {
        tenantGuard.assertSameTenant(tenantId);
        assertCurrentUser(userId);
        assertUserBelongsToTenant(userId, tenantId);
        String title = switch (changeType.toLowerCase()) {
            case "increase" -> "品牌可见度上升";
            case "decrease" -> "品牌可见度下降";
            case "replaced" -> "品牌被竞品替代";
            default -> "品牌可见度变化";
        };

        StringBuilder sb = new StringBuilder();
        sb.append(String.format("品牌「%s」在关键词「%s」的可见度发生变化：从 %.1f%% %s %.1f%%。",
            brandName, keyword, oldValue,
            (changeType.equalsIgnoreCase("decrease") || changeType.equalsIgnoreCase("replaced")) ? "下降至" : "上升至", newValue));

        if (competitorName != null && !competitorName.isEmpty()) {
            sb.append(String.format(" 竞品「%s」的可见度为 %.1f%%。", competitorName,
                changeType.equalsIgnoreCase("decrease") ? newValue + 10.0 : newValue - 5.0));
        }

        sb.append(" 建议立即查看详情并采取优化措施。");

        NotificationEntity entity = new NotificationEntity();
        entity.setTenantId(tenantId);
        entity.setUserId(userId);
        entity.setType("visibility_change");
        entity.setTitle(title);
        entity.setContent(sb.toString());
        entity.setLevel("WARNING");
        entity.setIsRead(false);
        entity.setRelatedType("brand");
        entity.setActionUrl("/dashboard/visibility");
        entity.setDeleted(0);

        save(entity);
        return buildResponse(entity);
    }

    public void sendVisibilityChangeAlert(Long tenantId, String brandName, String changeType,
                                          double oldValue, double newValue, String keyword) {
        String title = switch (changeType.toLowerCase()) {
            case "increase" -> "品牌可见度上升";
            case "decrease" -> "品牌可见度下降";
            case "replaced" -> "品牌被竞品替代";
            default -> "品牌可见度变化";
        };

        String content = String.format(
            "品牌「%s」在关键词「%s」的可见度发生变化：从 %.1f%% %s %.1f%%",
            brandName, keyword, oldValue,
            changeType.equalsIgnoreCase("decrease") ? "下降至" : "上升至", newValue
        );

        List<SysUserEntity> recipients = userMapper.selectList(
            new LambdaQueryWrapper<SysUserEntity>()
                .eq(SysUserEntity::getTenantId, tenantId)
                .eq(SysUserEntity::getDeleted, 0)
                .eq(SysUserEntity::getStatus, "ACTIVE")
        );
        recipients.forEach(user -> pushNotification(
            tenantId,
            user.getId(),
            "visibility_change",
            title,
            content,
            "WARNING",
            "brand",
            null,
            "/dashboard"
        ));
    }

    private NotificationResponse buildResponse(NotificationEntity entity) {
        return new NotificationResponse(
            String.valueOf(entity.getId()),
            entity.getType(),
            entity.getTitle(),
            entity.getContent(),
            entity.getActionUrl(),
            null,
            Boolean.TRUE.equals(entity.getIsRead()),
            entity.getCreatedAt() != null ? entity.getCreatedAt().toString() : null
        );
    }

    private void assertCurrentUser(Long userId) {
        Long currentUserId = tenantGuard.requireUserId();
        if (userId == null || !currentUserId.equals(userId)) {
            throw new BizException("无权访问其他用户的通知");
        }
    }

    private void assertUserBelongsToTenant(Long userId, Long tenantId) {
        if (userId == null) {
            throw new BizException("通知接收用户不能为空");
        }
        Long count = userMapper.selectCount(
            new LambdaQueryWrapper<SysUserEntity>()
                .eq(SysUserEntity::getId, userId)
                .eq(SysUserEntity::getTenantId, tenantId)
                .eq(SysUserEntity::getDeleted, 0)
                .eq(SysUserEntity::getStatus, "ACTIVE")
        );
        if (count == null || count == 0) {
            throw new BizException("通知接收用户不存在或不属于当前租户");
        }
    }
}
