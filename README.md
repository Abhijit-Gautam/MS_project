# Satellite Ground Station Scheduling Platform

Microservices platform for scheduling satellite passes at ground stations, deployed on Minikube (Kubernetes) with isolated MySQL 8 databases, RabbitMQ eventing, JWT authentication at the API Gateway, and a React frontend.

## Architecture

```mermaid
flowchart LR
    user([User]) --> frontend["React Frontend<br/>Nginx"]
    frontend -->|"/api/*"| gateway["API Gateway<br/>JWT auth :8080"]

    gateway -->|"/api/satellites"| satellite["Satellite Service :8081"]
    gateway -->|"/api/stations"| station["Ground Station Service :8082"]
    gateway -->|"/api/bookings"| scheduling["Scheduling Service :8083"]
    gateway -->|"/api/notifications"| notification["Notification Service :8084"]

    satellite --> satelliteDb[("satellite_db<br/>MySQL 8")]
    station --> stationDb[("ground_station_db<br/>MySQL 8")]
    scheduling --> schedulingDb[("scheduling_db<br/>MySQL 8")]
    notification --> notificationDb[("notification_db<br/>MySQL 8")]

    scheduling -->|"REST: validate satellite"| satellite
    scheduling -->|"REST: validate station"| station
    scheduling -.->|"Booking events"| rabbitmq[["RabbitMQ"]]
    rabbitmq -.->|"Consumes booking events"| notification
```

| Component | Port | Database / Backing | Purpose |
|---|---:|---|---|
| API Gateway (`api_gateway`) | 8080 | — | Public entry point, JWT auth (`/api/auth/login`), routing |
| Satellite Service (`satellite_service`) | 8081 | `satellite_db` | Satellite registry and priority metadata (`/api/satellites`) |
| Ground Station Service (`ground_station_service`) | 8082 | `ground_station_db` | Ground station registry and channel capacity (`/api/stations`) |
| Scheduling Service (`scheduling_service`) | 8083 | `scheduling_db` | Booking validation, conflict resolution, priority preemption (`/api/bookings`) |
| Notification Service (`notification_service`) | 8084 | `notification_db` | Consumes RabbitMQ booking events and stores alerts (`/api/notifications`) |
| Frontend (`frontend`) | 80 | — | React UI proxying `/api/*` to the API Gateway |
| RabbitMQ | 5672 | — | Async event broker (`BOOKING_CONFIRMED`, `BOOKING_DISPLACED`) |

## Configuration

Copy `.env.example` to `.env` at the project root and set your passwords/secrets:

```powershell
Copy-Item .env.example .env
```

`k8s/build-and-deploy.ps1` loads `.env` into the `platform-secrets` Kubernetes Secret, and `run-services.ps1` loads `.env` for local runs.

## Deploy to Minikube

```powershell
minikube start --driver=docker --cpus=4 --memory=5120
.\k8s\build-and-deploy.ps1
```

Get the service URLs:

```powershell
minikube service api-gateway -n satellite-scheduler --url
minikube service frontend -n satellite-scheduler
```

See [demo.md](demo.md) for the full verification runbook and [script.md](script.md) for the demo video narration guide.

## Tests

Run Maven tests inside any service directory:

```powershell
.\mvnw.cmd test
```
