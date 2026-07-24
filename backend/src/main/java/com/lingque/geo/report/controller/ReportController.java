package com.lingque.geo.report.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.report.service.ReportExportService;
import com.lingque.geo.visibility.dto.VisibilityRunReportResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/report")
public class ReportController {

    private final ReportExportService exportService;

    public ReportController(ReportExportService exportService) {
        this.exportService = exportService;
    }

    @GetMapping("/{runId}/export/pdf")
    public ResponseEntity<byte[]> exportPdf(@PathVariable Long runId) {
        byte[] content = exportService.exportPdf(runId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"report_" + runId + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(content);
    }

    @GetMapping("/{runId}/export/excel")
    public ResponseEntity<byte[]> exportExcel(@PathVariable Long runId) throws IOException {
        byte[] content = exportService.exportExcel(runId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"report_" + runId + ".xlsx\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(content);
    }

    @PostMapping("/{runId}/share")
    public ApiResponse<ShareLinkResponse> generateShareLink(@PathVariable Long runId) {
        String token = exportService.generateShareLink(runId);
        String link = "/api/v1/report/share/" + token;
        return ApiResponse.ok(new ShareLinkResponse(link, token));
    }

    @GetMapping("/share/{token}")
    public ApiResponse<VisibilityRunReportResponse> getSharedReport(@PathVariable String token) {
        return ApiResponse.ok(exportService.getSharedReport(token));
    }

    @GetMapping("/dashboard")
    public ApiResponse<Map<String, Object>> getDashboardReport() {
        return ApiResponse.ok(exportService.getDashboardReport());
    }

    public record ShareLinkResponse(String link, String token) {}
}