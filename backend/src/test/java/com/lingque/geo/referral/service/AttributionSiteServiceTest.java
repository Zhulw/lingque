package com.lingque.geo.referral.service;

import static org.assertj.core.api.Assertions.assertThat;

import static org.mockito.Mockito.mock;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lingque.geo.auth.TenantGuard;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class AttributionSiteServiceTest {

    @Test
    void normalizesDomainsForTenantSafeMatching() {
        assertThat(AttributionSiteService.normalizeDomain("https://www.Example.com/path")).isEqualTo("example.com");
        assertThat(AttributionSiteService.normalizeDomain("shop.example.com")).isEqualTo("shop.example.com");
        assertThat(AttributionSiteService.normalizeDomain("not a domain")).isEmpty();
    }

    @Test
    void trackerProvidesAutomaticAndExplicitConversions() {
        AttributionSiteService service = new AttributionSiteService(
                mock(JdbcTemplate.class), mock(TenantGuard.class), mock(AiReferralService.class),
                new ObjectMapper(), "https://www.lingquegeo.com");

        assertThat(service.trackerScript())
                .contains("trackConversion")
                .contains("form_submit")
                .contains("phone_click")
                .contains("mode:'no-cors'")
                .doesNotContain("innerText");
    }
}
