package com.lingque.geo.i18n.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.i18n.dto.*;
import com.lingque.geo.i18n.service.CrossBorderGeoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cross-border")
public class CrossBorderController {

    private final CrossBorderGeoService service;

    public CrossBorderController(CrossBorderGeoService service) {
        this.service = service;
    }

    @GetMapping("/locales")
    public ApiResponse<List<GeoLocaleResponse>> listLocales() {
        return ApiResponse.ok(service.listLocales());
    }

    @PostMapping("/locales")
    public ApiResponse<GeoLocaleResponse> createLocale(@Valid @RequestBody GeoLocaleCreateRequest request) {
        return ApiResponse.ok(service.createLocale(request));
    }

    @PostMapping("/run")
    public ApiResponse<CrossBorderRunResponse> runDetection(@Valid @RequestBody CrossBorderRunRequest request) {
        return ApiResponse.ok(service.runDetection(request));
    }

    @GetMapping("/reports")
    public ApiResponse<List<CrossBorderRunResponse>> listReports() {
        return ApiResponse.ok(service.listReports());
    }

    @GetMapping("/locale-count")
    public ApiResponse<Long> localeCount() {
        return ApiResponse.ok(service.countActiveLocales());
    }

    @PostMapping("/generate-localized")
    public ApiResponse<CrossBorderGenerateResponse> generateLocalized(
            @Valid @RequestBody CrossBorderGenerateRequest request
    ) {
        return ApiResponse.ok(service.generateLocalizedContent(request));
    }
}
