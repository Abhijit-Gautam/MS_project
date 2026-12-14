package com.space.api_gateway;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@CrossOrigin
public class GatewayProxyController {
	private final RestClient restClient;
	private final String satelliteServiceUrl;
	private final String stationServiceUrl;
	private final String schedulingServiceUrl;
	private final String notificationServiceUrl;

	public GatewayProxyController(
			RestClient restClient,
			@Value("${satellite.service.url}") String satelliteServiceUrl,
			@Value("${ground-station.service.url}") String stationServiceUrl,
			@Value("${scheduling.service.url}") String schedulingServiceUrl,
			@Value("${notification.service.url}") String notificationServiceUrl) {
		this.restClient = restClient;
		this.satelliteServiceUrl = satelliteServiceUrl;
		this.stationServiceUrl = stationServiceUrl;
		this.schedulingServiceUrl = schedulingServiceUrl;
		this.notificationServiceUrl = notificationServiceUrl;
	}

	@RequestMapping("/api/satellites/**")
	public ResponseEntity<byte[]> proxySatellites(
			HttpServletRequest request,
			@RequestBody(required = false) byte[] body,
			@RequestAttribute(name = JwtAuthFilter.ATTR_AUTH_USER, required = false) String authUser,
			@RequestAttribute(name = JwtAuthFilter.ATTR_AUTH_ROLE, required = false) String authRole) {
		return forward(satelliteServiceUrl, "Satellite service", request, body, authUser, authRole);
	}

	@RequestMapping("/api/stations/**")
	public ResponseEntity<byte[]> proxyStations(
			HttpServletRequest request,
			@RequestBody(required = false) byte[] body,
			@RequestAttribute(name = JwtAuthFilter.ATTR_AUTH_USER, required = false) String authUser,
			@RequestAttribute(name = JwtAuthFilter.ATTR_AUTH_ROLE, required = false) String authRole) {
		return forward(stationServiceUrl, "Ground station service", request, body, authUser, authRole);
	}

	@RequestMapping("/api/bookings/**")
	public ResponseEntity<byte[]> proxyBookings(
			HttpServletRequest request,
			@RequestBody(required = false) byte[] body,
			@RequestAttribute(name = JwtAuthFilter.ATTR_AUTH_USER, required = false) String authUser,
			@RequestAttribute(name = JwtAuthFilter.ATTR_AUTH_ROLE, required = false) String authRole) {
		return forward(schedulingServiceUrl, "Scheduling service", request, body, authUser, authRole);
	}

	@RequestMapping("/api/notifications/**")
	public ResponseEntity<byte[]> proxyNotifications(
			HttpServletRequest request,
			@RequestBody(required = false) byte[] body,
			@RequestAttribute(name = JwtAuthFilter.ATTR_AUTH_USER, required = false) String authUser,
			@RequestAttribute(name = JwtAuthFilter.ATTR_AUTH_ROLE, required = false) String authRole) {
		return forward(notificationServiceUrl, "Notification service", request, body, authUser, authRole);
	}

	private ResponseEntity<byte[]> forward(
			String baseUrl,
			String serviceName,
			HttpServletRequest request,
			byte[] body,
			String authUser,
			String authRole) {
		String query = request.getQueryString();
		String targetUrl = baseUrl + request.getRequestURI() + (query != null ? "?" + query : "");
		HttpMethod method = HttpMethod.valueOf(request.getMethod());

		try {
			RestClient.RequestBodySpec spec = restClient.method(method).uri(targetUrl);
			if (authUser != null) {
				spec.header("X-Auth-User", authUser);
			}
			if (authRole != null) {
				spec.header("X-Auth-Role", authRole);
			}
			String contentType = request.getContentType();
			if (contentType != null) {
				spec.header(HttpHeaders.CONTENT_TYPE, contentType);
			}
			if (body != null && body.length > 0) {
				spec.body(body);
			}

			ResponseEntity<byte[]> upstream = spec.retrieve().toEntity(byte[].class);
			HttpHeaders headers = new HttpHeaders();
			if (upstream.getHeaders().getContentType() != null) {
				headers.setContentType(upstream.getHeaders().getContentType());
			}
			return new ResponseEntity<>(upstream.getBody(), headers, upstream.getStatusCode());
		} catch (RestClientResponseException ex) {
			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_JSON);
			return new ResponseEntity<>(ex.getResponseBodyAsByteArray(), headers, ex.getStatusCode());
		} catch (RestClientException ex) {
			String errorJson = "{\"error\":\"" + serviceName + " is unavailable\"}";
			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_JSON);
			return new ResponseEntity<>(
					errorJson.getBytes(StandardCharsets.UTF_8),
					headers,
					HttpStatus.SERVICE_UNAVAILABLE);
		}
	}
}
