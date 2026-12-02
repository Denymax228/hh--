package com.example.api_gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.http.clients.read-timeout=500ms")
@AutoConfigureMockMvc
class GatewayTimeoutTest {

	private static final Downstream DOWNSTREAM = Downstream.hanging();
	private static final TestKeys KEYS = TestKeys.start();

	@Autowired
	private MockMvc mockMvc;

	@DynamicPropertySource
	static void properties(DynamicPropertyRegistry registry) {
		registry.add("QUESTION_SERVICE_URL", DOWNSTREAM::baseUrl);
		registry.add("KEYCLOAK_ISSUER_URI", () -> TestKeys.ISSUER);
		registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri", KEYS::jwkSetUri);
	}

	@Test
	void silentDownstreamIsCutOffByReadTimeout() throws Exception {
		long started = System.nanoTime();
		mockMvc.perform(get("/api/v1/hang").header(HttpHeaders.HOST, "localhost"))
				.andExpect(status().isGatewayTimeout())
				.andExpect(result -> {
					String body = result.getResponse().getContentAsString();
					assertThat(body).doesNotContain("stackTrace");
					assertThat(body).doesNotContain("question-service");
				});
		assertThat(System.nanoTime() - started).isLessThan(3_000_000_000L);
	}

}
