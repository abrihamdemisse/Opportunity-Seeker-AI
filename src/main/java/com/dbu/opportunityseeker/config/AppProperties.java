package com.dbu.opportunityseeker.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * External integration and runtime settings. Secrets come from environment variables only
 * (NFR-03) and are never written to logs.
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(String baseUrl, Search search, Ai ai, Fetch fetch) {

    public record Search(String provider, int maxResults, int timeoutSeconds, Provider exa) {
    }

    public record Provider(String apiKey, String endpoint) {

        public boolean configured() {
            return apiKey != null && !apiKey.isBlank();
        }
    }

    public record Ai(boolean enabled, String baseUrl, String apiKey, String model, int timeoutSeconds,
                     int maxInputChars) {

        public boolean available() {
            return enabled && apiKey != null && !apiKey.isBlank();
        }
    }

    public record Fetch(int timeoutSeconds, long maxBytes, int maxPagesPerSearch, String userAgent) {
    }
}
