package com.lingque.geo.growth.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.CitationIntelligence;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.CommandCenterResponse;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.GrowthExperimentItem;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.GrowthExperimentRequest;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.PromptTrendItem;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.UrlCitationItem;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.CitationPredictionRequest;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.CitationPredictionResponse;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.AgentDeliveryStatus;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.PromptOpportunity;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.TechnicalAuditRequest;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.TechnicalAuditResponse;
import com.lingque.geo.growth.dto.GrowthIntelligenceDtos.TrustSummary;
import com.lingque.geo.growth.service.GrowthIntelligenceService;
import com.lingque.geo.growth.service.GrowthExperimentService;
import com.lingque.geo.growth.service.GrowthDiscoveryService;
import com.lingque.geo.growth.service.TechnicalGeoAuditService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/growth")
public class GrowthIntelligenceController {

    private final GrowthIntelligenceService intelligenceService;
    private final TechnicalGeoAuditService technicalAuditService;
    private final GrowthExperimentService experimentService;
    private final GrowthDiscoveryService discoveryService;

    public GrowthIntelligenceController(
            GrowthIntelligenceService intelligenceService,
            TechnicalGeoAuditService technicalAuditService,
            GrowthExperimentService experimentService,
            GrowthDiscoveryService discoveryService
    ) {
        this.intelligenceService = intelligenceService;
        this.technicalAuditService = technicalAuditService;
        this.experimentService = experimentService;
        this.discoveryService = discoveryService;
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

    @GetMapping("/experiments")
    public ApiResponse<List<GrowthExperimentItem>> experiments() {
        return ApiResponse.ok(experimentService.list());
    }

    @PostMapping("/experiments")
    public ApiResponse<GrowthExperimentItem> createExperiment(@Valid @RequestBody GrowthExperimentRequest request) {
        return ApiResponse.ok(experimentService.create(request));
    }

    @PostMapping("/experiments/{id}/start")
    public ApiResponse<GrowthExperimentItem> startExperiment(@PathVariable Long id) {
        return ApiResponse.ok(experimentService.start(id));
    }

    @PostMapping("/experiments/{id}/complete")
    public ApiResponse<GrowthExperimentItem> completeExperiment(@PathVariable Long id) {
        return ApiResponse.ok(experimentService.complete(id));
    }

    @PostMapping("/experiments/{id}/cancel")
    public ApiResponse<GrowthExperimentItem> cancelExperiment(@PathVariable Long id) {
        return ApiResponse.ok(experimentService.cancel(id));
    }

    @GetMapping("/prompt-trends")
    public ApiResponse<List<PromptTrendItem>> promptTrends(
            @RequestParam(defaultValue = "30") int days,
            @RequestParam(defaultValue = "30") int limit) {
        return ApiResponse.ok(discoveryService.promptTrends(days, limit));
    }

    @GetMapping("/url-citations")
    public ApiResponse<List<UrlCitationItem>> urlCitations(
            @RequestParam(defaultValue = "30") int days,
            @RequestParam(defaultValue = "50") int limit) {
        return ApiResponse.ok(discoveryService.urlCitations(days, limit));
    }

    @PostMapping("/citation-prediction")
    public ApiResponse<CitationPredictionResponse> citationPrediction(@RequestBody CitationPredictionRequest request) {
        return ApiResponse.ok(discoveryService.predict(request));
    }

    @GetMapping("/agent-delivery")
    public ApiResponse<AgentDeliveryStatus> agentDelivery() {
        return ApiResponse.ok(discoveryService.agentDeliveryStatus());
    }
}
