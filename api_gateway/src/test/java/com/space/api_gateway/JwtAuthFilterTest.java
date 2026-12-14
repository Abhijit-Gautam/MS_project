package com.space.api_gateway;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class JwtAuthFilterTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JwtService jwtService;

	@Test
	void rejectsProtectedEndpointWithoutJwt() throws Exception {
		mockMvc.perform(get("/api/satellites"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error").exists());
	}

	@Test
	void rejectsProtectedEndpointWithTamperedJwt() throws Exception {
		mockMvc.perform(get("/api/bookings")
						.header("Authorization", "Bearer invalid.jwt.token"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void allowsLoginAndValidatesIssuedJwtOnAuthMe() throws Exception {
		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"operator\",\"password\":\"operator123\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty())
				.andExpect(jsonPath("$.role").value("OPERATOR"));

		String token = jwtService.generateToken("operator", "OPERATOR");
		mockMvc.perform(get("/api/auth/me")
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("operator"))
				.andExpect(jsonPath("$.role").value("OPERATOR"));
	}
}
