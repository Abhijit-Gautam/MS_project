package com.space.notification_service;

import java.time.LocalDateTime;

public record BookingEvent(
		String eventId,
		String eventType,
		Long bookingId,
		Long satelliteId,
		Long stationId,
		LocalDateTime startTime,
		LocalDateTime endTime,
		int satellitePriority,
		String message,
		LocalDateTime occurredAt) {
}
