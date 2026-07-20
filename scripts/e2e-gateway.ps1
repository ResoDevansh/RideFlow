# Gateway E2E: full ride lifecycle via API Gateway (Docker stack on :8080)
# Usage: .\scripts\e2e-gateway.ps1 [-BaseUrl http://localhost:8080]

param(
    [string]$BaseUrl = "http://localhost:8080"
)

$ErrorActionPreference = "Stop"
$ts = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds()
$riderEmail = "e2e-rider$ts@test.com"
$driverEmail = "e2e-driver$ts@test.com"
$pass = "pass123"

Write-Host "=== RideFlow Gateway E2E against $BaseUrl ==="

# Clear leftover available drivers from prior runs (matching uses Redis GEO)
Write-Host "`n[0] Reset Redis driver geo index"
try {
    docker exec rideflow-redis redis-cli DEL drivers:geo:available | Out-Null
    Write-Host "  Cleared drivers:geo:available"
} catch {
    Write-Host "  Warning: could not clear Redis (continuing): $_"
}

Write-Host "`n[1] Register rider and driver"
$riderReg = Invoke-RestMethod -Method POST -Uri "$BaseUrl/api/auth/register" `
    -ContentType "application/json" `
    -Body (@{ email = $riderEmail; password = $pass; role = "RIDER" } | ConvertTo-Json)
$driverReg = Invoke-RestMethod -Method POST -Uri "$BaseUrl/api/auth/register" `
    -ContentType "application/json" `
    -Body (@{ email = $driverEmail; password = $pass; role = "DRIVER" } | ConvertTo-Json)

$riderId = $riderReg.userId
$driverId = $driverReg.userId
$riderToken = $riderReg.token
$driverToken = $driverReg.token
Write-Host "  Rider=$riderId Driver=$driverId"

Write-Host "`n[2] Driver online + GPS"
Invoke-RestMethod -Method POST -Uri "$BaseUrl/api/locations/online?driverId=$driverId" `
    -Headers @{ Authorization = "Bearer $driverToken" } | Out-Null
Invoke-RestMethod -Method POST -Uri "$BaseUrl/api/locations" `
    -Headers @{ Authorization = "Bearer $driverToken"; "Content-Type" = "application/json" } `
    -Body (@{ driverId = $driverId; latitude = 12.9720; longitude = 77.5950 } | ConvertTo-Json) | Out-Null
Start-Sleep -Seconds 2

Write-Host "`n[3] Request ride"
$trip = Invoke-RestMethod -Method POST -Uri "$BaseUrl/api/trips" `
    -Headers @{ Authorization = "Bearer $riderToken"; "Content-Type" = "application/json" } `
    -Body (@{
        riderId = $riderId
        pickupLat = 12.9716
        pickupLng = 77.5946
        dropoffLat = 12.9352
        dropoffLng = 77.6245
    } | ConvertTo-Json)
$tripId = $trip.id
Write-Host "  Trip=$tripId status=$($trip.status) fare=$($trip.fareAmount)"
if ($trip.status -ne "REQUESTED") { throw "Expected REQUESTED, got $($trip.status)" }

Write-Host "`n[4] Wait for MATCHED"
$matched = $false
for ($i = 1; $i -le 25; $i++) {
    $t = Invoke-RestMethod -Uri "$BaseUrl/api/trips/$tripId" `
        -Headers @{ Authorization = "Bearer $riderToken" }
    Write-Host "  poll $i status=$($t.status)"
    if ($t.status -eq "MATCHED") {
        $matched = $true
        Write-Host "  Matched driver=$($t.driverId)"
        if ($t.driverId -ne $driverId) {
            throw "Matched unexpected driver $($t.driverId); expected $driverId (clear Redis geo before re-run)"
        }
        break
    }
    Start-Sleep -Seconds 2
}
if (-not $matched) { throw "Trip never reached MATCHED" }

Write-Host "`n[5] Accept -> Arrive -> Start -> Complete"
Invoke-RestMethod -Method POST -Uri "$BaseUrl/api/trips/$tripId/accept?driverId=$driverId" `
    -Headers @{ Authorization = "Bearer $driverToken" } | Out-Null
Invoke-RestMethod -Method POST -Uri "$BaseUrl/api/trips/$tripId/arrive?driverId=$driverId" `
    -Headers @{ Authorization = "Bearer $driverToken" } | Out-Null
Invoke-RestMethod -Method POST -Uri "$BaseUrl/api/trips/$tripId/start?driverId=$driverId" `
    -Headers @{ Authorization = "Bearer $driverToken" } | Out-Null
$completed = Invoke-RestMethod -Method POST -Uri "$BaseUrl/api/trips/$tripId/complete?driverId=$driverId" `
    -Headers @{ Authorization = "Bearer $driverToken" }
Write-Host "  Final=$($completed.status) fare=$($completed.fareAmount)"
if ($completed.status -ne "COMPLETED") { throw "Expected COMPLETED, got $($completed.status)" }

Write-Host "`n[6] Payment"
Start-Sleep -Seconds 4
$payment = Invoke-RestMethod -Uri "$BaseUrl/api/payments/trip/$tripId" `
    -Headers @{ Authorization = "Bearer $riderToken" }
Write-Host "  Payment=$($payment.status) amount=$($payment.amount)"
if ($payment.status -ne "CAPTURED") { throw "Expected CAPTURED, got $($payment.status)" }

Write-Host "`n[7] Notifications"
$notifs = Invoke-RestMethod -Uri "$BaseUrl/api/notifications/user/$riderId" `
    -Headers @{ Authorization = "Bearer $riderToken" }
Write-Host "  Count=$($notifs.Count)"
if ($notifs.Count -lt 1) { throw "Expected at least 1 notification" }

Write-Host "`n=== E2E SUCCESS ==="
