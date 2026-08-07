package com.lingque.geo.growth.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.CitationIntelligence;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.CommandCenterResponse;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.PromptOpportunity;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.TechnicalAuditRequest;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.TechnicalAuditResponse;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.TrustSummary;
import com.lingque.geo.growth.service.GrowthIntelligenceService;
import com.lingque.geo.growth.service.TechnicalGeoAuditService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/growth")
public class GrowthIntelligenceController {

    private final GrowthIntelligenceService intelligenceService;
    private final TechnicalGeoAuditService technicalAuditService;

    public GrowthIntelligenceController(
            GrowthIntelligenceService intelligenceService,
            TechnicalGeoAuditService technicalAuditService
    ) {
        this.intelligenceService = intelligenceService;
        this.technicalAuditService = technicalAuditService;
    }

    @GetMapping("/command-center")
    public ApiResponse<CommandCenterResponse> commandCenter(@RequestParam(defaultValue = "30") int days) {
        return ApiResponse.ok(intelligenceService.commandCenter(days));
    }

    @GetMapping("/trust")
    public ApiResponse<TrustSummary> trust() {
        return ApiResponse.ok(intelligenceService.trust());
    }

    @GetMapping("/prompt-opportunities")
    public ApiResponse<List<PromptOpportunity>> promptOpportunities(
            @RequestParam(defaultValue = "30") int days,
            @RequestParam(defaultValue = "30") int limit
    ) {
        return ApiResponse.ok(intelligenceService.promptOpportunities(days, limit));
    }

    @GetMapping("/citation-intelligence")
    public ApiResponse<CitationIntelligence> citationIntelligence(
            @RequestParam(defaultValue = "30") int days,
            @RequestParam(defaultValue = "30") int limit
    ) {
        return ApiResponse.ok(intelligenceService.citationIntelligence(days, limit));
    }

    @PostMapping("/technical-audit")
    public ApiResponse<TechnicalAuditResponse> technicalAudit(
            @Valid @RequestBody TechnicalAuditRequest request
    ) {
        return ApiResponse.ok(technicalAuditService.audit(request.url()));
    }
}
