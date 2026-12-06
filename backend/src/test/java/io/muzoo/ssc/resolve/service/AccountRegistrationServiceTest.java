package io.muzoo.ssc.resolve.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class AccountRegistrationServiceTest {
    @Test
    void normalizesValidEmailAndRejectsInvalidEmails() {
        assertEquals("alice+sec@example.com", AccountRegistrationService.normalizeEmail("  Alice+Sec@Example.COM "));
        assertThrows(ResponseStatusException.class, () -> AccountRegistrationService.normalizeEmail("not-an-email"));
        assertThrows(ResponseStatusException.class, () -> AccountRegistrationService.normalizeEmail(""));
        assertThrows(ResponseStatusException.class, () -> AccountRegistrationService.normalizeEmail(null));
    }

    @Test
    void buildsSafeTenantKeySlugWithRandomSuffix() {
        String key = AccountRegistrationService.buildTenantKey("Acme Security Ops!");
        assertTrue(key.startsWith("acme-security-ops-"));
        assertTrue(key.matches("[a-z0-9-]+"));
    }
}
