$Simulation = $true

$ErrorActionPreference = "Stop"

# Configuration
$DockerHost = "tcp://127.0.0.1:23750"
$Container = "condast-karaf"
$MasterRepository = "mvn:com.condast/com.condast.karaf.master/1.0.0-SNAPSHOT/xml/features"
$MasterFeature = "com.condast.master.features/1.0.0"

$env:DOCKER_HOST = $DockerHost

# Execute a Karaf command
function Invoke-Karaf {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Command
    )

    Write-Host "KARAF: $Command" -ForegroundColor Cyan

    $Command | docker exec -i $Container /opt/apache-karaf/bin/client -b
    if ($LASTEXITCODE -ne 0) {
        throw "Karaf command failed: $Command"
    }
}

function Update-KarafFeature {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Feature
    )

    Write-Host "Updating feature: $Feature" -ForegroundColor Yellow

    if ($Simulation) {
        Invoke-Karaf "feature:install -t $Feature"
    }
    else {
        Invoke-Karaf "feature:install $Feature"
    }
}

# Main
Write-Host "Condast Karaf Refresh" -ForegroundColor Green

# Add master feature repository
Write-Host "Adding master feature repository..." -ForegroundColor Yellow
Invoke-Karaf "feature:repo-add $MasterRepository"

# Refresh feature repositories
Write-Host "Refreshing feature repositories..." -ForegroundColor Yellow
Invoke-Karaf "feature:repo-refresh"

# Clear the log
Write-Host "Clearing Karaf log..." -ForegroundColor Yellow
Invoke-Karaf "log:clear"

# Install master feature
Write-Host "Installing master feature..." -ForegroundColor Yellow
Invoke-Karaf "feature:install $MasterFeature"

Write-Host "Completed successfully" -ForegroundColor Green

# Show installed bundles
Invoke-Karaf "bundle:list -s"
