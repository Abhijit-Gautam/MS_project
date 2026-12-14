package com.space.ground_station_service;

import org.springframework.data.jpa.repository.JpaRepository;

public interface GroundStationRepository extends JpaRepository<GroundStation, Long> {
	boolean existsByNameIgnoreCase(String name);
}
