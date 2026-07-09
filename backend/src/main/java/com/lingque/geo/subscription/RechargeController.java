package com.lingque.geo.subscription;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.subscription.dto.RechargeCreateRequest;
import com.lingque.geo.subscription.dto.RechargeOrderResponse;
import com.lingque.geo.subscription.dto.TenantWalletResponse;
import com.lingque.geo.subscription.dto.TransactionRecordResponse;
import com.lingque.geo.subscription.service.RechargeService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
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

    @PostMapping("/orders/{orderNo}/notify")
    public ApiResponse<String> handlePaymentNotify(@PathVariable String orderNo, HttpServletRequest request) {
        Map<String, String> params = extractRequestParams(request);
        rechargeService.processPaymentCallback(orderNo, params);
        return ApiResponse.ok("success");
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

    private Map<String, String> extractRequestParams(HttpServletRequest request) {
        Map<String, String> params = new HashMap<>();
        Enumeration<String> names = request.getParameterNames();
        while (names.hasMoreElements()) {
            String name = names.nextElement();
            params.put(name, request.getParameter(name));
        }
        try (BufferedReader reader = request.getReader()) {
            String body = reader.lines().collect(Collectors.joining(System.lineSeparator()));
            if (body != null && !body.isBlank()) {
                params.put("body", body);
            }
        } catch (IOException ignored) {
            // ignore
        }
        return params;
    }
}
