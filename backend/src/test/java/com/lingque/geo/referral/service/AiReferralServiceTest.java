package com.lingque.geo.referral.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import com.lingque.geo.auth.TenantGuard;
import com.lingque.geo.referral.mapper.AiReferralEventMapper;
import com.lingque.geo.referral.mapper.AiReferralSessionMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class AiReferralServiceTest {

    private AiReferralService service;

    @BeforeEach
    void setUp() {
        service = new AiReferralService(
                mock(JdbcTemplate.class),
                mock(AiReferralEventMapper.class),
                mock(AiReferralSessionMapper.class),
                mock(TenantGuard.class));
    }

    @Test
    void classifiesKnownAiDomainAndItsSubdomains() {
        AiReferralService.PlatformInfo exact = service.classify("https://chatgpt.com/c/123", null);
        AiReferralService.PlatformInfo subdomain = service.classify("https://share.chatgpt.com/a", null);

        assertEquals("chatgpt", exact.code());
        assertTrue(exact.ai());
        assertEquals("chatgpt", subdomain.code());
        assertTrue(subdomain.ai());
    }

    @Test
    void doesNotClassifyLookalikeDomainAsAiTraffic() {
        AiReferralService.PlatformInfo result = service.classify("https://notchatgpt.com/a", null);

        assertEquals("other", result.code());
        assertFalse(result.ai());
    }
}
