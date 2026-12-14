package com.space.satellite_service;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record SatelliteRequest(
		@NotBlank String name,
		@NotBlank String type,
		@Min(1) int priority,
		String status) {
}
