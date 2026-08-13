package com.lingque.geo.visibility.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.visibility.dto.VisibilityTestRequest;
import com.lingque.geo.visibility.dto.VisibilityTestResult;
import com.lingque.geo.visibility.service.VisibilityAnalysisService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/visibility")
public class VisibilityController {

    private final VisibilityAnalysisService visibilityAnalysisService;

    public VisibilityController(VisibilityAnalysisService visibilityAnalysisService) {
        this.visibilityAnalysisService = visibilityAnalysisService;
    }

    @PostMapping("/test")
    public ApiResponse<VisibilityTestResult> test(@Valid @RequestBody VisibilityTestRequest request) {
        return ApiResponse.ok(visibilityAnalysisService.test(request));
    }
}
