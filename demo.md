# Minikube Deployment & Demo Runbook

This guide verifies all 5 microservice checklist items on Minikube.

---

## 0. Required Downloads (One-Time Setup)

Install the following on Windows if not already present:

```powershell
winget install Docker.DockerDesktop
winget install Kubernetes.minikube
winget install Kubernetes.kubectl
```

Start **Docker Desktop** (WSL 2 enabled, >= 4–6 GB RAM), then start Minikube:

```powershell
minikube start --driver=docker --cpus=4 --memory=5120
```

---

## 1. Build & Deploy to Minikube (Checklist #1)

Ensure `.env` exists at the project root (copy `.env.example` to `.env` if needed; `build-and-deploy.ps1` loads database and service secrets from `.env` into Kubernetes `platform-secrets`).

From the project root:

```powershell
.\k8s\build-and-deploy.ps1
```

Confirm all pods are `Running` (`1/1`):

```powershell
kubectl get pods -n satellite-scheduler
```

Expose/fetch the Gateway and Frontend URLs:

```powershell
# In one terminal, keep tunnel/URL open for the API Gateway:
minikube service api-gateway -n satellite-scheduler --url

# In another terminal, open the React Frontend:
minikube service frontend -n satellite-scheduler
```

Set `$GW` in PowerShell to the printed gateway URL (e.g. `http://127.0.0.1:xxxxx`):

```powershell
$GW = "<gateway-url-from-above>"
```

---

## 2. Verify Isolated Database per Service (Checklist #2)

Each microservice owns a dedicated MySQL 8 pod + PVC (`satellite-db`, `ground-station-db`, `scheduling-db`, `notification-db`):

```powershell
kubectl get deployments -n satellite-scheduler
```

You can inspect each service's isolated database independently:

```powershell
kubectl exec -n satellite-scheduler deploy/satellite-db -- sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -e "SHOW TABLES;" satellite_db'
kubectl exec -n satellite-scheduler deploy/ground-station-db -- sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -e "SHOW TABLES;" ground_station_db'
kubectl exec -n satellite-scheduler deploy/scheduling-db -- sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -e "SHOW TABLES;" scheduling_db'
kubectl exec -n satellite-scheduler deploy/notification-db -- sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -e "SHOW TABLES;" notification_db'
```

---

## 3. Verify Authentication Checked at the Gateway (Checklist #5)

1. Call a protected route **without** a JWT → must return **`401 Unauthorized`**:
   ```powershell
   Invoke-WebRequest "$GW/api/satellites" -SkipHttpErrorCheck | Select-Object StatusCode, Content
   ```
2. Authenticate at the Gateway (`POST /api/auth/login`) to obtain a Bearer JWT:
   ```powershell
   $login = Invoke-RestMethod -Method Post -Uri "$GW/api/auth/login" `
     -ContentType "application/json" `
     -Body '{"username":"operator","password":"operator123"}'
   $headers = @{ Authorization = "Bearer $($login.token)" }
   ```
3. Retry with the Bearer JWT → returns **`200 OK`**:
   ```powershell
   Invoke-RestMethod -Uri "$GW/api/satellites" -Headers $headers
   ```
4. Note that `satellite-service`, `ground-station-service`, `scheduling-service`, and `notification-service` are all `ClusterIP`-only and cannot be reached directly from outside Minikube.

---

## 4. Verify Synchronous Call + Asynchronous Event (Checklist #3)

1. Register two satellites and one ground station:
   ```powershell
   Invoke-RestMethod -Method Post -Uri "$GW/api/satellites" -Headers $headers -ContentType "application/json" `
     -Body '{"name":"LEO-1","type":"Earth Observation","priority":5,"status":"ACTIVE"}'
   Invoke-RestMethod -Method Post -Uri "$GW/api/satellites" -Headers $headers -ContentType "application/json" `
     -Body '{"name":"GEO-2","type":"Communications","priority":8,"status":"ACTIVE"}'
   Invoke-RestMethod -Method Post -Uri "$GW/api/stations" -Headers $headers -ContentType "application/json" `
     -Body '{"name":"Bangalore Ground Station","location":"Bengaluru","channelCapacity":1,"status":"ACTIVE"}'
   ```
2. **Synchronous + Async Confirmed Booking**:
   - `scheduling-service` synchronously queries `satellite-service` and `ground-station-service` via `RestClient` before confirming, then publishes `BOOKING_CONFIRMED` asynchronously to RabbitMQ:
   ```powershell
   Invoke-RestMethod -Method Post -Uri "$GW/api/bookings" -Headers $headers -ContentType "application/json" `
     -Body '{"satelliteId":1,"stationId":1,"startTime":"2026-12-25T10:00:00","endTime":"2026-12-25T11:00:00"}'
   ```
3. **Priority Preemption + Async `BOOKING_DISPLACED` Event**:
   ```powershell
   Invoke-RestMethod -Method Post -Uri "$GW/api/bookings" -Headers $headers -ContentType "application/json" `
     -Body '{"satelliteId":2,"stationId":1,"startTime":"2026-12-25T10:15:00","endTime":"2026-12-25T10:45:00"}'
   ```
4. Check `notification-service` to verify the asynchronous RabbitMQ alerts (`BOOKING_CONFIRMED` and `HIGH` severity `BOOKING_DISPLACED`) were persisted in `notification_db`:
   ```powershell
   Invoke-RestMethod -Uri "$GW/api/notifications" -Headers $headers
   ```

---

## 5. Demo: One Service Down While Others Still Answer (Checklist #4)

### Scenario A — Async Resilience (`notification-service` down)
1. Scale `notification-service` down to `0` pods:
   ```powershell
   kubectl scale deployment/notification-service --replicas=0 -n satellite-scheduler
   ```
2. Create a new booking — **`POST /api/bookings` STILL SUCCEEDS (`201 Created`)**, and `GET /api/satellites` & `GET /api/stations` still respond `200 OK`:
   ```powershell
   Invoke-RestMethod -Method Post -Uri "$GW/api/bookings" -Headers $headers -ContentType "application/json" `
     -Body '{"satelliteId":1,"stationId":1,"startTime":"2026-12-26T14:00:00","endTime":"2026-12-26T15:00:00"}'
   ```
3. Bring `notification-service` back up and observe that the queued RabbitMQ message is immediately delivered and saved with zero data loss:
   ```powershell
   kubectl scale deployment/notification-service --replicas=1 -n satellite-scheduler
   kubectl rollout status deployment/notification-service -n satellite-scheduler
   Invoke-RestMethod -Uri "$GW/api/notifications" -Headers $headers
   ```

### Scenario B — Synchronous Partial Degradation (`satellite-service` down)
1. Scale `satellite-service` down to `0` pods:
   ```powershell
   kubectl scale deployment/satellite-service --replicas=0 -n satellite-scheduler
   ```
2. Verify **other services still answer `200 OK`** (`GET /api/stations`, `GET /api/bookings`, `GET /api/notifications`):
   ```powershell
   Invoke-RestMethod -Uri "$GW/api/stations" -Headers $headers
   Invoke-RestMethod -Uri "$GW/api/bookings" -Headers $headers
   Invoke-RestMethod -Uri "$GW/api/notifications" -Headers $headers
   ```
3. Verify `POST /api/bookings` returns a graceful **`503 Service Unavailable`** instead of crashing:
   ```powershell
   Invoke-WebRequest -Method Post -Uri "$GW/api/bookings" -Headers $headers -ContentType "application/json" `
     -Body '{"satelliteId":1,"stationId":1,"startTime":"2026-12-27T10:00:00","endTime":"2026-12-27T11:00:00"}' `
     -SkipHttpErrorCheck | Select-Object StatusCode, Content
   ```
4. Restore `satellite-service`:
   ```powershell
   kubectl scale deployment/satellite-service --replicas=1 -n satellite-scheduler
   ```
