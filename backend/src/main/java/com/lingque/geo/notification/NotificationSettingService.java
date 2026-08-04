package com.lingque.geo.notification;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.notification.dto.NotificationSettingResponse;
import com.lingque.geo.notification.dto.NotificationSettingUpdateRequest;
import com.lingque.geo.notification.entity.NotificationSettingEntity;
import com.lingque.geo.notification.mapper.NotificationSettingMapper;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationSettingService extends ServiceImpl<NotificationSettingMapper, NotificationSettingEntity> {

    private final TenantGuard tenantGuard;

    public NotificationSettingService(TenantGuard tenantGuard) {
        this.tenantGuard = tenantGuard;
    }

    public NotificationSettingResponse getSettings() {
        Long tenantId = tenantGuard.requireTenantId();
        return buildResponse(getEntity(tenantId, tenantGuard.requireUserId()));
    }

    public NotificationSettingEntity getEntity(Long tenantId) {
        return getEntity(tenantId, tenantGuard.requireUserId());
    }

    public NotificationSettingEntity getEntity(Long tenantId, Long userId) {
        if (tenantId == null) {
            tenantId = tenantGuard.getTenantIdOrNull();
            if (tenantId == null) {
                tenantId = 1L;
            }
        }
        
        LambdaQueryWrapper<NotificationSettingEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(NotificationSettingEntity::getTenantId, tenantId)
                .eq(NotificationSettingEntity::getUserId, userId)
                .eq(NotificationSettingEntity::getDeleted, 0);
        
        NotificationSettingEntity entity = getOne(wrapper);
        
        if (entity == null) {
            entity = createDefaultSettings(tenantId, userId);
        }
        
        return entity;
    }

    public NotificationSettingResponse getSettings(Long tenantId) {
        return buildResponse(getEntity(tenantId, tenantGuard.requireUserId()));
    }

    @Transactional
    public NotificationSettingResponse updateSettings(NotificationSettingUpdateRequest request) {
        Long tenantId = tenantGuard.requireTenantId();
        Long userId = tenantGuard.requireUserId();
        
        LambdaQueryWrapper<NotificationSettingEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(NotificationSettingEntity::getTenantId, tenantId)
                .eq(NotificationSettingEntity::getUserId, userId)
                .eq(NotificationSettingEntity::getDeleted, 0);
        
        NotificationSettingEntity entity = getOne(wrapper);
        
        if (entity == null) {
            entity = createDefaultSettings(tenantId, userId);
        }
        
        if (request.visibilityChange() != null) {
            entity.setVisibilityChange(request.visibilityChange());
        }
        if (request.competitorReplace() != null) {
            entity.setCompetitorReplace(request.competitorReplace());
        }
        if (request.alertThreshold() != null) {
            entity.setAlertThreshold(request.alertThreshold());
        }
        if (request.emailNotification() != null) {
            entity.setEmailNotification(request.emailNotification());
        }
        if (request.webhookUrl() != null) {
            entity.setWebhookUrl(request.webhookUrl());
        }
        if (request.recipientEmail() != null) {
            entity.setRecipientEmail(request.recipientEmail());
        }
        if (request.smtpHost() != null) {
            entity.setSmtpHost(request.smtpHost());
        }
        if (request.smtpPort() != null) {
            entity.setSmtpPort(request.smtpPort());
        }
        if (request.smtpUsername() != null) {
            entity.setSmtpUsername(request.smtpUsername());
        }
        if (request.smtpPassword() != null && !request.smtpPassword().isBlank()) {
            entity.setSmtpPassword(request.smtpPassword());
        }
        
        entity.setUpdatedAt(Timestamp.from(Instant.now()));
        updateById(entity);
        
        return buildResponse(entity);
    }

    private NotificationSettingEntity createDefaultSettings(Long tenantId, Long userId) {
        NotificationSettingEntity entity = new NotificationSettingEntity();
        entity.setTenantId(tenantId);
        entity.setUserId(userId);
        entity.setVisibilityChange(true);
        entity.setCompetitorReplace(true);
        entity.setAlertThreshold(new BigDecimal("10.00"));
        entity.setEmailNotification(false);
        entity.setWebhookUrl(null);
        entity.setDeleted(0);
        
        save(entity);
        return entity;
    }

    private NotificationSettingResponse buildResponse(NotificationSettingEntity entity) {
        return new NotificationSettingResponse(
                entity.getId(),
                entity.getVisibilityChange(),
                entity.getCompetitorReplace(),
                entity.getAlertThreshold(),
                entity.getEmailNotification(),
                entity.getWebhookUrl(),
                entity.getRecipientEmail(),
                entity.getSmtpHost(),
                entity.getSmtpPort(),
                entity.getSmtpUsername(),
                null,
                entity.getSmtpPassword() != null && !entity.getSmtpPassword().isBlank()
        );
    }

    public boolean isVisibilityChangeEnabled(Long tenantId) {
        Long userId = tenantGuard.requireUserId();
        LambdaQueryWrapper<NotificationSettingEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(NotificationSettingEntity::getTenantId, tenantId)
                .eq(NotificationSettingEntity::getUserId, userId)
                .eq(NotificationSettingEntity::getDeleted, 0);
        
        NotificationSettingEntity entity = getOne(wrapper);
        return entity == null || Boolean.TRUE.equals(entity.getVisibilityChange());
    }

    public boolean isCompetitorReplaceEnabled(Long tenantId) {
        Long userId = tenantGuard.requireUserId();
        LambdaQueryWrapper<NotificationSettingEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(NotificationSettingEntity::getTenantId, tenantId)
                .eq(NotificationSettingEntity::getUserId, userId)
                .eq(NotificationSettingEntity::getDeleted, 0);
        
        NotificationSettingEntity entity = getOne(wrapper);
        return entity == null || Boolean.TRUE.equals(entity.getCompetitorReplace());
    }
}
