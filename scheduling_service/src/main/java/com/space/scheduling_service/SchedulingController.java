package com.space.scheduling_service;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/bookings")
@CrossOrigin
public class SchedulingController {
	private final SchedulingService service;

	public SchedulingController(SchedulingService service) {
		this.service = service;
	}

	@PostMapping
	public ResponseEntity<Booking> create(@Valid @RequestBody BookingRequest request) {
		Booking booking = service.createBooking(request);
		return ResponseEntity.created(URI.create("/api/bookings/" + booking.getId())).body(booking);
	}

	@GetMapping
	public List<Booking> list() {
		return service.listBookings();
	}

	@GetMapping("/{id}")
	public ResponseEntity<Booking> get(@PathVariable Long id) {
		return ResponseEntity.ok(service.getBooking(id));
	}
}
