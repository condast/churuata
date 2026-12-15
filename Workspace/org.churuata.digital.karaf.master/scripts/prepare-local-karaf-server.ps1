
[CmdletBinding(SupportsShouldProcess = $true)]
param(
    [Parameter(Mandatory = $true)]
    [string]$KarafHome,
    
    [Parameter(Mandatory = $true)]
    [string]$FeatureRepository,

    [Parameter(Mandatory = $true)]
    [string]$FeatureName
)

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

# Standard features from our clean Karaf baseline.
# The Waterdiertjes master feature is installed later.
$bootFeatures = @(
    'feature', 'shell', 'deployer', 'bundle',
    'config', 'diagnostic', 'instance', 'jaas',
    'log', 'package', 'service', 'system',
    'kar', 'ssh', 'management', 'eventadmin',
    'wrap', $FeatureName
)

# -------------------------------------------------------
# 1. Validate local Karaf installation
# -------------------------------------------------------

$homePath = (Resolve-Path -LiteralPath $KarafHome).ProviderPath

$karafExecutable = Join-Path $homePath 'bin/karaf.bat'
$featuresFile = Join-Path $homePath 'etc/org.apache.karaf.features.cfg'
$dataDirectory = Join-Path $homePath 'data'
$deployDirectory = Join-Path $homePath 'deploy'

if (-not (Test-Path -LiteralPath $karafExecutable -PathType Leaf)) {
    throw "Not a valid Windows Karaf installation: $homePath"
}

if (-not (Test-Path -LiteralPath $featuresFile -PathType Leaf)) {
    throw "Karaf features configuration not found."
}

# -------------------------------------------------------
# 2. Verify Karaf is stopped
# -------------------------------------------------------

$running = @(
    Get-CimInstance Win32_Process `
        -Filter "Name='java.exe' OR Name='javaw.exe'" |
        Where-Object {
            $_.CommandLine -and
            $_.CommandLine.IndexOf(
                $homePath,
                [System.StringComparison]::OrdinalIgnoreCase
            ) -ge 0
        }
)

if ($running.Count -gt 0) {
    throw "Karaf appears to be running. Stop it before preparing the server."
}

# -------------------------------------------------------
# 3. Check for automatic file deployments
# -------------------------------------------------------

if (Test-Path -LiteralPath $deployDirectory) {
    $deployments = @(
        Get-ChildItem -LiteralPath $deployDirectory -File |
            Where-Object {
                $_.Extension -in @('.jar', '.kar', '.xml')
            }
    )

    if ($deployments.Count -gt 0) {
        throw "Karaf deploy directory contains deployable files. Remove or relocate them first."
    }
}

# -------------------------------------------------------
# 4. Replace featuresBoot, preserve repositories
# -------------------------------------------------------

$lines = [System.IO.File]::ReadAllLines($featuresFile)
$output = [System.Collections.Generic.List[string]]::new()

$continuation = $false
$found = 0

foreach ($line in $lines) {
    if ($continuation) {
        $continuation = $line.TrimEnd().EndsWith('\')
        continue
    }

    if ($line -match '^\s*featuresBoot\s*[:=]') {
        $found++
        $continuation = $line.TrimEnd().EndsWith('\')

        $output.Add(
            "featuresBoot = $($bootFeatures -join ',')"
        )
    }
    else {
        $output.Add($line)
    }
}

# Preserve existing repositories and append our master repository.
$repoIndex = -1

for ($i = 0; $i -lt $output.Count; $i++) {
    if ($output[$i] -match '^\s*featuresRepositories\s*[:=]') {
        $repoIndex = $i
        break
    }
}

if ($repoIndex -lt 0) {
    throw 'featuresRepositories property not found.'
}

$lastIndex = $repoIndex

while ($output[$lastIndex].TrimEnd().EndsWith('\')) {
    $lastIndex++
    if ($lastIndex -ge $output.Count) {
        throw 'Invalid featuresRepositories continuation.'
    }
}

if (-not (($output -join "`n").Contains($FeatureRepository))) {
    $lastLine = $output[$lastIndex].TrimEnd()
    $separator = if ($lastLine.EndsWith(',')) { ' ' } else { ', ' }
    $output[$lastIndex] = $lastLine + $separator + $FeatureRepository
}

if ($found -ne 1) {
    throw "Expected one featuresBoot property; found $found."
}

# -------------------------------------------------------
# 5. Prepare clean local runtime
# -------------------------------------------------------

if ($PSCmdlet.ShouldProcess(
    $homePath,
    'Reset Karaf data and configure boot features'
)) {
    $backupFile = "$featuresFile.original"

    if (-not (Test-Path -LiteralPath $backupFile)) {
        Copy-Item -LiteralPath $featuresFile -Destination $backupFile
    }

    $encoding = [System.Text.UTF8Encoding]::new($false)

    [System.IO.File]::WriteAllLines(
        $featuresFile,
        $output,
        $encoding
    )

    if (Test-Path -LiteralPath $dataDirectory) {
        Remove-Item -LiteralPath $dataDirectory `
            -Recurse -Force
    }

    Write-Host "Local Karaf prepared for Waterdiertjes."
    Write-Host "Existing feature repositories preserved."
    Write-Host "Previous runtime state cleared."
}