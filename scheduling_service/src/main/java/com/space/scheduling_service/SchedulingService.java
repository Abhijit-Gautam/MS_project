package com.space.scheduling_service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Service
public class SchedulingService {
	private final BookingRepository repository;
	private final RestClient restClient;
	private final ApplicationEventPublisher eventPublisher;
	private final String satelliteServiceUrl;
	private final String stationServiceUrl;

	public SchedulingService(
			BookingRepository repository,
			RestClient restClient,
			ApplicationEventPublisher eventPublisher,
			@Value("${satellite.service.url}") String satelliteServiceUrl,
			@Value("${ground-station.service.url}") String stationServiceUrl) {
		this.repository = repository;
		this.restClient = restClient;
		this.eventPublisher = eventPublisher;
		this.satelliteServiceUrl = satelliteServiceUrl;
		this.stationServiceUrl = stationServiceUrl;
	}

	@Transactional
	public Booking createBooking(BookingRequest request) {
		if (!request.endTime().isAfter(request.startTime())) {
			throw new IllegalArgumentException("endTime must be after startTime");
		}

		SatelliteDetails satellite = fetchSatellite(request.satelliteId());
		StationDetails station = fetchStation(request.stationId());

		if (!"ACTIVE".equalsIgnoreCase(satellite.status())) {
			throw new IllegalArgumentException("Satellite is not active");
		}
		if (!"ACTIVE".equalsIgnoreCase(station.status())) {
			throw new IllegalArgumentException("Ground station is not active");
		}

		LocalDateTime start = request.startTime();
		LocalDateTime end = request.endTime();
		Duration duration = Duration.between(start, end);

		if (canAccept(request.stationId(), request.satelliteId(), satellite.priority(),
				start, end, station.channelCapacity())) {
			displaceLowerPriorityBookings(request.stationId(), start, end, satellite.priority());
			Booking saved = repository.save(new Booking(
					request.satelliteId(), request.stationId(), start, end,
					satellite.priority(), BookingStatus.CONFIRMED,
					"Booking confirmed"));
			publishEvent("BOOKING_CONFIRMED", saved);
			return saved;
		}

		LocalDateTime alternativeStart = start.plusMinutes(30);
		for (int i = 0; i < 96; i++) {
			LocalDateTime alternativeEnd = alternativeStart.plus(duration);
			if (canAccept(request.stationId(), request.satelliteId(), satellite.priority(),
					alternativeStart, alternativeEnd, station.channelCapacity())) {
				displaceLowerPriorityBookings(request.stationId(), alternativeStart,
						alternativeEnd, satellite.priority());
				Booking saved = repository.save(new Booking(
						request.satelliteId(), request.stationId(), alternativeStart, alternativeEnd,
						satellite.priority(), BookingStatus.ALTERNATIVE_ASSIGNED,
						"Requested slot conflicted; an alternative slot was assigned"));
				publishEvent("ALTERNATIVE_ASSIGNED", saved);
				return saved;
			}
			alternativeStart = alternativeStart.plusMinutes(30);
		}

		Booking saved = repository.save(new Booking(
				request.satelliteId(), request.stationId(), start, end,
				satellite.priority(), BookingStatus.REJECTED,
				"No available slot could be found"));
		publishEvent("BOOKING_REJECTED", saved);
		return saved;
	}

	public List<Booking> listBookings() {
		return repository.findAll();
	}

	public Booking getBooking(Long id) {
		return repository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + id));
	}

	private boolean canAccept(Long stationId, Long satelliteId, int priority,
			LocalDateTime start, LocalDateTime end, int channelCapacity) {
		if (!repository.findSatelliteOverlaps(satelliteId, start, end).isEmpty()) {
			return false;
		}

		List<Booking> stationOverlaps = repository.findStationOverlaps(stationId, start, end);
		if (stationOverlaps.size() < channelCapacity) {
			return true;
		}
		return stationOverlaps.stream().allMatch(booking -> priority > booking.getSatellitePriority());
	}

	private void displaceLowerPriorityBookings(Long stationId, LocalDateTime start,
			LocalDateTime end, int incomingPriority) {
		List<Booking> overlaps = repository.findStationOverlaps(stationId, start, end);
		for (Booking booking : overlaps) {
			if (incomingPriority > booking.getSatellitePriority()) {
				booking.setStatus(BookingStatus.REJECTED);
				booking.setMessage("Displaced by a higher-priority satellite booking");
				Booking displaced = repository.save(booking);
				publishEvent("BOOKING_DISPLACED", displaced);
			}
		}
	}

	private void publishEvent(String eventType, Booking booking) {
		eventPublisher.publishEvent(new BookingEvent(
				UUID.randomUUID().toString(),
				eventType,
				booking.getId(),
				booking.getSatelliteId(),
				booking.getStationId(),
				booking.getStartTime(),
				booking.getEndTime(),
				booking.getSatellitePriority(),
				booking.getMessage(),
				LocalDateTime.now()));
	}

	private SatelliteDetails fetchSatellite(Long id) {
		try {
			return restClient.get()
					.uri(satelliteServiceUrl + "/api/satellites/" + id)
					.retrieve()
					.body(SatelliteDetails.class);
		} catch (RestClientResponseException ex) {
			if (ex.getStatusCode().value() == 404) {
				throw new ResourceNotFoundException("Satellite not found: " + id);
			}
			throw new IllegalStateException("Satellite service is unavailable", ex);
		} catch (RestClientException ex) {
			throw new IllegalStateException("Satellite service is unavailable", ex);
		}
	}

	private StationDetails fetchStation(Long id) {
		try {
			return restClient.get()
					.uri(stationServiceUrl + "/api/stations/" + id)
					.retrieve()
					.body(StationDetails.class);
		} catch (RestClientResponseException ex) {
			if (ex.getStatusCode().value() == 404) {
				throw new ResourceNotFoundException("Ground station not found: " + id);
			}
			throw new IllegalStateException("Ground station service is unavailable", ex);
		} catch (RestClientException ex) {
			throw new IllegalStateException("Ground station service is unavailable", ex);
		}
	}
}
