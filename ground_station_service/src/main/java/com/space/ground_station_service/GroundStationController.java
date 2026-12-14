package com.space.ground_station_service;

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
@RequestMapping("/api/stations")
@CrossOrigin
public class GroundStationController {
	private final GroundStationRepository repository;

	public GroundStationController(GroundStationRepository repository) {
		this.repository = repository;
	}

	@PostMapping
	public ResponseEntity<GroundStation> register(@Valid @RequestBody GroundStationRequest request) {
		if (repository.existsByNameIgnoreCase(request.name().trim())) {
			throw new DuplicateEntityException("A ground station with this name already exists");
		}
		GroundStation station = repository.save(new GroundStation(
				request.name(), request.location(), request.channelCapacity(), request.status()));
		return ResponseEntity.created(URI.create("/api/stations/" + station.getId())).body(station);
	}

	@GetMapping
	public List<GroundStation> list() {
		return repository.findAll();
	}

	@GetMapping("/{id}")
	public ResponseEntity<GroundStation> get(@PathVariable Long id) {
		return repository.findById(id)
				.map(ResponseEntity::ok)
				.orElse(ResponseEntity.notFound().build());
	}
}
