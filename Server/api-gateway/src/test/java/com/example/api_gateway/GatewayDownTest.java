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

@SpringBootTest
@AutoConfigureMockMvc
class GatewayDownTest {

	private static final TestKeys KEYS = TestKeys.start();

	@Autowired
	private MockMvc mockMvc;

	@DynamicPropertySource
	static void properties(DynamicPropertyRegistry registry) {
		registry.add("QUESTION_SERVICE_URL", () -> "http://127.0.0.1:9");
		registry.add("KEYCLOAK_ISSUER_URI", () -> TestKeys.ISSUER);
		registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri", KEYS::jwkSetUri);
	}

	@Test
	void closedPortReturnsBadGatewayWithoutStackTrace() throws Exception {
		mockMvc.perform(get("/api/v1/companies").header(HttpHeaders.HOST, "localhost"))
				.andExpect(status().isBadGateway())
				.andExpect(result -> {
					String body = result.getResponse().getContentAsString();
					assertThat(body).doesNotContain("stackTrace");
					assertThat(body).doesNotContain("question-service");
				});
	}

}
