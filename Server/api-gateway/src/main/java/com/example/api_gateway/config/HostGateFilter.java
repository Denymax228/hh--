package com.example.api_gateway.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URI;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class HostGateFilter extends OncePerRequestFilter {

	private final GatewayProperties properties;

	public HostGateFilter(GatewayProperties properties) {
		this.properties = properties;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		if (request.getRequestURI().startsWith("/actuator")) {
			filterChain.doFilter(request, response);
			return;
		}
		String hostHeader = request.getHeader(HttpHeaders.HOST);
		if (!StringUtils.hasText(hostHeader)) {
			reject(response);
			return;
		}
		if (StringUtils.hasText(properties.getOpenApiServerUrl())) {
			URI publicUri = URI.create(properties.getOpenApiServerUrl());
			String replacement = publicUri.getPort() > 0
					? publicUri.getHost() + ":" + publicUri.getPort()
					: publicUri.getHost();
			filterChain.doFilter(new HostOverrideRequest(request, replacement), response);
			return;
		}
		if (!allowedHosts().contains(hostname(hostHeader))) {
			reject(response);
			return;
		}
		filterChain.doFilter(request, response);
	}

	private Set<String> allowedHosts() {
		return properties.getAllowedHosts().stream()
				.map(host -> host.toLowerCase(Locale.ROOT))
				.collect(Collectors.toSet());
	}

	private static String hostname(String hostHeader) {
		String host = hostHeader.trim().toLowerCase(Locale.ROOT);
		if (host.startsWith("[")) {
			int end = host.indexOf(']');
			return end > 0 ? host.substring(1, end) : host;
		}
		int colon = host.lastIndexOf(':');
		return colon > 0 ? host.substring(0, colon) : host;
	}

	private static void reject(HttpServletResponse response) throws IOException {
		response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
		response.setContentType("application/json");
		response.getWriter().write("{\"error\":\"Invalid host\"}");
	}

	private static final class HostOverrideRequest extends HttpServletRequestWrapper {

		private final String host;

		private HostOverrideRequest(HttpServletRequest request, String host) {
			super(request);
			this.host = host;
		}

		@Override
		public String getHeader(String name) {
			if (HttpHeaders.HOST.equalsIgnoreCase(name)) {
				return host;
			}
			return super.getHeader(name);
		}

		@Override
		public String getServerName() {
			int colon = host.lastIndexOf(':');
			return colon > 0 ? host.substring(0, colon) : host;
		}
	}

}
