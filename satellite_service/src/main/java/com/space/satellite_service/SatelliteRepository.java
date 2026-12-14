package com.space.satellite_service;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SatelliteRepository extends JpaRepository<Satellite, Long> {
	boolean existsByNameIgnoreCase(String name);
}
