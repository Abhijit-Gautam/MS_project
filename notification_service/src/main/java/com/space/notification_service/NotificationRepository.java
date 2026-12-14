package com.space.notification_service;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
	boolean existsByEventId(String eventId);
	List<Notification> findAllByOrderByCreatedAtDesc();
	List<Notification> findBySatelliteIdOrderByCreatedAtDesc(Long satelliteId);
}
