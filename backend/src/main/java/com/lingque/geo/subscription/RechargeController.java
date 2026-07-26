package com.lingque.geo.subscription;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.subscription.dto.RechargeCreateRequest;
import com.lingque.geo.subscription.dto.RechargeOrderResponse;
import com.lingque.geo.subscription.dto.TenantWalletResponse;
import com.lingque.geo.subscription.dto.TransactionRecordResponse;
import com.lingque.geo.subscription.service.RechargeService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/recharge")
@PreAuthorize("hasRole('TENANT_ADMIN')")
public class RechargeController {

    private final RechargeService rechargeService;

    public RechargeController(RechargeService rechargeService) {
        this.rechargeService = rechargeService;
    }

    @GetMapping("/wallet")
    public ApiResponse<TenantWalletResponse> getTenantWallet() {
        return ApiResponse.ok(rechargeService.getTenantWallet());
    }

    @PostMapping("/orders")
    public ApiResponse<RechargeOrderResponse> createRechargeOrder(@Valid @RequestBody RechargeCreateRequest request) {
        return ApiResponse.ok(rechargeService.createRechargeOrder(request));
    }

    @GetMapping("/orders/{orderNo}")
    public ApiResponse<RechargeOrderResponse> getRechargeOrder(@PathVariable String orderNo) {
        return ApiResponse.ok(rechargeService.getRechargeOrder(orderNo));
    }

    @PostMapping("/orders/{orderNo}/payment-params")
    public ApiResponse<RechargeOrderResponse> getPaymentParams(@PathVariable String orderNo) {
        return ApiResponse.ok(rechargeService.getPaymentParams(orderNo));
    }

    @GetMapping("/orders")
    public ApiResponse<PageResponse<RechargeOrderResponse>> pageRechargeOrders(
        @RequestParam(defaultValue = "1") int pageNo,
        @RequestParam(defaultValue = "10") int pageSize,
        @RequestParam(required = false) String status) {
        return ApiResponse.ok(rechargeService.pageRechargeOrders(pageNo, pageSize, status));
    }

    @PostMapping("/orders/{orderNo}/simulate-payment")
    public ApiResponse<Void> simulatePayment(@PathVariable String orderNo) {
        rechargeService.simulatePayment(orderNo);
        return ApiResponse.ok();
    }

    @GetMapping("/orders/{orderNo}/query")
    public ApiResponse<RechargeOrderResponse> queryOrder(@PathVariable String orderNo) {
        return ApiResponse.ok(rechargeService.queryAndComplete(orderNo));
    }

    @GetMapping("/transactions")
    public ApiResponse<PageResponse<TransactionRecordResponse>> pageTransactions(
        @RequestParam(defaultValue = "1") int pageNo,
        @RequestParam(defaultValue = "10") int pageSize,
        @RequestParam(required = false) String type) {
        return ApiResponse.ok(rechargeService.pageTransactions(pageNo, pageSize, type));
    }

}
