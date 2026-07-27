package com.lingque.geo.supplier;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.supplier.dto.SupplierCreateRequest;
import com.lingque.geo.supplier.dto.SupplierResponse;
import com.lingque.geo.supplier.dto.SupplierUpdateRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/suppliers")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
public class SupplierController {
  private final SupplierService supplierService;

  public SupplierController(SupplierService supplierService) {
    this.supplierService = supplierService;
  }

  @PostMapping
  public ApiResponse<SupplierResponse> create(@Valid @RequestBody SupplierCreateRequest request) {
    return ApiResponse.ok(supplierService.create(request));
  }

  @GetMapping("/{id}")
  public ApiResponse<SupplierResponse> getById(@PathVariable String id) {
    return ApiResponse.ok(supplierService.getById(id));
  }

  @GetMapping("/page")
  public ApiResponse<PageResponse<SupplierResponse>> page(
      @RequestParam(defaultValue = "1") long pageNo,
      @RequestParam(defaultValue = "10") long pageSize,
      @RequestParam(required = false) String type,
      @RequestParam(required = false) String status
  ) {
    return ApiResponse.ok(supplierService.page(pageNo, pageSize, type, status));
  }

  @GetMapping
  public ApiResponse<List<SupplierInfo>> list() {
    return ApiResponse.ok(supplierService.listActive());
  }

  @PutMapping("/{id}")
  public ApiResponse<SupplierResponse> update(
      @PathVariable String id,
      @Valid @RequestBody SupplierUpdateRequest request
  ) {
    return ApiResponse.ok(supplierService.update(id, request));
  }

  @DeleteMapping("/{id}")
  public ApiResponse<Void> delete(@PathVariable String id) {
    supplierService.delete(id);
    return ApiResponse.ok();
  }

  @GetMapping("/meijiehezi/config")
  public ApiResponse<Map<String, Object>> meijieheziConfig() {
    return ApiResponse.ok(supplierService.meijieheziConfig());
  }

  @PostMapping("/meijiehezi/configure")
  public ApiResponse<SupplierInfo> configureMeijiehezi() {
    return ApiResponse.ok(supplierService.configureMeijiehezi());
  }

  @PostMapping("/meijiehezi/test")
  public ApiResponse<Map<String, Object>> testMeijiehezi() {
    return ApiResponse.ok(supplierService.testMeijiehezi());
  }

  /**
   * 同步媒介盒子媒体资源
   */
  @PostMapping("/meijiehezi/sync-media")
  public ApiResponse<List<Map<String, Object>>> syncMeijieheziMedia(@RequestBody Map<String, Object> params) {
    return ApiResponse.ok(supplierService.syncMeijieheziMedia(params));
  }

  /**
   * 通过媒介盒子创建订单
   */
  @PostMapping("/meijiehezi/create-order")
  public ApiResponse<Map<String, Object>> createMeijieheziOrder(@RequestBody Map<String, Object> orderData) {
    return ApiResponse.ok(supplierService.createMeijieheziOrder(orderData));
  }

  /**
   * 查询媒介盒子订单状态
   */
  @GetMapping("/meijiehezi/order-status/{orderId}")
  public ApiResponse<Map<String, Object>> queryMeijieheziOrderStatus(@PathVariable String orderId) {
    return ApiResponse.ok(supplierService.queryMeijieheziOrderStatus(orderId));
  }
}
