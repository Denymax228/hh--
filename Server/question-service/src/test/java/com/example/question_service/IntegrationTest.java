package com.example.question_service;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
public abstract class IntegrationTest {

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("DB_URL", TestcontainersConfiguration.POSTGRES::getJdbcUrl);
        registry.add("DB_USER", TestcontainersConfiguration.POSTGRES::getUsername);
        registry.add("DB_PASSWORD", TestcontainersConfiguration.POSTGRES::getPassword);
        registry.add("KEYCLOAK_ISSUER_URI", () -> "http://localhost/realms/test");
        registry.add("KEYCLOAK_ROLES_CLAIM", () -> "realm_access.roles");
        registry.add("SHOW_SQL", () -> "false");
        registry.add("meili.enabled", () -> "false");
    }
}
