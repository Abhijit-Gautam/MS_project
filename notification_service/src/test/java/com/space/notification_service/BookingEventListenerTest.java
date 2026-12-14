package com.space.notification_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class BookingEventListenerTest {

	@Test
	void savesHighSeverityNotificationForDisplacedBooking() {
		NotificationRepository repo = mock(NotificationRepository.class);
		when(repo.existsByEventId("evt-1")).thenReturn(false);

		BookingEventListener listener = new BookingEventListener(repo);
		BookingEvent event = new BookingEvent(
				"evt-1",
				"BOOKING_DISPLACED",
				12L,
				1L,
				2L,
				LocalDateTime.of(2026, 12, 20, 10, 0),
				LocalDateTime.of(2026, 12, 20, 11, 0),
				5,
				"Displaced by a higher-priority satellite booking",
				LocalDateTime.now());

		listener.handleBookingEvent(event);

		ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
		verify(repo).save(captor.capture());
		assertEquals("HIGH", captor.getValue().getSeverity());
		assertEquals("BOOKING_DISPLACED", captor.getValue().getEventType());
		assertEquals(12L, captor.getValue().getBookingId());
	}

	@Test
	void ignoresDuplicateEventId() {
		NotificationRepository repo = mock(NotificationRepository.class);
		when(repo.existsByEventId("evt-dup")).thenReturn(true);

		BookingEventListener listener = new BookingEventListener(repo);
		BookingEvent event = new BookingEvent(
				"evt-dup",
				"BOOKING_CONFIRMED",
				5L,
				1L,
				1L,
				LocalDateTime.now(),
				LocalDateTime.now().plusHours(1),
				5,
				"Booking confirmed",
				LocalDateTime.now());

		listener.handleBookingEvent(event);

		verify(repo, never()).save(any());
	}
}
