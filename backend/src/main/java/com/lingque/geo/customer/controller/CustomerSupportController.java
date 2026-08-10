package com.lingque.geo.customer.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.customer.service.CustomerSupportService;
import com.lingque.geo.customer.service.CustomerSupportService.TicketItem;
import com.lingque.geo.customer.service.CustomerSupportService.TicketRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/customer-success")
public class CustomerSupportController {
    private final CustomerSupportService service;

    public CustomerSupportController(CustomerSupportService service) {
        this.service = service;
    }

    @GetMapping("/tickets")
    public ApiResponse<List<TicketItem>> tickets() {
        return ApiResponse.ok(service.listForCurrentTenant());
    }

    @PostMapping("/tickets")
    public ApiResponse<TicketItem> create(@Valid @RequestBody TicketRequest request) {
        return ApiResponse.ok(service.create(request));
    }
}
