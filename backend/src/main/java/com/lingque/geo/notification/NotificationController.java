package com.lingque.geo.notification;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.notification.dto.*;
import com.lingque.geo.notification.entity.NotificationSettingEntity;
import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final NotificationSettingService notificationSettingService;
    private final MailService mailService;
    private final TenantGuard tenantGuard;
    @Value("${lingque.features.test-endpoints-enabled:false}")
    private boolean testEndpointsEnabled;

    public NotificationController(NotificationService notificationService,
                                  NotificationSettingService notificationSettingService,
                                  MailService mailService,
                                  TenantGuard tenantGuard) {
        this.notificationService = notificationService;
        this.notificationSettingService = notificationSettingService;
        this.mailService = mailService;
        this.tenantGuard = tenantGuard;
    }

    /**
     * 创建通知
     */
    @PostMapping
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ApiResponse<NotificationResponse> create(@Valid @RequestBody NotificationCreateRequest request) {
        return ApiResponse.ok(notificationService.create(request));
    }

    /**
     * 批量创建通知
     */
    @PostMapping("/batch")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ApiResponse<List<NotificationResponse>> createBatch(@Valid @RequestBody List<NotificationCreateRequest> requests) {
        return ApiResponse.ok(notificationService.createBatch(requests));
    }

    /**
     * 获取用户的通知列表
     */
    @GetMapping
    public ApiResponse<PageResponse<NotificationResponse>> getUserNotifications(
            @RequestParam(defaultValue = "1") long pageNo,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Boolean isRead
    ) {
        Long userId = tenantGuard.requireUserId();
        return ApiResponse.ok(notificationService.getUserNotifications(userId, pageNo, pageSize, type, isRead));
    }

    /**
     * 标记通知为已读
     */
    @PostMapping("/{id}/read")
    public ApiResponse<NotificationResponse> markAsRead(@PathVariable String id) {
        return ApiResponse.ok(notificationService.markAsRead(id));
    }

    /**
     * 批量标记所有通知为已读
     */
    @PostMapping("/read-all")
    public ApiResponse<Void> markAllAsRead() {
        Long userId = tenantGuard.requireUserId();
        notificationService.markAllAsRead(userId);
        return ApiResponse.ok();
    }

    /**
     * 获取未读通知数量
     */
    @GetMapping("/unread-count")
    public ApiResponse<Long> getUnreadCount() {
        Long userId = tenantGuard.requireUserId();
        return ApiResponse.ok(notificationService.getUnreadCount(userId));
    }

    /**
     * 删除通知
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable String id) {
        notificationService.delete(id);
        return ApiResponse.ok();
    }

    /**
     * 获取通知设置
     */
    @GetMapping("/settings")
    public ApiResponse<NotificationSettingResponse> getSettings() {
        return ApiResponse.ok(notificationSettingService.getSettings());
    }

    /**
     * 更新通知设置
     */
    @PutMapping("/settings")
    public ApiResponse<NotificationSettingResponse> updateSettings(@Valid @RequestBody NotificationSettingUpdateRequest request) {
        return ApiResponse.ok(notificationSettingService.updateSettings(request));
    }

    /**
     * [测试专用] 发送测试邮件
    */
    @PostMapping("/mail-test")
    public ResponseEntity<ApiResponse<Map<String, Object>>> sendTestEmail(
            @RequestParam(required = false) String to,
            @RequestBody(required = false) MailTestRequest request) {
        Long tenantId = tenantGuard.requireTenantId();

        String targetEmail = to;
        if ((targetEmail == null || targetEmail.isBlank()) && request != null) {
            targetEmail = request.email();
        }

        NotificationSettingEntity settingEntity = notificationSettingService.getEntity(tenantId);

        if ((targetEmail == null || targetEmail.isBlank()) && settingEntity != null && settingEntity.getRecipientEmail() != null) {
            targetEmail = settingEntity.getRecipientEmail();
        }

        if (targetEmail == null || targetEmail.isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ApiResponse<>(400, "请提供有效的收件邮箱地址", null));
        }

        String htmlBody = """
            <!DOCTYPE html>
            <html>
            <head><meta charset="UTF-8"></head>
            <body style="font-family: -apple-system, sans-serif; padding: 20px;">
              <div style="max-width: 500px; margin: 0 auto; background: #fff; border-radius: 12px; border: 1px solid #e5e7eb; padding: 24px;">
                <h2 style="color: #2563eb;">灵雀 GEO 邮件测试</h2>
                <p style="color: #4b5563; line-height: 1.6;">这是一封测试邮件，用于验证系统设置中的发件人 SMTP 服务器配置是否正常。</p>
                <p style="color: #4b5563;">收件地址：%s</p>
                <p style="margin-top: 24px; font-size: 12px; color: #9ca3af;">此邮件由灵雀 GEO 增长平台自动发送</p>
              </div>
            </body>
            </html>
            """.formatted(targetEmail);

        try {
            boolean sent = mailService.sendAlertEmail(
                targetEmail,
                "[灵雀GEO] 邮件发送测试",
                htmlBody,
                settingEntity
            );

            if (!sent) {
                return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(new ApiResponse<>(502, "邮件发送失败，请检查系统设置中的 SMTP 账号与授权码", null));
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(new ApiResponse<>(502, "邮件发送失败，请检查 SMTP 配置或稍后重试", null));
        }

        Map<String, Object> result = new HashMap<>();
        result.put("status", "sent");
        result.put("to", targetEmail);
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    /**
     * [测试专用] 模拟可见度变化通知
     * 仅租户管理员可为自己创建测试通知
     */
    @PostMapping("/test-visibility-change")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ApiResponse<Map<String, Object>> simulateVisibilityChange(
            @Valid @RequestBody VisibilityChangeSimulateRequest request) {

        if (!testEndpointsEnabled) {
            throw new com.lingque.geo.common.exception.BizException(404, "测试接口未启用");
        }

        tenantGuard.assertSameTenant(request.tenantId());
        if (!tenantGuard.requireUserId().equals(request.userId())) {
            throw new com.lingque.geo.common.exception.BizException("测试通知只能发送给当前登录用户");
        }
        NotificationResponse notification = notificationService.simulateVisibilityChange(
            request.tenantId(),
            request.userId(),
            request.brandName(),
            request.changeType(),
            request.oldValue(),
            request.newValue(),
            request.keyword(),
            request.competitorName()
        );

        // 同时返回未读数量快照
        long unreadCount = notificationService.getUnreadCount(request.userId());

        Map<String, Object> result = new HashMap<>();
        result.put("notification", notification);
        result.put("unreadCount", unreadCount);

        return ApiResponse.ok(result);
    }
}
