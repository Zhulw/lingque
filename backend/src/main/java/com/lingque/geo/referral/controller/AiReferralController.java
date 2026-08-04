package com.lingque.geo.referral.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.referral.dto.ReferralDtos.ReferralOverviewResponse;
import com.lingque.geo.referral.dto.ReferralDtos.ReferralTrackRequest;
import com.lingque.geo.referral.service.AiReferralService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** AI Referral：公开埋点采集 + 登录后总览（租户隔离） */
@RestController
public class AiReferralController {

    private final AiReferralService referralService;

    public AiReferralController(AiReferralService referralService) {
        this.referralService = referralService;
    }

    /** 公开 Beacon：公开文章页埋点上报，无需登录（/public/** 已在安全配置放行） */
    @PostMapping("/public/analytics/referral/beacon")
    public ApiResponse<Void> beacon(@RequestBody(required = false) ReferralTrackRequest request,
                                    HttpServletRequest httpRequest) {
        String ip = httpRequest.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank()) ip = httpRequest.getRemoteAddr();
        if (ip != null && ip.contains(",")) ip = ip.split(",")[0].trim();
        String userAgent = httpRequest.getHeader("User-Agent");
        referralService.track(request, ip, userAgent);
        return ApiResponse.ok(null);
    }

    /** 登录后总览：AI Referral 会话/平台/趋势/落地页 */
    @GetMapping("/referral/overview")
    public ApiResponse<ReferralOverviewResponse> overview(
            @RequestParam(defaultValue = "30") int days) {
        return ApiResponse.ok(referralService.getOverview(days));
    }
}
