package com.lingque.geo.visibility.controller;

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
        return ApiResponse.success(visibilityAnalysisService.test(request));
    }

    public record ApiResponse<T>(
            int code,
            String message,
            T data
    ) {
        public static <T> ApiResponse<T> success(T data) {
            return new ApiResponse<>(0, "success", data);
        }
    }
}
