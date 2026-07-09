package com.lingque.geo.subscription;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.subscription.dto.RechargeCreateRequest;
import com.lingque.geo.subscription.dto.RechargeOrderResponse;
import com.lingque.geo.subscription.dto.TenantWalletResponse;
import com.lingque.geo.subscription.dto.TransactionRecordResponse;
import com.lingque.geo.subscription.service.RechargeService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/recharge")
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

    @GetMapping("/orders")
    public ApiResponse<Page<RechargeOrderResponse>> pageRechargeOrders(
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

    @GetMapping("/transactions")
    public ApiResponse<Page<TransactionRecordResponse>> pageTransactions(
        @RequestParam(defaultValue = "1") int pageNo,
        @RequestParam(defaultValue = "10") int pageSize,
        @RequestParam(required = false) String type) {
        return ApiResponse.ok(rechargeService.pageTransactions(pageNo, pageSize, type));
    }
}
