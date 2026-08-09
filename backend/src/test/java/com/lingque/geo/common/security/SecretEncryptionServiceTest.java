package com.lingque.geo.common.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SecretEncryptionServiceTest {

    private static final String KEY = "test-master-key-that-is-definitely-long-enough";

    @Test
    void encryptsWithRandomIvAndDecrypts() {
        SecretEncryptionService service = new SecretEncryptionService(KEY);

        String first = service.encrypt("sk-user-secret");
        String second = service.encrypt("sk-user-secret");

        assertTrue(service.isEncrypted(first));
        assertNotEquals(first, second);
        assertEquals("sk-user-secret", service.decrypt(first));
        assertEquals("sk-user-secret", service.decrypt(second));
    }

    @Test
    void supportsLegacyPlaintextDuringUpgrade() {
        SecretEncryptionService service = new SecretEncryptionService(KEY);
        assertFalse(service.isEncrypted("legacy-password"));
        assertEquals("legacy-password", service.decrypt("legacy-password"));
    }

    @Test
    void refusesShortMasterKey() {
        assertThrows(IllegalStateException.class, () -> new SecretEncryptionService("too-short"));
    }
}
