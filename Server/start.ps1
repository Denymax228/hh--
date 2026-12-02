$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

if (-not (Test-Path ".env")) {
    Copy-Item ".env.example" ".env"
    Write-Host "Created .env from .env.example. Password login works as is. Google sign-in needs GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET."
}

function Build-Jar($project) {
    Write-Host "Building $project jar..."
    Push-Location ".\$project"
    & .\gradlew.bat bootJar --offline
    if ($LASTEXITCODE -ne 0) {
        Write-Host "Offline build failed, retrying with network..."
        & .\gradlew.bat bootJar
        if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    }
    Pop-Location
}

Build-Jar "question-service"
Build-Jar "api-gateway"

Write-Host "Starting PostgreSQL, Keycloak, Meilisearch, question-service and api-gateway..."
docker compose up --build -d
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "Waiting for Meilisearch health..."
$deadline = (Get-Date).AddMinutes(3)
$meili = $false
do {
    try {
        $health = Invoke-RestMethod -Uri "http://127.0.0.1:7700/health" -TimeoutSec 5
        if ($health.status -eq "available") {
            $meili = $true
            break
        }
    } catch {
        Start-Sleep -Seconds 3
    }
} while ((Get-Date) -lt $deadline)

if (-not $meili) {
    Write-Host "Meilisearch did not become healthy in time. Check: docker compose logs meilisearch"
    exit 1
}

Write-Host "Waiting for api-gateway health..."
$deadline = (Get-Date).AddMinutes(3)
$healthy = $false
do {
    try {
        $health = Invoke-RestMethod -Uri "http://127.0.0.1:8081/actuator/health" -TimeoutSec 5
        if ($health.status -eq "UP") {
            $healthy = $true
            break
        }
    } catch {
        Start-Sleep -Seconds 3
    }
} while ((Get-Date) -lt $deadline)

if (-not $healthy) {
    Write-Host "api-gateway did not become healthy in time. Check: docker compose logs api-gateway"
    exit 1
}

if (Get-Command python -ErrorAction SilentlyContinue) {
    Write-Host "Configuring Google sign-in..."
    python .\keycloak\configure-google.py
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
} else {
    Write-Host "Python is not installed, so Google sign-in was skipped. Password login still works."
}

try {
    $companies = Invoke-WebRequest -Uri "http://127.0.0.1:8081/api/v1/companies" -UseBasicParsing -TimeoutSec 10
    if ($companies.StatusCode -ne 200) { throw "status $($companies.StatusCode)" }
    Write-Host "api-gateway reached question-service"
    exit 0
} catch {
    Write-Host "GET /api/v1/companies through the gateway failed. Check: docker compose logs question-service"
    exit 1
}
