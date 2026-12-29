# =============================================================================
# AWE Local Shutdown Script
# Stops ONLY the processes started by start-awe.ps1.
# Does NOT stop PostgreSQL or unrelated applications.
# =============================================================================
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$pidFile = Join-Path $root ".awe-pids.json"

if (-not (Test-Path $pidFile)) {
    Write-Host "No .awe-pids.json found. Nothing to stop." -ForegroundColor Yellow
    exit 0
}

$pids = Get-Content $pidFile | ConvertFrom-Json
foreach ($entry in @(@("AWE Spring Boot API", $pids.apiPid), @("frontend", $pids.webPid))) {
    $name = $entry[0]
    $id = $entry[1]
    if ($id -and (Get-Process -Id $id -ErrorAction SilentlyContinue)) {
        Stop-Process -Id $id -Force -ErrorAction SilentlyContinue
        Write-Host "[STOPPED] $name (PID $id)" -ForegroundColor Green
    } else {
        Write-Host "[SKIP] $name (PID $id not running)" -ForegroundColor DarkGray
    }
}

Remove-Item $pidFile -Force -ErrorAction SilentlyContinue
Write-Host "Done. PostgreSQL service ('postgresql-x64-18') was left untouched." -ForegroundColor Cyan
