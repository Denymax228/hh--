package com.example.question_service.search;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "meili")
public record MeiliProperties(boolean enabled, String host, String apiKey, int timeoutMs) {

    public MeiliProperties {
        if (host == null || host.isBlank()) {
            host = "http://127.0.0.1:7700";
        }
        if (apiKey == null) {
            apiKey = "";
        }
        if (timeoutMs <= 0) {
            timeoutMs = 800;
        }
    }
}
