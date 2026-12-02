package com.example.api_gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class GatewayProxyTest {

	private static final Downstream DOWNSTREAM = Downstream.start();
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
	void publicGetReachesDownstreamWithPathAndQuery() throws Exception {
		int before = DOWNSTREAM.hits.get();
		mockMvc.perform(get("/api/v1/companies")
						.header(HttpHeaders.HOST, "localhost")
						.queryParam("page", "1"))
				.andExpect(status().isOk());
		assertThat(DOWNSTREAM.hits.get()).isEqualTo(before + 1);
		assertThat(DOWNSTREAM.method).isEqualTo("GET");
		assertThat(DOWNSTREAM.path).isEqualTo("/api/v1/companies");
		assertThat(DOWNSTREAM.query).contains("page=1");
		assertThat(DOWNSTREAM.authorization).isEmpty();
		assertThat(DOWNSTREAM.host).startsWith("localhost");
	}

	@Test
	void postBodyAndAuthorizationAreForwardedUnchanged() throws Exception {
		String token = KEYS.token("interviewpulse-api", TestKeys.ISSUER, Instant.now().plusSeconds(300));
		mockMvc.perform(post("/api/v1/submissions")
						.header(HttpHeaders.HOST, "localhost")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"company\":\"Acme\"}"))
				.andExpect(status().isOk());
		assertThat(DOWNSTREAM.method).isEqualTo("POST");
		assertThat(DOWNSTREAM.body).isEqualTo("{\"company\":\"Acme\"}");
		assertThat(DOWNSTREAM.authorization).isEqualTo("Bearer " + token);
		assertThat(DOWNSTREAM.contentType).contains("application/json");
	}

	@Test
	void missingTokenOnProtectedRouteIsForwarded() throws Exception {
		int before = DOWNSTREAM.hits.get();
		mockMvc.perform(get("/api/v1/protected").header(HttpHeaders.HOST, "localhost"))
				.andExpect(status().isUnauthorized());
		assertThat(DOWNSTREAM.hits.get()).isEqualTo(before + 1);
	}

	@Test
	void moderatorForbiddenStatusIsPreserved() throws Exception {
		String token = KEYS.token("interviewpulse-api", TestKeys.ISSUER, Instant.now().plusSeconds(300));
		mockMvc.perform(get("/api/v1/moderation/submissions")
						.header(HttpHeaders.HOST, "localhost")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void invalidTokensNeverReachDownstream() throws Exception {
		assertRejected(KEYS.tokenSignedWithOtherKey());
		assertRejected(KEYS.token("interviewpulse-api", "http://evil.example", Instant.now().plusSeconds(300)));
		assertRejected(KEYS.token("other-api", TestKeys.ISSUER, Instant.now().plusSeconds(300)));
		assertRejected(KEYS.token("interviewpulse-api", TestKeys.ISSUER, Instant.now().minusSeconds(180)));
	}

	@Test
	void swaggerPathsAreProxiedAndSpoofedHostIsRejected() throws Exception {
		int before = DOWNSTREAM.hits.get();
		mockMvc.perform(get("/v3/api-docs").header(HttpHeaders.HOST, "localhost"))
				.andExpect(status().isOk());
		mockMvc.perform(get("/v3/api-docs/swagger-config").header(HttpHeaders.HOST, "localhost"))
				.andExpect(status().isOk());
		mockMvc.perform(get("/swagger-ui.html").header(HttpHeaders.HOST, "localhost"))
				.andExpect(status().isOk());
		mockMvc.perform(get("/swagger-ui/index.html").header(HttpHeaders.HOST, "localhost"))
				.andExpect(status().isOk());
		assertThat(DOWNSTREAM.host).startsWith("localhost");
		assertThat(DOWNSTREAM.host).doesNotContain("question-service");

		int afterDocs = DOWNSTREAM.hits.get();
		mockMvc.perform(get("/v3/api-docs").header(HttpHeaders.HOST, "evil.example"))
				.andExpect(status().isBadRequest());
		assertThat(DOWNSTREAM.hits.get()).isEqualTo(afterDocs);
		assertThat(afterDocs).isGreaterThan(before);
	}

	@Test
	void corsPreflightAllowsLocalOriginAndRejectsForeignOrigin() throws Exception {
		mockMvc.perform(options("/api/v1/companies")
						.header(HttpHeaders.HOST, "localhost")
						.header(HttpHeaders.ORIGIN, "http://localhost:5173")
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization"))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"))
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, "Authorization"));

		mockMvc.perform(options("/api/v1/companies")
						.header(HttpHeaders.HOST, "localhost")
						.header(HttpHeaders.ORIGIN, "https://evil.example")
						.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
				.andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
	}

	@Test
	void actuatorHealthStaysOnTheGateway() throws Exception {
		int before = DOWNSTREAM.hits.get();
		mockMvc.perform(get("/actuator/health"))
				.andExpect(status().isOk())
				.andExpect(result -> assertThat(result.getResponse().getContentAsString()).doesNotContain("components"));
		mockMvc.perform(get("/actuator/env")).andExpect(status().isNotFound());
		mockMvc.perform(get("/actuator/gateway")).andExpect(status().isNotFound());
		mockMvc.perform(get("/unknown").header(HttpHeaders.HOST, "localhost")).andExpect(status().isNotFound());
		assertThat(DOWNSTREAM.hits.get()).isEqualTo(before);
	}

	private void assertRejected(String token) throws Exception {
		int before = DOWNSTREAM.hits.get();
		mockMvc.perform(get("/api/v1/companies")
						.header(HttpHeaders.HOST, "localhost")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isUnauthorized());
		assertThat(DOWNSTREAM.hits.get()).isEqualTo(before);
	}

}
