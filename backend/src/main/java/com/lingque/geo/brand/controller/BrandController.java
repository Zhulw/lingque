package com.lingque.geo.brand.controller;

import com.lingque.geo.brand.dto.BrandDtos.BrandCreateRequest;
import com.lingque.geo.brand.dto.BrandDtos.BrandItem;
import com.lingque.geo.brand.dto.BrandDtos.BrandUpdateRequest;
import com.lingque.geo.brand.service.BrandService;
import com.lingque.geo.common.api.ApiResponse;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 多品牌注册表管理（品牌档案之外的品牌维度） */
@RestController
@RequestMapping("/brand-registry")
public class BrandController {

    private final BrandService brandService;

    public BrandController(BrandService brandService) {
        this.brandService = brandService;
    }

    /** 品牌列表 */
    @GetMapping
    public ApiResponse<List<BrandItem>> list() {
        return ApiResponse.ok(brandService.list());
    }

    /** 默认品牌 */
    @GetMapping("/default")
    public ApiResponse<BrandItem> defaultBrand() {
        return ApiResponse.ok(brandService.defaultBrand());
    }

    /** 创建品牌 */
    @PostMapping
    public ApiResponse<BrandItem> create(@RequestBody BrandCreateRequest request) {
        return ApiResponse.ok(brandService.create(request));
    }

    /** 更新品牌 */
    @PutMapping("/{id}")
    public ApiResponse<BrandItem> update(@PathVariable Long id, @RequestBody BrandUpdateRequest request) {
        return ApiResponse.ok(brandService.update(id, request));
    }

    /** 删除品牌 */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        brandService.delete(id);
        return ApiResponse.ok(null);
    }

    /** 设置默认品牌 */
    @PostMapping("/{id}/default")
    public ApiResponse<BrandItem> setDefault(@PathVariable Long id) {
        return ApiResponse.ok(brandService.setDefault(id));
    }
}
