package com.example.api_gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "app.gateway")
public class GatewayProperties {

	private List<String> allowedHosts = new ArrayList<>(List.of("localhost", "127.0.0.1"));

	private String openApiServerUrl = "";

	private List<String> allowedOriginPatterns = new ArrayList<>(List.of(
			"http://localhost:[*]",
			"http://127.0.0.1:[*]"
	));

	public List<String> getAllowedHosts() {
		return allowedHosts;
	}

	public void setAllowedHosts(List<String> allowedHosts) {
		this.allowedHosts = allowedHosts;
	}

	public String getOpenApiServerUrl() {
		return openApiServerUrl;
	}

	public void setOpenApiServerUrl(String openApiServerUrl) {
		this.openApiServerUrl = openApiServerUrl;
	}

	public List<String> getAllowedOriginPatterns() {
		return allowedOriginPatterns;
	}

	public void setAllowedOriginPatterns(List<String> allowedOriginPatterns) {
		this.allowedOriginPatterns = allowedOriginPatterns;
	}

}
