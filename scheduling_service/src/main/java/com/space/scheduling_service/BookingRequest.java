package com.space.scheduling_service;

import java.time.LocalDateTime;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

public record BookingRequest(
		@NotNull Long satelliteId,
		@NotNull Long stationId,
		@NotNull @Future LocalDateTime startTime,
		@NotNull @Future LocalDateTime endTime) {
}
