package com.space.scheduling_service;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "bookings")
public class Booking {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private Long satelliteId;

	@Column(nullable = false)
	private Long stationId;

	@Column(nullable = false)
	private LocalDateTime startTime;

	@Column(nullable = false)
	private LocalDateTime endTime;

	@Column(nullable = false)
	private int satellitePriority;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private BookingStatus status;

	@Column(nullable = false)
	private String message;

	protected Booking() {
	}

	public Booking(Long satelliteId, Long stationId, LocalDateTime startTime,
			LocalDateTime endTime, int satellitePriority, BookingStatus status, String message) {
		this.satelliteId = satelliteId;
		this.stationId = stationId;
		this.startTime = startTime;
		this.endTime = endTime;
		this.satellitePriority = satellitePriority;
		this.status = status;
		this.message = message;
	}

	public Long getId() { return id; }
	public Long getSatelliteId() { return satelliteId; }
	public Long getStationId() { return stationId; }
	public LocalDateTime getStartTime() { return startTime; }
	public LocalDateTime getEndTime() { return endTime; }
	public int getSatellitePriority() { return satellitePriority; }
	public BookingStatus getStatus() { return status; }
	public String getMessage() { return message; }

	public void setStatus(BookingStatus status) { this.status = status; }
	public void setMessage(String message) { this.message = message; }
}
