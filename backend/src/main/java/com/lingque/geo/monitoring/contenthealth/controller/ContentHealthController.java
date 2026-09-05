package com.lingque.geo.monitoring.contenthealth.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.monitoring.contenthealth.dto.*;
import com.lingque.geo.monitoring.contenthealth.service.ContentHealthService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/monitoring/content-health")
public class ContentHealthController {

    private final ContentHealthService service;

    public ContentHealthController(ContentHealthService service) {
        this.service = service;
    }

    @PostMapping("/audit")
    public ApiResponse<ContentHealthReportResponse> audit(@Valid @RequestBody ContentHealthAuditRequest request) {
        return ApiResponse.ok(service.audit(request));
    }

    @PostMapping("/batch-audit")
    public ApiResponse<List<ContentHealthReportResponse>> batchAudit(@Valid @RequestBody List<ContentHealthAuditRequest> requests) {
        return ApiResponse.ok(service.batchAudit(requests));
    }

    @GetMapping("/reports")
    public ApiResponse<List<ContentHealthReportResponse>> listReports() {
        return ApiResponse.ok(service.listReports());
    }

    @GetMapping("/reports/{id}")
    public ApiResponse<ContentHealthReportResponse> getReport(@PathVariable Long id) {
        ContentHealthReportResponse report = service.getReport(id);
        return ApiResponse.ok(report);
    }

    @GetMapping("/average-score")
    public ApiResponse<Double> averageScore() {
        return ApiResponse.ok(service.getAverageScore());
    }
}
