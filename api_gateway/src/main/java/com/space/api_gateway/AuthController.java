package com.space.api_gateway;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin
public class AuthController {
	private final JwtService jwtService;
	private final String operatorUsername;
	private final String operatorPassword;
	private final String adminUsername;
	private final String adminPassword;

	public AuthController(
			JwtService jwtService,
			@Value("${auth.operator.username}") String operatorUsername,
			@Value("${auth.operator.password}") String operatorPassword,
			@Value("${auth.admin.username}") String adminUsername,
			@Value("${auth.admin.password}") String adminPassword) {
		this.jwtService = jwtService;
		this.operatorUsername = operatorUsername;
		this.operatorPassword = operatorPassword;
		this.adminUsername = adminUsername;
		this.adminPassword = adminPassword;
	}

	public record LoginRequest(String username, String password) {
	}

	@PostMapping("/login")
	public ResponseEntity<?> login(@RequestBody LoginRequest request) {
		if (request == null || request.username() == null || request.password() == null) {
			return ResponseEntity.badRequest().body(Map.of("error", "Username and password are required"));
		}

		String role = null;
		if (operatorUsername.equals(request.username()) && operatorPassword.equals(request.password())) {
			role = "OPERATOR";
		} else if (adminUsername.equals(request.username()) && adminPassword.equals(request.password())) {
			role = "ADMIN";
		}

		if (role == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
					.body(Map.of("error", "Invalid operator credentials"));
		}

		String token = jwtService.generateToken(request.username(), role);
		return ResponseEntity.ok(Map.of(
				"token", token,
				"tokenType", "Bearer",
				"username", request.username(),
				"role", role,
				"expiresInSeconds", jwtService.getExpirationSeconds()));
	}

	@GetMapping("/me")
	public ResponseEntity<?> me(
			@RequestAttribute(name = JwtAuthFilter.ATTR_AUTH_USER, required = false) String username,
			@RequestAttribute(name = JwtAuthFilter.ATTR_AUTH_ROLE, required = false) String role) {
		return ResponseEntity.ok(Map.of(
				"username", username != null ? username : "unknown",
				"role", role != null ? role : "OPERATOR"));
	}
}
