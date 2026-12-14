package com.space.notification_service;

import java.util.List;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@CrossOrigin
public class NotificationController {
	private final NotificationRepository repository;

	public NotificationController(NotificationRepository repository) {
		this.repository = repository;
	}

	@GetMapping
	public List<Notification> list(@RequestParam(required = false) Long satelliteId) {
		if (satelliteId != null) {
			return repository.findBySatelliteIdOrderByCreatedAtDesc(satelliteId);
		}
		return repository.findAllByOrderByCreatedAtDesc();
	}
}
