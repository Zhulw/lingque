package com.lingque.geo.notification;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.notification.dto.*;
import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final NotificationSettingService notificationSettingService;

    public NotificationController(NotificationService notificationService, NotificationSettingService notificationSettingService) {
        this.notificationService = notificationService;
        this.notificationSettingService = notificationSettingService;
    }

    /**
     * 创建通知
     */
    @PostMapping
    public ApiResponse<NotificationResponse> create(@Valid @RequestBody NotificationCreateRequest request) {
        return ApiResponse.ok(notificationService.create(request));
    }

    /**
     * 批量创建通知
     */
    @PostMapping("/batch")
    public ApiResponse<List<NotificationResponse>> createBatch(@Valid @RequestBody List<NotificationCreateRequest> requests) {
        return ApiResponse.ok(notificationService.createBatch(requests));
    }

    /**
     * 获取用户的通知列表
     */
    @GetMapping
    public ApiResponse<PageResponse<NotificationResponse>> getUserNotifications(
            @RequestParam(required = false) Long userId,
            @RequestParam(defaultValue = "1") long pageNo,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Boolean isRead
    ) {
        // 如果未指定userId，使用当前登录用户的ID
        if (userId == null) {
            userId = com.lingque.geo.auth.UserContext.getUserId();
        }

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
    public ApiResponse<Void> markAllAsRead(@RequestParam(required = false) Long userId) {
        // 如果未指定userId，使用当前登录用户的ID
        if (userId == null) {
            userId = com.lingque.geo.auth.UserContext.getUserId();
        }

        notificationService.markAllAsRead(userId);
        return ApiResponse.ok();
    }

    /**
     * 获取未读通知数量
     */
    @GetMapping("/unread-count")
    public ApiResponse<Long> getUnreadCount(@RequestParam(required = false) Long userId) {
        // 如果未指定userId，使用当前登录用户的ID
        if (userId == null) {
            userId = com.lingque.geo.auth.UserContext.getUserId();
        }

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
     * [测试专用] 模拟可见度变化通知
     * 无需登录态，直接传入 tenantId + userId 即可创建一条通知记录
     */
    @PostMapping("/test-visibility-change")
    public ApiResponse<Map<String, Object>> simulateVisibilityChange(
            @Valid @RequestBody VisibilityChangeSimulateRequest request) {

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