package com.lingque.geo.acquisition.controller;

import com.lingque.geo.acquisition.service.AcquisitionService;
import com.lingque.geo.acquisition.service.AcquisitionService.CampaignItem;
import com.lingque.geo.acquisition.service.AcquisitionService.CampaignRequest;
import com.lingque.geo.acquisition.service.AcquisitionService.LeadImportRequest;
import com.lingque.geo.acquisition.service.AcquisitionService.LeadItem;
import com.lingque.geo.acquisition.service.AcquisitionService.LeadReanalyzeResult;
import com.lingque.geo.acquisition.service.AcquisitionService.OutreachRequest;
import com.lingque.geo.acquisition.service.AcquisitionService.OutreachScriptRequest;
import com.lingque.geo.acquisition.service.AcquisitionService.OutreachScripts;
import com.lingque.geo.acquisition.service.AcquisitionService.Overview;
import com.lingque.geo.common.api.ApiResponse;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/acquisition")
public class AcquisitionController {
    private final AcquisitionService service;
    public AcquisitionController(AcquisitionService service) { this.service = service; }

    @GetMapping("/overview")
    public ApiResponse<Overview> overview() { return ApiResponse.ok(service.overview()); }

    @PostMapping("/campaigns")
    public ApiResponse<CampaignItem> create(@Valid @RequestBody CampaignRequest request) {
        return ApiResponse.ok(service.createCampaign(request));
    }

    @PostMapping("/campaigns/{id}/status")
    public ApiResponse<CampaignItem> status(@PathVariable long id, @RequestBody Map<String, String> body) {
        return ApiResponse.ok(service.setCampaignStatus(id, body.get("status")));
    }

    @PostMapping("/leads/import")
    public ApiResponse<LeadItem> importLead(@Valid @RequestBody LeadImportRequest request) {
        return ApiResponse.ok(service.importAuthorizedLead(request));
    }

    @PostMapping("/leads/{id}/approve")
    public ApiResponse<LeadItem> approve(@PathVariable long id, @Valid @RequestBody OutreachRequest request) {
        return ApiResponse.ok(service.approveOutreach(id, request));
    }

    @PostMapping("/leads/{id}/outreach-script")
    public ApiResponse<OutreachScripts> outreachScript(@PathVariable long id,
            @Valid @RequestBody(required = false) OutreachScriptRequest request) {
        return ApiResponse.ok(service.generateOutreachScripts(id, request));
    }

    @PostMapping("/leads/{id}/reanalyze")
    public ApiResponse<LeadReanalyzeResult> reanalyze(@PathVariable long id) {
        return ApiResponse.ok(service.reanalyzeLead(id));
    }
}
