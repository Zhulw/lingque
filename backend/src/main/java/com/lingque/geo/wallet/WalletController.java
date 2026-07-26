package com.lingque.geo.wallet;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.common.page.PageResponse;
import com.lingque.geo.log.annotation.OperationLog;
import com.lingque.geo.wallet.dto.*;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/wallet")
@PreAuthorize("hasRole('TENANT_ADMIN')")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @GetMapping
    public ApiResponse<WalletResponse> getWallet() {
        return ApiResponse.ok(walletService.getWallet());
    }

    @GetMapping("/transactions/{id}")
    public ApiResponse<TransactionResponse> getTransactionById(@PathVariable String id) {
        return ApiResponse.ok(walletService.getTransactionById(id));
    }

    @GetMapping("/transactions")
    public ApiResponse<PageResponse<TransactionResponse>> getTransactionPage(
        @RequestParam(defaultValue = "1") long pageNo,
        @RequestParam(defaultValue = "10") long pageSize,
        @RequestParam(required = false) String type,
        @RequestParam(required = false) String status
    ) {
        return ApiResponse.ok(walletService.getTransactionPage(pageNo, pageSize, type, status));
    }

    @OperationLog(module = "钱包", operation = "充值", description = "钱包充值")
    @PostMapping("/recharge")
    public ApiResponse<TransactionResponse> recharge(@Valid @RequestBody RechargeRequest request) {
        return ApiResponse.ok(walletService.recharge(request));
    }

    @OperationLog(module = "钱包", operation = "提现", description = "钱包提现")
    @PostMapping("/withdraw")
    public ApiResponse<TransactionResponse> withdraw(@Valid @RequestBody WithdrawRequest request) {
        return ApiResponse.ok(walletService.withdraw(request));
    }

    @OperationLog(module = "钱包", operation = "转账", description = "钱包转账")
    @PostMapping("/transfer")
    public ApiResponse<TransactionResponse> transfer(@Valid @RequestBody TransferRequest request) {
        return ApiResponse.ok(walletService.transfer(request));
    }

    @OperationLog(module = "钱包", operation = "冻结余额", description = "冻结钱包余额")
    @PostMapping("/freeze")
    public ApiResponse<TransactionResponse> freezeBalance(@Valid @RequestBody FreezeRequest request) {
        return ApiResponse.ok(walletService.freezeBalance(request));
    }

    @OperationLog(module = "钱包", operation = "解冻余额", description = "解冻钱包余额")
    @PostMapping("/unfreeze")
    public ApiResponse<TransactionResponse> unfreezeBalance(@Valid @RequestBody UnfreezeRequest request) {
        return ApiResponse.ok(walletService.unfreezeBalance(request));
    }
}
