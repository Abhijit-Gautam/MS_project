package com.space.scheduling_service;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {
	public static final String BOOKING_EXCHANGE = "booking.events.exchange";

	@Bean
	TopicExchange bookingEventsExchange() {
		return new TopicExchange(BOOKING_EXCHANGE, true, false);
	}

	@Bean
	MessageConverter jsonMessageConverter() {
		return new JacksonJsonMessageConverter();
	}
}
