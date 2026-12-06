package io.muzoo.ssc.patchit.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

class ApiSafetyFilterOrderTest {
    @Test
    void runsAfterForwardedHeaderFilterAndLoadsProdProfile() throws Exception {
        Order order = ApiSafetyFilter.class.getAnnotation(Order.class);
        assertNotNull(order);
        assertTrue(order.value() > Ordered.HIGHEST_PRECEDENCE,
                "ApiSafetyFilter must run after ForwardedHeaderFilter so X-Forwarded-For is resolved first");
        try (var stream = getClass().getClassLoader().getResourceAsStream("application-prod.yaml")) {
            assertNotNull(stream, "application-prod.yaml must exist on classpath");
            String yaml = new String(stream.readAllBytes());
            assertTrue(yaml.contains("forward-headers-strategy: framework"));
            assertTrue(yaml.contains("ticket-preview:\n    enabled: true"));
            assertTrue(yaml.contains("asset-preview:\n    enabled: true"));
            assertTrue(yaml.contains("posture-export:\n    enabled: true"));
            assertTrue(yaml.contains("import:\n    internal-enabled: true"));
        }
        assertEquals(Ordered.HIGHEST_PRECEDENCE + 10, order.value());
    }
}
