package com.example.question_service.security;

import com.example.question_service.config.SecurityConfig;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = AudienceJwtTest.TestApplication.class)
@AutoConfigureMockMvc
class AudienceJwtTest {

	private static final RSAKey KEY = rsa();
	private static final HttpServer JWKS = jwks(KEY);

	@Autowired
	private MockMvc mockMvc;

	@DynamicPropertySource
	static void properties(DynamicPropertyRegistry registry) {
		registry.add("KEYCLOAK_ISSUER_URI", () -> "http://issuer.test");
		registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", () -> "http://issuer.test");
		registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri", () ->
				"http://127.0.0.1:" + JWKS.getAddress().getPort() + "/jwks");
		registry.add("app.security.roles-claim", () -> "realm_access.roles");
	}

	@Test
	void acceptedAudiencePassesAndForeignAudienceIsRejected() throws Exception {
		mockMvc.perform(get("/secured-probe").header(HttpHeaders.AUTHORIZATION, "Bearer " + token("interviewpulse-api")))
				.andExpect(status().isOk());
		mockMvc.perform(get("/secured-probe").header(HttpHeaders.AUTHORIZATION, "Bearer " + token("other-api")))
				.andExpect(status().isUnauthorized());
	}

	private static String token(String audience) {
		try {
			var claims = new com.nimbusds.jwt.JWTClaimsSet.Builder()
					.issuer("http://issuer.test")
					.subject("user-1")
					.audience(audience)
					.issueTime(java.util.Date.from(Instant.now().minusSeconds(30)))
					.expirationTime(java.util.Date.from(Instant.now().plusSeconds(300)))
					.build();
			var jwt = new com.nimbusds.jwt.SignedJWT(
					new com.nimbusds.jose.JWSHeader.Builder(com.nimbusds.jose.JWSAlgorithm.RS256).keyID(KEY.getKeyID()).build(),
					claims
			);
			jwt.sign(new com.nimbusds.jose.crypto.RSASSASigner(KEY));
			return jwt.serialize();
		} catch (Exception exception) {
			throw new IllegalStateException(exception);
		}
	}

	private static RSAKey rsa() {
		try {
			return new RSAKeyGenerator(2048).keyID("question-service-test").generate();
		} catch (Exception exception) {
			throw new IllegalStateException(exception);
		}
	}

	private static HttpServer jwks(RSAKey key) {
		try {
			HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
			server.createContext("/jwks", exchange -> {
				byte[] body = new JWKSet(key.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
				exchange.getResponseHeaders().add("Content-Type", "application/json");
				exchange.sendResponseHeaders(200, body.length);
				exchange.getResponseBody().write(body);
				exchange.close();
			});
			server.start();
			return server;
		} catch (Exception exception) {
			throw new IllegalStateException(exception);
		}
	}

	@SpringBootConfiguration
	@EnableAutoConfiguration(excludeName = {
			"org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
			"org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration",
			"org.springframework.boot.liquibase.autoconfigure.LiquibaseAutoConfiguration",
			"org.springframework.boot.data.jpa.autoconfigure.JpaRepositoriesAutoConfiguration"
	})
	@EnableConfigurationProperties(SecurityProperties.class)
	@Import({SecurityConfig.class, JwtRoleConverter.class, Probe.class})
	static class TestApplication {
	}

	@RestController
	static class Probe {
		@GetMapping("/secured-probe")
		String ok() {
			return "ok";
		}
	}

}
