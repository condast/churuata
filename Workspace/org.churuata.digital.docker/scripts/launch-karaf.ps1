param(
    [string]$KarafHome = "E:\apache-karaf-4.4.12",
    [int]$KarafPort = 8101
)

$ErrorActionPreference = "Stop"

$start = Join-Path $KarafHome "bin\karaf.bat"
$client = Join-Path $KarafHome "bin\client.bat"

if (!(Test-Path $client) -or !(Test-Path $start)) {
    throw "Invalid Karaf installation: $KarafHome"
}

# Check whether Karaf is already running
$running = Test-NetConnection `
    -ComputerName "127.0.0.1" `
    -Port $KarafPort `
    -InformationLevel Quiet `
    -WarningAction SilentlyContinue

if (!$running) {
    Write-Host "Starting local Karaf console..."

    Start-Process -FilePath "cmd.exe" `
        -ArgumentList "/k", "karaf.bat" `
        -WorkingDirectory "$KarafHome\bin" `
        -WindowStyle Normal
} else {
    Write-Host "Local Karaf is already running."
}

function Invoke-Karaf {
    param([string]$Command)

    Write-Host "Executing: $Command"

    & $client -h 127.0.0.1 -a $KarafPort `
        -r 30 -d 2 $Command

    if ($LASTEXITCODE -ne 0) {
        throw "Karaf command failed: $Command"
    }
}

# Refresh the feature repositories
Invoke-Karaf "feature:repo-refresh"

Write-Host "Local Karaf is ready." -ForegroundColor Green

Start-Process -FilePath "wt.exe" `
    -ArgumentList "-w new new-tab --title Karaf -d `"$KarafHome\bin`" cmd.exe /k client.bat -u karaf"
    
exit 0