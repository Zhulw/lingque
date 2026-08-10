package com.lingque.geo.customer.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.customer.service.CustomerSupportService;
import com.lingque.geo.customer.service.CustomerSupportService.TicketItem;
import com.lingque.geo.customer.service.CustomerSupportService.TicketReplyRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/platform/customer-support")
public class PlatformCustomerSupportController {
    private final CustomerSupportService service;

    public PlatformCustomerSupportController(CustomerSupportService service) {
        this.service = service;
    }

    @GetMapping("/tickets")
    public ApiResponse<List<TicketItem>> tickets(@RequestParam(required = false) String status) {
        return ApiResponse.ok(service.listForPlatform(status));
    }

    @PostMapping("/tickets/{id}/reply")
    public ApiResponse<TicketItem> reply(@PathVariable long id, @Valid @RequestBody TicketReplyRequest request) {
        return ApiResponse.ok(service.reply(id, request));
    }
}
