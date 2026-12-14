package com.space.ground_station_service;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record GroundStationRequest(
		@NotBlank String name,
		@NotBlank String location,
		@Min(1) int channelCapacity,
		String status) {
}
