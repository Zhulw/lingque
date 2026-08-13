package com.lingque.geo.referral.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.referral.dto.ReferralDtos.ReferralDigestSetting;
import com.lingque.geo.referral.dto.ReferralDtos.ReferralDigestUpdateRequest;
import com.lingque.geo.referral.service.ReferralDigestService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** AI 流量归因日报/周报订阅：读取/更新订阅设置、发送测试摘要 */
@RestController
public class ReferralDigestController {

    private final ReferralDigestService service;

    public ReferralDigestController(ReferralDigestService service) {
        this.service = service;
    }

    @GetMapping("/referral/digest-setting")
    public ApiResponse<ReferralDigestSetting> getSetting() {
        return ApiResponse.ok(service.getSetting());
    }

    @PutMapping("/referral/digest-setting")
    public ApiResponse<ReferralDigestSetting> updateSetting(@Valid @RequestBody ReferralDigestUpdateRequest request) {
        return ApiResponse.ok(service.updateSetting(request));
    }

    @PostMapping("/referral/digest/send-test")
    public ApiResponse<Void> sendTest() {
        service.sendTest();
        return ApiResponse.ok(null);
    }
}
