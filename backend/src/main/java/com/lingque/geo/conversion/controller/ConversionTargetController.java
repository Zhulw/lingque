package com.lingque.geo.conversion.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.conversion.dto.ConversionTargetDtos.ConversionTargetRequest;
import com.lingque.geo.conversion.dto.ConversionTargetDtos.ConversionTargetResponse;
import com.lingque.geo.conversion.service.ConversionTargetService;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/conversion-targets")
public class ConversionTargetController {

    private final ConversionTargetService conversionTargetService;

    public ConversionTargetController(ConversionTargetService conversionTargetService) {
        this.conversionTargetService = conversionTargetService;
    }

    @GetMapping
    public ApiResponse<List<ConversionTargetResponse>> list(
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status
    ) {
        return ApiResponse.ok(conversionTargetService.list(targetType, keyword, status));
    }

    @GetMapping("/{id}")
    public ApiResponse<ConversionTargetResponse> get(@PathVariable String id) {
        return ApiResponse.ok(conversionTargetService.get(id));
    }

    @PostMapping
    public ApiResponse<ConversionTargetResponse> create(@RequestBody ConversionTargetRequest request) {
        return ApiResponse.ok(conversionTargetService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<ConversionTargetResponse> update(
            @PathVariable String id,
            @RequestBody ConversionTargetRequest request
    ) {
        return ApiResponse.ok(conversionTargetService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable String id) {
        conversionTargetService.delete(id);
        return ApiResponse.ok();
    }
}
