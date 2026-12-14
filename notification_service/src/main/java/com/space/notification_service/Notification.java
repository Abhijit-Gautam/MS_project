package com.space.notification_service;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "notifications")
public class Notification {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true)
	private String eventId;

	@Column(nullable = false)
	private Long bookingId;

	@Column(nullable = false)
	private Long satelliteId;

	@Column(nullable = false)
	private Long stationId;

	@Column(nullable = false)
	private String eventType;

	@Column(nullable = false)
	private String severity;

	@Column(nullable = false, length = 500)
	private String message;

	@Column(nullable = false)
	private LocalDateTime createdAt;

	protected Notification() {
	}

	public Notification(String eventId, Long bookingId, Long satelliteId, Long stationId,
			String eventType, String severity, String message, LocalDateTime createdAt) {
		this.eventId = eventId;
		this.bookingId = bookingId;
		this.satelliteId = satelliteId;
		this.stationId = stationId;
		this.eventType = eventType;
		this.severity = severity;
		this.message = message;
		this.createdAt = createdAt;
	}

	public Long getId() { return id; }
	public String getEventId() { return eventId; }
	public Long getBookingId() { return bookingId; }
	public Long getSatelliteId() { return satelliteId; }
	public Long getStationId() { return stationId; }
	public String getEventType() { return eventType; }
	public String getSeverity() { return severity; }
	public String getMessage() { return message; }
	public LocalDateTime getCreatedAt() { return createdAt; }
}
