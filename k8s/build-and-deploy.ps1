$ErrorActionPreference = "Stop"

$root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
Set-Location $root

$envFile = Join-Path $root ".env"
if (-not (Test-Path $envFile)) {
    Write-Error "Missing .env file at $envFile. Copy .env.example to .env and configure your secrets."
}

Write-Host "1. Building Docker images and loading into Minikube..." -ForegroundColor Cyan

$images = @(
    @{ Name = "satellite-service:latest"; Dir = "satellite_service" },
    @{ Name = "ground-station-service:latest"; Dir = "ground_station_service" },
    @{ Name = "scheduling-service:latest"; Dir = "scheduling_service" },
    @{ Name = "notification-service:latest"; Dir = "notification_service" },
    @{ Name = "api-gateway:latest"; Dir = "api_gateway" },
    @{ Name = "satellite-frontend:latest"; Dir = "frontend" }
)

foreach ($img in $images) {
    Write-Host "   Building $($img.Name) from $($img.Dir)..." -ForegroundColor Cyan
    docker build -t $img.Name $img.Dir
    if ($LASTEXITCODE -ne 0) { throw "docker build failed for $($img.Name)" }

    Write-Host "   Loading $($img.Name) into Minikube..." -ForegroundColor Cyan
    minikube image load $img.Name
    if ($LASTEXITCODE -ne 0) { throw "minikube image load failed for $($img.Name)" }
}

Write-Host "3. Applying Kubernetes manifests and secrets from .env..." -ForegroundColor Cyan
kubectl apply -f k8s/00-namespace-config.yaml
kubectl create secret generic platform-secrets `
    -n satellite-scheduler `
    --from-env-file="$envFile" `
    --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f k8s/01-databases.yaml
kubectl apply -f k8s/02-rabbitmq.yaml
kubectl apply -f k8s/03-backend-services.yaml
kubectl apply -f k8s/04-gateway-frontend.yaml

Write-Host "4. Waiting for all deployments to become ready..." -ForegroundColor Cyan
kubectl rollout status deployment --all -n satellite-scheduler --timeout=300s

Write-Host ""
Write-Host "All services deployed in Minikube!" -ForegroundColor Green
Write-Host "Run these commands to open/get URLs:" -ForegroundColor Yellow
Write-Host "  minikube service frontend -n satellite-scheduler --url"
Write-Host "  minikube service api-gateway -n satellite-scheduler --url"
