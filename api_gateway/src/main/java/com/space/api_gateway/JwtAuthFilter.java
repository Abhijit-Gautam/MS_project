package com.space.api_gateway;

import java.io.IOException;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {
	public static final String ATTR_AUTH_USER = "gateway.auth.user";
	public static final String ATTR_AUTH_ROLE = "gateway.auth.role";

	private final JwtService jwtService;

	public JwtAuthFilter(JwtService jwtService) {
		this.jwtService = jwtService;
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		String path = request.getRequestURI();
		if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
			return true;
		}
		return "/api/auth/login".equals(path) || path.startsWith("/actuator");
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
		if (authHeader == null || !authHeader.startsWith("Bearer ")) {
			writeUnauthorized(response, "Missing Authorization Bearer token");
			return;
		}

		String token = authHeader.substring(7).trim();
		try {
			JwtService.TokenClaims claims = jwtService.validateToken(token);
			request.setAttribute(ATTR_AUTH_USER, claims.username());
			request.setAttribute(ATTR_AUTH_ROLE, claims.role());
			filterChain.doFilter(request, response);
		} catch (IllegalArgumentException ex) {
			writeUnauthorized(response, ex.getMessage());
		}
	}

	private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
		response.setStatus(HttpStatus.UNAUTHORIZED.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setHeader("Access-Control-Allow-Origin", "*");
		response.getWriter().write("{\"error\":\"" + message.replace("\"", "\\\"") + "\"}");
	}
}
