package com.lingque.geo.alert.controller;

import com.lingque.geo.alert.dto.*;
import com.lingque.geo.alert.service.AlertService;
import com.lingque.geo.common.api.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/alert")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping("/rules")
    public ApiResponse<List<AlertRuleResponse>> listRules() {
        return ApiResponse.ok(alertService.listRules());
    }

    @PostMapping("/rules")
    public ApiResponse<AlertRuleResponse> createRule(@Valid @RequestBody AlertRuleCreateRequest request) {
        return ApiResponse.ok(alertService.createRule(request));
    }

    @PutMapping("/rules/{id}")
    public ApiResponse<AlertRuleResponse> updateRule(@PathVariable Long id,
                                                      @Valid @RequestBody AlertRuleCreateRequest request) {
        return ApiResponse.ok(alertService.updateRule(id, request));
    }

    @PutMapping("/rules/{id}/toggle")
    public ApiResponse<Void> toggleRule(@PathVariable Long id, @RequestParam boolean active) {
        alertService.toggleRule(id, active);
        return ApiResponse.ok();
    }

    @GetMapping("/events")
    public ApiResponse<List<AlertEventResponse>> listEvents(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "50") int limit) {
        return ApiResponse.ok(alertService.listEvents(status, limit));
    }

    @PutMapping("/events/{id}/ack")
    public ApiResponse<Void> acknowledgeEvent(@PathVariable Long id) {
        alertService.acknowledgeEvent(id);
        return ApiResponse.ok();
    }

    @GetMapping("/events/active-count")
    public ApiResponse<Long> activeEventCount() {
        return ApiResponse.ok(alertService.countActiveEvents());
    }
}
