package com.space.satellite_service;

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
@RequestMapping("/api/satellites")
@CrossOrigin
public class SatelliteController {
	private final SatelliteRepository repository;

	public SatelliteController(SatelliteRepository repository) {
		this.repository = repository;
	}

	@PostMapping
	public ResponseEntity<Satellite> register(@Valid @RequestBody SatelliteRequest request) {
		if (repository.existsByNameIgnoreCase(request.name().trim())) {
			throw new DuplicateEntityException("A satellite with this name already exists");
		}
		Satellite satellite = repository.save(new Satellite(
				request.name(), request.type(), request.priority(), request.status()));
		return ResponseEntity.created(URI.create("/api/satellites/" + satellite.getId())).body(satellite);
	}

	@GetMapping
	public List<Satellite> list() {
		return repository.findAll();
	}

	@GetMapping("/{id}")
	public ResponseEntity<Satellite> get(@PathVariable Long id) {
		return repository.findById(id)
				.map(ResponseEntity::ok)
				.orElse(ResponseEntity.notFound().build());
	}
}
