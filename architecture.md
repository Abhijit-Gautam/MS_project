# Satellite Ground Station Scheduling — Architecture & Components

This project is a **Satellite Ground Station Scheduling** system built with **3 Spring Boot microservices** (each with its own MySQL 8 database) and a **React + TypeScript (Vite)** frontend.

---

## 1. Microservice Architecture & Patterns

- **Database-per-Service**: Each service owns an isolated MySQL schema (`satellite_db`, `ground_station_db`, `scheduling_db`) via `spring.jpa.hibernate.ddl-auto=update`.
- **Synchronous Inter-Service Communication**: `scheduling_service` uses Spring's `RestClient` (`SchedulingServiceApplication.java`) to query `satellite_service` (`http://localhost:8081`) and `ground_station_service` (`http://localhost:8082`) before creating bookings.
- **DTO / Anti-Corruption Layer**: `scheduling_service` maps remote JSON responses into local records (`SatelliteDetails`, `StationDetails` in `ExternalDtos.java`) instead of sharing entity classes across services.
- **Centralized Exception Handling (`@RestControllerAdvice`)**: Each service maps domain, validation, and downstream errors to HTTP status codes via `ApiExceptionHandler` (`409 Conflict` for duplicates, `404 Not Found`, `400 Bad Request`, `503 Service Unavailable` when a downstream service is unreachable).
- **CORS Enabled**: All 3 controllers use `@CrossOrigin` so the Vite frontend (`frontend/src/api.ts`) can call each service directly.

---

## 2. The 3 Services & Controllers

| Service | Port | DB Schema | Controller & Base Route | Endpoints |
|---|---|---|---|---|
| **Satellite Service** | `8081` | `satellite_db` | `SatelliteController` (`/api/satellites`) | `POST /` (register, rejects duplicate names case-insensitively with `409`), `GET /` (list all), `GET /{id}` (get by ID or `404`) |
| **Ground Station Service** | `8082` | `ground_station_db` | `GroundStationController` (`/api/stations`) | `POST /` (register, rejects duplicate names case-insensitively with `409`), `GET /` (list all), `GET /{id}` (get by ID or `404`) |
| **Scheduling Service** | `8083` | `scheduling_db` | `SchedulingController` (`/api/bookings`) | `POST /` (create booking via `SchedulingService`), `GET /` (list all), `GET /{id}` (get by ID or `404`) |

---

## 3. Database Schema, Models & Request DTOs

### Satellite Service (`satellite_db.satellites`)
- **Entity**: `Satellite` (`satellite_service/src/main/java/com/space/satellite_service/Satellite.java`)
  - `id` (PK, `IDENTITY`), `name` (`unique`, `not null`), `type` (`not null`), `priority` (`int`, `not null`), `status` (`not null`, defaults to `"ACTIVE"`).
- **Request DTO**: `SatelliteRequest` (`@NotBlank name`, `@NotBlank type`, `@Min(1) priority`, `status`).

### Ground Station Service (`ground_station_db.ground_stations`)
- **Entity**: `GroundStation` (`ground_station_service/src/main/java/com/space/ground_station_service/GroundStation.java`)
  - `id` (PK, `IDENTITY`), `name` (`unique`, `not null`), `location` (`not null`), `channelCapacity` (`int`, `not null`), `status` (`not null`, defaults to `"ACTIVE"`).
- **Request DTO**: `GroundStationRequest` (`@NotBlank name`, `@NotBlank location`, `@Min(1) channelCapacity`, `status`).

### Scheduling Service (`scheduling_db.bookings`)
- **Entity**: `Booking` (`scheduling_service/src/main/java/com/space/scheduling_service/Booking.java`)
  - `id` (PK, `IDENTITY`), `satelliteId` (logical FK), `stationId` (logical FK), `startTime` (`LocalDateTime`), `endTime` (`LocalDateTime`), `satellitePriority` (`int` snapshot), `status` (`EnumType.STRING`: `CONFIRMED`, `ALTERNATIVE_ASSIGNED`, `REJECTED` in `BookingStatus.java`), `message`.
- **Request DTO**: `BookingRequest` (`@NotNull satelliteId`, `@NotNull stationId`, `@NotNull @Future startTime`, `@NotNull @Future endTime`).

---

## 4. Repositories (Spring Data JPA)

- `SatelliteRepository`: Extends `JpaRepository<Satellite, Long>`; adds `existsByNameIgnoreCase(String name)`.
- `GroundStationRepository`: Extends `JpaRepository<GroundStation, Long>`; adds `existsByNameIgnoreCase(String name)`.
- `BookingRepository`: Extends `JpaRepository<Booking, Long>`; adds two custom `@Query` JPQL methods checking `CONFIRMED` bookings with time-window overlap (`startTime < :endTime and endTime > :startTime`):
  - `findStationOverlaps(stationId, startTime, endTime)`
  - `findSatelliteOverlaps(satelliteId, startTime, endTime)`

---

## 5. Scheduling Business Logic (`SchedulingService.java`)

Inside `@Transactional createBooking`:
1. **Validation**: Verifies `endTime > startTime`, fetches satellite & station via `RestClient` (`404` if missing, `503` if service down), and ensures both are `ACTIVE`.
2. **Conflict & Priority Check (`canAccept`)**:
   - Rejects the slot if the same satellite already has a `CONFIRMED` overlapping booking.
   - Allows the slot if all overlapping `CONFIRMED` bookings at the station have strictly lower priority (`priority > booking.getSatellitePriority()`).
3. **Priority Preemption (`displaceLowerPriorityBookings`)**: If accepted, any overlapping lower-priority `CONFIRMED` bookings at that station are updated to `REJECTED` (`"Displaced by a higher-priority satellite booking"`).
4. **Alternative Slot Search**: If the requested slot conflicts, it searches forward in **30-minute increments for up to 96 slots (48 hours)** and saves as `ALTERNATIVE_ASSIGNED` if one fits; otherwise saves as `REJECTED`.

---

## 6. Frontend & Scripts

- **Frontend**: React + TypeScript app in `frontend/src/App.tsx` and `frontend/src/api.ts` that calls all 3 service endpoints directly and logs API requests/responses.
- **Runner & Demo**: `run-services.ps1` starts the services; `demo.md` documents the Postman verification flow.
