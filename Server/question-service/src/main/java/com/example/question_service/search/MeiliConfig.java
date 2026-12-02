package com.example.question_service.search;

import com.meilisearch.sdk.Client;
import com.meilisearch.sdk.Config;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class MeiliConfig {

    @Bean
    @ConditionalOnProperty(prefix = "meili", name = "enabled", havingValue = "true")
    Client meiliClient(MeiliProperties properties) {
        return new Client(new Config(properties.host(), properties.apiKey()));
    }
}
