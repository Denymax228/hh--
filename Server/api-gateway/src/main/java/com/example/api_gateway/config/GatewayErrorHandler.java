package com.example.api_gateway.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;

import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.SocketTimeoutException;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.Map;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GatewayErrorHandler {

	@ExceptionHandler(ResourceAccessException.class)
	public ResponseEntity<Map<String, String>> downstreamUnavailable(ResourceAccessException exception, HttpServletRequest request) {
		return response(exception);
	}

	@ExceptionHandler({ConnectException.class, SocketTimeoutException.class, HttpTimeoutException.class})
	public ResponseEntity<Map<String, String>> ioFailure(Exception exception) {
		return response(exception);
	}

	private static ResponseEntity<Map<String, String>> response(Throwable exception) {
		boolean timeout = isTimeout(exception);
		HttpStatus status = timeout ? HttpStatus.GATEWAY_TIMEOUT : HttpStatus.BAD_GATEWAY;
		String error = timeout ? "Gateway Timeout" : "Bad Gateway";
		return ResponseEntity.status(status).body(Map.of("error", error));
	}

	private static boolean isTimeout(Throwable exception) {
		Throwable current = exception;
		while (current != null) {
			if (current instanceof SocketTimeoutException
					|| current instanceof HttpTimeoutException
					|| current instanceof HttpConnectTimeoutException) {
				return true;
			}
			if (current instanceof ConnectException || current instanceof NoRouteToHostException) {
				return false;
			}
			current = current.getCause();
		}
		return false;
	}

}
