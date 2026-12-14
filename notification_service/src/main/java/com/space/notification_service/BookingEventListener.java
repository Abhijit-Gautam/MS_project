package com.space.notification_service;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
public class BookingEventListener {
	private static final Logger log = LoggerFactory.getLogger(BookingEventListener.class);
	private final NotificationRepository repository;

	public BookingEventListener(NotificationRepository repository) {
		this.repository = repository;
	}

	@RabbitListener(queues = RabbitMQConfig.NOTIFICATION_QUEUE)
	public void handleBookingEvent(BookingEvent event) {
		if (event == null || event.eventId() == null) {
			return;
		}
		if (repository.existsByEventId(event.eventId())) {
			return;
		}

		String severity = switch (event.eventType()) {
			case "BOOKING_DISPLACED", "BOOKING_REJECTED" -> "HIGH";
			case "ALTERNATIVE_ASSIGNED" -> "WARN";
			default -> "INFO";
		};

		String formattedMessage = String.format(
				"[%s] Booking #%d (Satellite #%d @ Station #%d, %s to %s): %s",
				event.eventType(),
				event.bookingId(),
				event.satelliteId(),
				event.stationId(),
				event.startTime(),
				event.endTime(),
				event.message());

		repository.save(new Notification(
				event.eventId(),
				event.bookingId(),
				event.satelliteId(),
				event.stationId(),
				event.eventType(),
				severity,
				formattedMessage,
				event.occurredAt() != null ? event.occurredAt() : LocalDateTime.now()));

		log.info("Stored {} notification for booking #{} (severity={})",
				event.eventType(), event.bookingId(), severity);
	}
}
