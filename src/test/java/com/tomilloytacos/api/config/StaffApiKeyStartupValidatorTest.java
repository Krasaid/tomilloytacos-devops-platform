package com.tomilloytacos.api.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StaffApiKeyStartupValidatorTest {

    @Test
    void failsOutsideTestProfileWhenKeyIsMissing() {
        AppProperties properties = new AppProperties();
        MockEnvironment environment = new MockEnvironment();

        StaffApiKeyStartupValidator validator = new StaffApiKeyStartupValidator(properties, environment);

        assertThatThrownBy(validator::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("STAFF_API_KEY");
    }

    @Test
    void succeedsInTestProfileEvenWithoutKey() {
        AppProperties properties = new AppProperties();
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("test");

        StaffApiKeyStartupValidator validator = new StaffApiKeyStartupValidator(properties, environment);

        assertThatCode(validator::validate).doesNotThrowAnyException();
    }

    @Test
    void succeedsOutsideTestProfileWhenKeyIsConfigured() {
        AppProperties properties = new AppProperties();
        properties.getSecurity().setStaffApiKey("super-secret-key");
        MockEnvironment environment = new MockEnvironment();

        StaffApiKeyStartupValidator validator = new StaffApiKeyStartupValidator(properties, environment);

        assertThatCode(validator::validate).doesNotThrowAnyException();
    }
}
