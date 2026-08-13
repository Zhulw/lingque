package com.lingque.geo.referral.controller;

import com.lingque.geo.common.api.ApiResponse;
import com.lingque.geo.referral.dto.AttributionSiteDtos.SiteBeaconRequest;
import com.lingque.geo.referral.dto.AttributionSiteDtos.SiteCreateRequest;
import com.lingque.geo.referral.dto.AttributionSiteDtos.SiteItem;
import com.lingque.geo.referral.dto.ReferralDtos.SiteVerifyResponse;
import com.lingque.geo.referral.service.AttributionSiteService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AttributionSiteController {

    private final AttributionSiteService service;

    public AttributionSiteController(AttributionSiteService service) {
        this.service = service;
    }

    @GetMapping("/referral/sites")
    public ApiResponse<List<SiteItem>> sites() { return ApiResponse.ok(service.list()); }

    @PostMapping("/referral/sites")
    public ApiResponse<SiteItem> create(@Valid @RequestBody SiteCreateRequest request) {
        return ApiResponse.ok(service.create(request));
    }

    @DeleteMapping("/referral/sites/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ApiResponse.ok(null);
    }

    /** 立即验证接入是否生效 */
    @PostMapping("/referral/sites/{id}/verify")
    public ApiResponse<SiteVerifyResponse> verify(@PathVariable Long id) {
        return ApiResponse.ok(service.verify(id));
    }

    @GetMapping(value = "/public/analytics/referral/tracker.js", produces = "application/javascript;charset=UTF-8")
    public ResponseEntity<String> script() {
        return ResponseEntity.ok().header("Cache-Control", "public, max-age=300").body(service.trackerScript());
    }

    @PostMapping(value = "/public/analytics/referral/site-beacon", consumes = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<Void> beacon(@RequestBody(required = false) String body, HttpServletRequest request) {
        SiteBeaconRequest beacon = service.parseBeacon(body);
        String origin = request.getHeader("Origin");
        if (origin == null || origin.isBlank()) origin = request.getHeader("Referer");
        service.track(beacon, origin, request.getHeader("User-Agent"));
        return ResponseEntity.noContent().build();
    }
}
