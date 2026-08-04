package com.lingque.geo.bottraffic.controller;

import com.lingque.geo.bottraffic.dto.BotTrafficDtos.BeaconRequest;
import com.lingque.geo.bottraffic.dto.BotTrafficDtos.OverviewResponse;
import com.lingque.geo.bottraffic.dto.BotTrafficDtos.PageItem;
import com.lingque.geo.bottraffic.dto.BotTrafficDtos.PageUpsertRequest;
import com.lingque.geo.bottraffic.service.BotTrafficService;
import com.lingque.geo.common.api.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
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

/** Bot/CDN 流量识别与转化归因：公开埋点采集 + 登录后总览/站点页面管理（租户隔离） */
@RestController
public class BotTrafficController {

    private final BotTrafficService botTrafficService;

    public BotTrafficController(BotTrafficService botTrafficService) {
        this.botTrafficService = botTrafficService;
    }

    /** 公开 Beacon：站点 JS / CDN 日志上报页面访问，无需登录（/public/** 已放行） */
    @PostMapping("/public/analytics/bot-traffic/beacon")
    public ApiResponse<Void> beacon(@RequestBody(required = false) BeaconRequest request,
                                    HttpServletRequest httpRequest) {
        String ip = httpRequest.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank()) ip = httpRequest.getRemoteAddr();
        if (ip != null && ip.contains(",")) ip = ip.split(",")[0].trim();
        String userAgent = httpRequest.getHeader("User-Agent");
        botTrafficService.track(request, userAgent, ip);
        return ApiResponse.ok(null);
    }

    /** 登录后总览：Bot 访问趋势 / 分 Bot / 分页 / 分品类 */
    @GetMapping("/bot-traffic/overview")
    public ApiResponse<OverviewResponse> overview(@RequestParam(defaultValue = "30") int days) {
        return ApiResponse.ok(botTrafficService.getOverview(days));
    }

    /** 站点页面管理 */
    @GetMapping("/bot-traffic/pages")
    public ApiResponse<List<PageItem>> listPages() {
        return ApiResponse.ok(botTrafficService.listPages());
    }

    @PostMapping("/bot-traffic/pages")
    public ApiResponse<PageItem> createPage(@Valid @RequestBody PageUpsertRequest request) {
        return ApiResponse.ok(botTrafficService.createPage(request));
    }

    @PutMapping("/bot-traffic/pages/{id}")
    public ApiResponse<PageItem> updatePage(@PathVariable Long id,
                                            @Valid @RequestBody PageUpsertRequest request) {
        return ApiResponse.ok(botTrafficService.updatePage(id, request));
    }

    @DeleteMapping("/bot-traffic/pages/{id}")
    public ApiResponse<Void> deletePage(@PathVariable Long id) {
        botTrafficService.deletePage(id);
        return ApiResponse.ok(null);
    }
}
