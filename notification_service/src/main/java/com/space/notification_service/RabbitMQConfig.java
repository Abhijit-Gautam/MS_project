package com.space.notification_service;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {
	public static final String BOOKING_EXCHANGE = "booking.events.exchange";
	public static final String NOTIFICATION_QUEUE = "notification.booking.events";

	@Bean
	TopicExchange bookingEventsExchange() {
		return new TopicExchange(BOOKING_EXCHANGE, true, false);
	}

	@Bean
	Queue notificationQueue() {
		return new Queue(NOTIFICATION_QUEUE, true);
	}

	@Bean
	Binding notificationBinding(Queue notificationQueue, TopicExchange bookingEventsExchange) {
		return BindingBuilder.bind(notificationQueue).to(bookingEventsExchange).with("booking.#");
	}

	@Bean
	MessageConverter jsonMessageConverter() {
		return new JacksonJsonMessageConverter();
	}
}
