# Demo Video Narration Script

Use this script alongside [demo.md](demo.md) while recording the demo video. Each section matches the corresponding step in `demo.md`.

---

## Intro (15–20 seconds)

**What to show:** Project architecture or terminal at the project root.

**What to say:**
> "Hi everyone, this is our **Satellite Ground Station Scheduling Platform**, built as a microservices architecture running on **Minikube (Kubernetes)**.
> It consists of four independent Spring Boot microservices—**Satellite**, **Ground Station**, **Scheduling**, and **Notification**—fronted by an **API Gateway** with JWT authentication, a **React** frontend, **RabbitMQ** for asynchronous messaging, and four isolated **MySQL 8** databases."

---

## 1. Build & Deploy to Minikube (Checklist #1)

**What to show:** Run `.\k8s\build-and-deploy.ps1`, then `kubectl get pods -n satellite-scheduler`, and open the `api-gateway` and `frontend` URLs.

**What to say:**
> "First, let's build and deploy the entire platform to Minikube using `build-and-deploy.ps1`.
> Notice that all sensitive credentials—like our MySQL root password, RabbitMQ password, and JWT secret—are stored in a `.env` file rather than hardcoded in scripts or manifests. The script loads `.env` into a Kubernetes Secret called `platform-secrets`, builds all six Docker images, loads them into Minikube, and applies our Kubernetes manifests.
> Checking `kubectl get pods`, we can see all pods—the four databases, RabbitMQ, the four backend services, the API Gateway, and the React frontend—are up and running."

---

## 2. Isolated Database per Service (Checklist #2)

**What to show:** Run `kubectl get deployments -n satellite-scheduler` and the `kubectl exec ... SHOW TABLES;` commands.

**What to say:**
> "Next, let's verify **database isolation**. In a true microservices architecture, services don't share a single database.
> Here, each microservice owns its own dedicated MySQL 8 pod and PersistentVolumeClaim: `satellite-db`, `ground-station-db`, `scheduling-db`, and `notification-db`.
> When we inspect each database independently, we see that each one only contains the tables belonging to its own service."

---

## 3. Authentication at the API Gateway (Checklist #5)

**What to show:**
1. `Invoke-WebRequest "$GW/api/satellites"` without a token (`401 Unauthorized`).
2. `POST /api/auth/login` to get the Bearer JWT.
3. `Invoke-RestMethod "$GW/api/satellites"` with the `Authorization: Bearer ...` header (`200 OK`).

**What to say:**
> "Now let's verify **centralized authentication at the API Gateway**.
> All four backend microservices are exposed only as `ClusterIP` services inside Kubernetes, so they cannot be reached directly from outside the cluster—every request must go through the API Gateway.
> When we call `/api/satellites` without a JWT, the gateway immediately rejects it with `401 Unauthorized`.
> Next, we authenticate at `POST /api/auth/login` to obtain a signed Bearer JWT, and retry the request with the token in the `Authorization` header. This time, the gateway validates the JWT and routes the request, returning `200 OK`."

---

## 4. Synchronous Calls + Asynchronous Events (Checklist #3)

**What to show:**
1. Register `LEO-1` (priority 5), `GEO-2` (priority 8), and `Bangalore Ground Station`.
2. Create the first booking (`LEO-1`).
3. Create the overlapping higher-priority booking (`GEO-2`).
4. Call `GET /api/notifications`.

**What to say:**
> "Let's demonstrate **both synchronous and asynchronous inter-service communication**.
> First, we register two satellites—`LEO-1` with priority 5 and `GEO-2` with priority 8—and one ground station with a channel capacity of 1.
> When we submit a booking for `LEO-1`, the **Scheduling Service** makes **synchronous** `RestClient` calls to the Satellite Service and Ground Station Service to validate the satellite, station, and capacity. Once confirmed, it publishes a `BOOKING_CONFIRMED` event **asynchronously** to **RabbitMQ**.
> Next, we submit an overlapping booking for `GEO-2`, which has a higher priority of 8. The Scheduling Service preempts the lower-priority booking and publishes a `BOOKING_DISPLACED` event to RabbitMQ.
> Checking `GET /api/notifications`, we can see that the **Notification Service** consumed both asynchronous events from RabbitMQ and persisted them in `notification_db`—including the `HIGH` severity `BOOKING_DISPLACED` alert."

---

## 5. Resilience: One Service Down While Others Still Answer (Checklist #4)

### Scenario A — Async Resilience (`notification-service` down)

**What to show:**
1. Scale `notification-service` to `0` replicas.
2. Submit a new booking (`POST /api/bookings` succeeds).
3. Scale `notification-service` back to `1`, wait for rollout, and check `GET /api/notifications`.

**What to say:**
> "Finally, let's test **fault isolation and resilience** when a service goes down.
> In Scenario A, we scale `notification-service` down to zero pods.
> Even though Notification Service is completely offline, creating a new booking still succeeds with `201 Created`, and the other services continue responding normally. That's because the booking event is safely queued in RabbitMQ.
> When we bring `notification-service` back up, it immediately consumes the queued message from RabbitMQ and saves it—zero data loss."

### Scenario B — Synchronous Partial Degradation (`satellite-service` down)

**What to show:**
1. Scale `satellite-service` to `0` replicas.
2. Call `GET /api/stations`, `GET /api/bookings`, and `GET /api/notifications` (`200 OK`).
3. Call `POST /api/bookings` (`503 Service Unavailable`).
4. Restore `satellite-service` to `1` replica.

**What to say:**
> "In Scenario B, we scale `satellite-service` down to zero pods.
> Notice that all other endpoints—`/api/stations`, `/api/bookings`, and `/api/notifications`—still answer `200 OK`.
> Meanwhile, `POST /api/bookings`, which synchronously depends on `satellite-service`, fails gracefully with `503 Service Unavailable` instead of crashing.
> Finally, we scale `satellite-service` back up to 1 pod to restore full functionality."

---

## Outro (10 seconds)

**What to say:**
> "That covers all five microservice requirements: Kubernetes deployment, isolated databases per service, synchronous and asynchronous communication, graceful degradation when a service is down, and centralized JWT authentication at the API Gateway. Thanks for watching!"
