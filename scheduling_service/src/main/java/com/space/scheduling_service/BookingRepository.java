package com.space.scheduling_service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {
	@Query("""
			select b from Booking b
			where b.status = com.space.scheduling_service.BookingStatus.CONFIRMED
			  and b.stationId = :stationId
			  and b.startTime < :endTime
			  and b.endTime > :startTime
			""")
	List<Booking> findStationOverlaps(
			@Param("stationId") Long stationId,
			@Param("startTime") LocalDateTime startTime,
			@Param("endTime") LocalDateTime endTime);

	@Query("""
			select b from Booking b
			where b.status = com.space.scheduling_service.BookingStatus.CONFIRMED
			  and b.satelliteId = :satelliteId
			  and b.startTime < :endTime
			  and b.endTime > :startTime
			""")
	List<Booking> findSatelliteOverlaps(
			@Param("satelliteId") Long satelliteId,
			@Param("startTime") LocalDateTime startTime,
			@Param("endTime") LocalDateTime endTime);
}
