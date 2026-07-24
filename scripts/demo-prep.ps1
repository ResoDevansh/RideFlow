# Demo prep: clean state and health-check before recording the RideFlow demo.
# Usage: .\scripts\demo-prep.ps1 [-BaseUrl http://localhost:8080]

param(
    [string]$BaseUrl = "http://localhost:8080"
)

$ErrorActionPreference = "Continue"

Write-Host "=== RideFlow demo prep ===" -ForegroundColor Cyan

# 1) Clear stale available drivers so matching starts clean (matching uses Redis GEO).
Write-Host "`n[1] Reset Redis driver geo index"
try {
    docker exec rideflow-redis redis-cli DEL drivers:geo:available | Out-Null
    Write-Host "  Cleared drivers:geo:available" -ForegroundColor Green
} catch {
    Write-Host "  Warning: could not clear Redis (is the stack up?): $_" -ForegroundColor Yellow
}

# 2) Gateway health.
Write-Host "`n[2] Gateway health"
try {
    $h = Invoke-RestMethod "$BaseUrl/actuator/health"
    if ($h.status -eq "UP") { Write-Host "  Gateway UP" -ForegroundColor Green }
    else { Write-Host "  Gateway status: $($h.status)" -ForegroundColor Yellow }
} catch {
    Write-Host "  Gateway not reachable at $BaseUrl - start the Docker stack first." -ForegroundColor Red
}

# 3) Web UI reachability.
Write-Host "`n[3] Web UI (http://localhost:5173)"
try {
    $null = Invoke-WebRequest "http://localhost:5173" -UseBasicParsing -TimeoutSec 5
    Write-Host "  Web UI reachable" -ForegroundColor Green
} catch {
    Write-Host "  Web UI not reachable - run 'npm run dev' in .\web" -ForegroundColor Yellow
}

Write-Host "`nReady to record. Open two windows (one Incognito):" -ForegroundColor Cyan
Write-Host "  Rider / Driver : http://localhost:5173"
Write-Host "  Swagger UI     : $BaseUrl/swagger-ui.html"
Write-Host "  Jaeger         : http://localhost:16686"
Write-Host "`nFollow the shot list in docs/DEMO.md."
