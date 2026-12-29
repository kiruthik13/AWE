# =============================================================================
# AWE Local Development Startup Script (No Docker Required)
# Starts: AWE Java Spring Boot 3.4 API (+ scheduled awe-worker) & React frontend
# Verifies: Local PostgreSQL (127.0.0.1:5432), JDK 21, and Node.js
# =============================================================================
$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$pidFile = Join-Path $root ".awe-pids.json"
$pgBin = "C:\Program Files\PostgreSQL\18\bin"
$pgHost = "127.0.0.1"
$pgPort = 5432
$javaExe = "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot\bin\java.exe"

Write-Host "=== AWE Local Startup (Java Spring Boot 3.4 + Zero-Docker) ===" -ForegroundColor Cyan

# 1. Check required runtimes
if (-not (Test-Path $javaExe)) {
    throw "JDK 21 not found at $javaExe."
}
if (-not (Get-Command node -ErrorAction SilentlyContinue)) {
    throw "Node.js not found in PATH."
}

# 2. Check permanent local PostgreSQL
$pgReady = Join-Path $pgBin "pg_isready.exe"
if (Test-Path $pgReady) {
    & $pgReady -h $pgHost -p $pgPort | Out-Null
    if ($LASTEXITCODE -ne 0) {
        throw "PostgreSQL is not accepting connections on $pgHost`:$pgPort. Start Windows service 'postgresql-x64-18' and try again."
    }
    Write-Host "[OK] PostgreSQL accepting connections on $pgHost`:$pgPort" -ForegroundColor Green
}

# 3. Start AWE Java Spring Boot API (includes awe-worker scheduled jobs)
$jar = Join-Path $root "backend\src\awe-api\target\awe-api-3.1.0-exec.jar"
if (-not (Test-Path $jar)) {
    Write-Host "Building AWE Multi-Module Maven Project..." -ForegroundColor Cyan
    Push-Location (Join-Path $root "backend")
    $env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot"
    & (Join-Path $root "tools\apache-maven-3.9.9\bin\mvn.cmd") -DskipTests clean package
    Pop-Location
}

Write-Host "Starting AWE Spring Boot API (+ awe-worker) on http://localhost:5000 ..." -ForegroundColor Cyan
$apiProc = Start-Process -FilePath $javaExe `
    -ArgumentList "-jar", "`"$jar`"" `
    -WorkingDirectory (Join-Path $root "backend") `
    -PassThru `
    -WindowStyle Normal

# 4. Start React frontend
Write-Host "Starting Frontend on http://localhost:5173 ..." -ForegroundColor Cyan
$webProc = Start-Process -FilePath "cmd.exe" `
    -ArgumentList "/c", "npm run dev" `
    -WorkingDirectory (Join-Path $root "frontend") `
    -PassThru `
    -WindowStyle Normal

# Save only the PIDs started by this script
@{
    apiPid    = $apiProc.Id
    webPid    = $webProc.Id
    startedAt = (Get-Date).ToString("o")
} | ConvertTo-Json | Set-Content -Path $pidFile

Start-Sleep -Seconds 5

Write-Host ""
Write-Host "=== AWE Local URLs ===" -ForegroundColor Green
Write-Host "Frontend : http://localhost:5173"
Write-Host "API      : http://localhost:5000"
Write-Host "Swagger  : http://localhost:5000/swagger-ui.html"
Write-Host "Health   : http://localhost:5000/health"
Write-Host "Stop all : .\stop-awe.ps1"
Write-Host ""

Start-Process "http://localhost:5173"
