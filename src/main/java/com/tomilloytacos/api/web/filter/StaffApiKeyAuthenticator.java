package com.tomilloytacos.api.web.filter;

import com.tomilloytacos.api.config.AppProperties;
import com.tomilloytacos.api.web.error.UnauthorizedException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.stereotype.Component;

@Component
public class StaffApiKeyAuthenticator {

    public static final String INVALID_API_KEY_MESSAGE = "Invalid or missing X-API-Key";

    private final AppProperties appProperties;

    public StaffApiKeyAuthenticator(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public boolean isValid(String providedKey) {
        String expectedKey = appProperties.getSecurity().getStaffApiKey();
        if (expectedKey == null || expectedKey.isBlank() || providedKey == null || providedKey.isBlank()) {
            return false;
        }
        byte[] expectedBytes = expectedKey.getBytes(StandardCharsets.UTF_8);
        byte[] providedBytes = providedKey.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expectedBytes, providedBytes);
    }

    public void requireValid(String providedKey) {
        if (!isValid(providedKey)) {
            throw new UnauthorizedException(INVALID_API_KEY_MESSAGE);
        }
    }
}
