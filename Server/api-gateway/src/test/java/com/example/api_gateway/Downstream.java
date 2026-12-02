package com.example.api_gateway;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

final class Downstream {

	final AtomicInteger hits = new AtomicInteger();
	volatile String method = "";
	volatile String path = "";
	volatile String query = "";
	volatile String body = "";
	volatile String authorization = "";
	volatile String host = "";
	volatile String contentType = "";
	private final HttpServer server;
	private final boolean hang;

	private Downstream(HttpServer server, boolean hang) {
		this.server = server;
		this.hang = hang;
	}

	static Downstream start() {
		return start(false);
	}

	static Downstream hanging() {
		return start(true);
	}

	private static Downstream start(boolean hang) {
		try {
			HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
			Downstream downstream = new Downstream(server, hang);
			server.createContext("/", exchange -> {
				downstream.hits.incrementAndGet();
				downstream.method = exchange.getRequestMethod();
				downstream.path = exchange.getRequestURI().getPath();
				downstream.query = exchange.getRequestURI().getRawQuery() == null ? "" : exchange.getRequestURI().getRawQuery();
				downstream.authorization = header(exchange, "Authorization");
				downstream.host = header(exchange, "Host");
				downstream.contentType = header(exchange, "Content-Type");
				downstream.body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
				if (hang) {
					try {
						Thread.sleep(5_000);
					} catch (InterruptedException exception) {
						Thread.currentThread().interrupt();
					}
				}
				int status = switch (downstream.path) {
					case "/api/v1/protected" -> 401;
					case "/api/v1/moderation/submissions" -> 403;
					default -> 200;
				};
				byte[] response = downstream.path.startsWith("/v3/") || downstream.path.startsWith("/swagger-ui")
						? downstream.path.getBytes(StandardCharsets.UTF_8)
						: "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
				exchange.getResponseHeaders().add("Content-Type", "application/json");
				exchange.sendResponseHeaders(status, response.length);
				exchange.getResponseBody().write(response);
				exchange.close();
			});
			server.start();
			return downstream;
		} catch (IOException exception) {
			throw new IllegalStateException(exception);
		}
	}

	String baseUrl() {
		return "http://127.0.0.1:" + server.getAddress().getPort();
	}

	private static String header(com.sun.net.httpserver.HttpExchange exchange, String name) {
		return exchange.getRequestHeaders().getFirst(name) == null ? "" : exchange.getRequestHeaders().getFirst(name);
	}

}
