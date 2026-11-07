package io.muzoo.ssc.patchit;

import java.util.HashMap;
import java.util.Map;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public final class StartupConfigurationGuard {
    public StartupConfigurationGuard(Environment environment) {
        Map<String, String> values = new HashMap<>();
        values.put("SPRING_DATASOURCE_URL", environment.getProperty("spring.datasource.url"));
        values.put("SPRING_DATASOURCE_USERNAME", environment.getProperty("spring.datasource.username"));
        values.put("SPRING_DATASOURCE_PASSWORD", environment.getProperty("spring.datasource.password"));
        values.put("APP_SESSION_SECRET", environment.getProperty("APP_SESSION_SECRET"));
        values.put("APP_CORS_ORIGINS", environment.getProperty("APP_CORS_ORIGINS"));
        RequiredConfiguration.verify(values);
    }
}
