package com.space.scheduling_service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class BookingEventPublisher {
	private static final Logger log = LoggerFactory.getLogger(BookingEventPublisher.class);
	private final RabbitTemplate rabbitTemplate;

	public BookingEventPublisher(RabbitTemplate rabbitTemplate) {
		this.rabbitTemplate = rabbitTemplate;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onBookingEvent(BookingEvent event) {
		String routingKey = "booking." + event.eventType().toLowerCase();
		try {
			rabbitTemplate.convertAndSend(RabbitMQConfig.BOOKING_EXCHANGE, routingKey, event);
			log.info("Published {} for booking #{} (satellite #{})",
					event.eventType(), event.bookingId(), event.satelliteId());
		} catch (Exception ex) {
			log.warn("Failed to publish {} for booking #{} to RabbitMQ: {}",
					event.eventType(), event.bookingId(), ex.getMessage());
		}
	}
}
