package com.example.api_gateway;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

final class TestKeys {

	static final String ISSUER = "http://issuer.test";

	final RSAKey key;
	final HttpServer server;

	private TestKeys(RSAKey key, HttpServer server) {
		this.key = key;
		this.server = server;
	}

	static TestKeys start() {
		try {
			RSAKey key = new RSAKeyGenerator(2048).keyID("test-key").generate();
			HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
			server.createContext("/jwks", exchange -> {
				byte[] body = new JWKSet(key.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
				exchange.getResponseHeaders().add("Content-Type", "application/json");
				exchange.sendResponseHeaders(200, body.length);
				exchange.getResponseBody().write(body);
				exchange.close();
			});
			server.start();
			return new TestKeys(key, server);
		} catch (Exception exception) {
			throw new IllegalStateException(exception);
		}
	}

	String jwkSetUri() {
		return "http://127.0.0.1:" + server.getAddress().getPort() + "/jwks";
	}

	String token(String audience, String issuer, Instant expiresAt) {
		return sign(key, audience, issuer, expiresAt);
	}

	String tokenSignedWithOtherKey() {
		try {
			RSAKey other = new RSAKeyGenerator(2048).keyID("other-key").generate();
			return sign(other, "interviewpulse-api", ISSUER, Instant.now().plusSeconds(300));
		} catch (Exception exception) {
			throw new IllegalStateException(exception);
		}
	}

	private static String sign(RSAKey signingKey, String audience, String issuer, Instant expiresAt) {
		try {
			JWTClaimsSet claims = new JWTClaimsSet.Builder()
					.issuer(issuer)
					.subject("user-1")
					.audience(audience)
					.issueTime(Date.from(expiresAt.minusSeconds(60)))
					.expirationTime(Date.from(expiresAt))
					.build();
			SignedJWT jwt = new SignedJWT(
					new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(signingKey.getKeyID()).build(),
					claims
			);
			jwt.sign(new RSASSASigner(signingKey));
			return jwt.serialize();
		} catch (Exception exception) {
			throw new IllegalStateException(exception);
		}
	}

}
