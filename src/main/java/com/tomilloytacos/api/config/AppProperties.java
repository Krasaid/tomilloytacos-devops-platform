package com.tomilloytacos.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private final Security security = new Security();

    public Security getSecurity() {
        return security;
    }

    public static class Security {
        private String staffApiKey;

        public String getStaffApiKey() {
            return staffApiKey;
        }

        public void setStaffApiKey(String staffApiKey) {
            this.staffApiKey = staffApiKey;
        }
    }
}
