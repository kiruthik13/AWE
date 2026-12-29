# Starts the AWE Java Spring Boot 3.4 Modular Monolith API on http://localhost:5000
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$jar = Join-Path $root 'src\awe-api\target\awe-api-3.1.0-exec.jar'

if (-not (Test-Path $jar)) {
    Write-Host "Building AWE Multi-Module Maven Project..." -ForegroundColor Cyan
    Push-Location $root
    & (Join-Path (Split-Path -Parent $root) 'tools\apache-maven-3.9.9\bin\mvn.cmd') -DskipTests clean package
    Pop-Location
}

Write-Host "Starting AWE Java Spring Boot API on http://localhost:5000 ..." -ForegroundColor Green
Write-Host "Swagger UI: http://localhost:5000/swagger-ui.html" -ForegroundColor DarkGray
& "$env:JAVA_HOME\bin\java.exe" -jar $jar
