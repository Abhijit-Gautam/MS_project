package com.space.api_gateway;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.json.JsonParserFactory;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
	private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
	private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();

	private final byte[] secretBytes;
	private final long expirationSeconds;

	public JwtService(
			@Value("${jwt.secret}") String secret,
			@Value("${jwt.expiration-seconds:3600}") long expirationSeconds) {
		this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
		this.expirationSeconds = expirationSeconds;
	}

	public record TokenClaims(String username, String role, long expiresAtEpochSeconds) {
	}

	public String generateToken(String username, String role) {
		long now = Instant.now().getEpochSecond();
		long exp = now + expirationSeconds;
		String headerJson = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
		String payloadJson = String.format(
				"{\"sub\":\"%s\",\"role\":\"%s\",\"iat\":%d,\"exp\":%d}",
				escapeJson(username), escapeJson(role), now, exp);

		String headerB64 = URL_ENCODER.encodeToString(headerJson.getBytes(StandardCharsets.UTF_8));
		String payloadB64 = URL_ENCODER.encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));
		String signingInput = headerB64 + "." + payloadB64;
		String signatureB64 = sign(signingInput);
		return signingInput + "." + signatureB64;
	}

	public TokenClaims validateToken(String token) {
		if (token == null || token.isBlank()) {
			throw new IllegalArgumentException("Missing token");
		}
		String[] parts = token.split("\\.");
		if (parts.length != 3) {
			throw new IllegalArgumentException("Malformed JWT token");
		}

		String signingInput = parts[0] + "." + parts[1];
		String expectedSig = sign(signingInput);
		if (!MessageDigest.isEqual(
				expectedSig.getBytes(StandardCharsets.UTF_8),
				parts[2].getBytes(StandardCharsets.UTF_8))) {
			throw new IllegalArgumentException("Invalid JWT signature");
		}

		String payloadJson = new String(URL_DECODER.decode(parts[1]), StandardCharsets.UTF_8);
		Map<String, Object> claims = JsonParserFactory.getJsonParser().parseMap(payloadJson);

		Object subObj = claims.get("sub");
		Object roleObj = claims.get("role");
		Object expObj = claims.get("exp");
		if (subObj == null || expObj == null) {
			throw new IllegalArgumentException("JWT missing required claims");
		}

		long exp = ((Number) expObj).longValue();
		if (Instant.now().getEpochSecond() >= exp) {
			throw new IllegalArgumentException("JWT token expired");
		}

		return new TokenClaims(
				subObj.toString(),
				roleObj != null ? roleObj.toString() : "OPERATOR",
				exp);
	}

	public long getExpirationSeconds() {
		return expirationSeconds;
	}

	private String sign(String data) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));
			return URL_ENCODER.encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
		} catch (Exception ex) {
			throw new IllegalStateException("Failed to sign JWT", ex);
		}
	}

	private static String escapeJson(String value) {
		return value.replace("\\", "\\\\").replace("\"", "\\\"");
	}
}
