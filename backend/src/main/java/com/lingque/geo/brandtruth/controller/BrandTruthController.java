package com.lingque.geo.brandtruth.controller;

import com.lingque.geo.brandtruth.dto.BrandTruthDtos.Claim;
import com.lingque.geo.brandtruth.dto.BrandTruthDtos.ReviewRecord;
import com.lingque.geo.brandtruth.dto.BrandTruthDtos.ReviewRequest;
import com.lingque.geo.brandtruth.dto.BrandTruthDtos.Summary;
import com.lingque.geo.brandtruth.service.BrandTruthService;
import com.lingque.geo.common.api.ApiResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/brand-truth")
public class BrandTruthController {

    private final BrandTruthService service;

    public BrandTruthController(BrandTruthService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    public ApiResponse<Summary> summary() {
        return ApiResponse.ok(service.summary());
    }

    @GetMapping("/claims")
    public ApiResponse<List<Claim>> claims(
            @RequestParam(required = false) String governanceStatus,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(required = false) String keyword
    ) {
        return ApiResponse.ok(service.list(governanceStatus, riskLevel, keyword));
    }

    @PostMapping("/claims/{id}/submit")
    public ApiResponse<Claim> submit(@PathVariable String id, @RequestBody(required = false) ReviewRequest request) {
        return ApiResponse.ok(service.submit(id, request));
    }

    @PostMapping("/claims/{id}/verify")
    public ApiResponse<Claim> verify(@PathVariable String id, @RequestBody(required = false) ReviewRequest request) {
        return ApiResponse.ok(service.verify(id, request));
    }

    @PostMapping("/claims/{id}/reject")
    public ApiResponse<Claim> reject(@PathVariable String id, @RequestBody ReviewRequest request) {
        return ApiResponse.ok(service.reject(id, request));
    }

    @GetMapping("/claims/{id}/history")
    public ApiResponse<List<ReviewRecord>> history(@PathVariable String id) {
        return ApiResponse.ok(service.history(id));
    }
}
