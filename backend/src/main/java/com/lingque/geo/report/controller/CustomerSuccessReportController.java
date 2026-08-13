package com.lingque.geo.report.controller;

import com.lingque.geo.common.exception.BizException;
import com.lingque.geo.report.service.CustomerSuccessReportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/report")
public class CustomerSuccessReportController {

    private final CustomerSuccessReportService reportService;

    public CustomerSuccessReportController(CustomerSuccessReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/customer-success")
    public ResponseEntity<byte[]> exportCustomerSuccess(@RequestParam(defaultValue = "weekly") String period) {
        if (!"weekly".equalsIgnoreCase(period) && !"monthly".equalsIgnoreCase(period)) {
            throw new BizException("period 仅支持 weekly 或 monthly");
        }
        byte[] content = reportService.exportCustomerSuccessPdf(period);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"customer-success-" + period.toLowerCase() + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(content);
    }
}
