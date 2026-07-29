package com.lingque.geo.knowledge.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.lingque.geo.common.exception.BizException;
import org.junit.jupiter.api.Test;

class PublicHttpUrlValidatorTest {

    @Test
    void allowsPublicHttpAndHttpsEndpoints() {
        assertEquals(
                "https://93.184.216.34/path?q=1",
                PublicHttpUrlValidator.validate("https://93.184.216.34/path?q=1").toASCIIString()
        );
        assertEquals(
                "https://[2606:4700:4700::1111]/dns-query",
                PublicHttpUrlValidator.validate("https://[2606:4700:4700::1111]/dns-query").toASCIIString()
        );
    }

    @Test
    void blocksLoopbackPrivateLinkLocalAndCarrierGradeNat() {
        assertBlocked("http://127.0.0.1/admin");
        assertBlocked("http://10.0.0.8/");
        assertBlocked("http://192.168.1.1/");
        assertBlocked("http://169.254.169.254/latest/meta-data/");
        assertBlocked("http://100.64.0.1/");
    }

    @Test
    void blocksLocalNamesCredentialsAndNonWebPorts() {
        assertBlocked("http://localhost/");
        assertBlocked("http://user:pass@93.184.216.34/");
        assertBlocked("http://93.184.216.34:8080/");
        assertBlocked("file:///etc/passwd");
    }

    private void assertBlocked(String url) {
        assertThrows(BizException.class, () -> PublicHttpUrlValidator.validate(url));
    }
}
