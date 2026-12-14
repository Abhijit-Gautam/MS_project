# Satellite Ground Station Scheduling Platform

Three Spring Boot microservices use separate MySQL databases:

| Service | Port | Database | API |
|---|---:|---|---|
| Satellite | 8081 | satellite_db | `/api/satellites` |
| Ground station | 8082 | ground_station_db | `/api/stations` |
| Scheduling | 8083 | scheduling_db | `/api/bookings` |

## Run

Start MySQL, then run each service from its folder:

```powershell
.\mvnw.cmd spring-boot:run
```

Run the Maven tests with:

```powershell
.\mvnw.cmd test
```

## API examples

Register a satellite:

```json
POST http://localhost:8081/api/satellites
{
  "name": "LEO-1",
  "type": "Earth Observation",
  "priority": 5,
  "status": "ACTIVE"
}
```

Register a ground station:

```json
POST http://localhost:8082/api/stations
{
  "name": "Bangalore Ground Station",
  "location": "Bengaluru",
  "channelCapacity": 1,
  "status": "ACTIVE"
}
```

Submit a booking:

```json
POST http://localhost:8083/api/bookings
{
  "satelliteId": 1,
  "stationId": 1,
  "startTime": "2026-12-02T10:00:00",
  "endTime": "2026-12-02T11:00:00"
}
```

The scheduling service confirms the requested slot when available. It assigns the next
30-minute slot when there is a conflict and no suitable slot exists in 48 hours, it
returns `REJECTED`. A higher-priority booking can displace a lower-priority booking
at a station with available priority capacity.
