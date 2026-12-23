package com.tomilloytacos.api.config;

import jakarta.annotation.PostConstruct;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

/**
 * Fails fast on startup when STAFF_API_KEY is missing outside the 'test' profile.
 */
@Component
public class StaffApiKeyStartupValidator {

    private final AppProperties appProperties;
    private final Environment environment;

    public StaffApiKeyStartupValidator(AppProperties appProperties, Environment environment) {
        this.appProperties = appProperties;
        this.environment = environment;
    }

    @PostConstruct
    public void validate() {
        if (environment.acceptsProfiles(Profiles.of("test"))) {
            return;
        }
        String key = appProperties.getSecurity().getStaffApiKey();
        if (key == null || key.isBlank()) {
            throw new IllegalStateException(
                    "STAFF_API_KEY must be configured when running outside the 'test' profile"
            );
        }
    }
}
