# -------------------------------------------------------
# This script reads the credentials from the central file
# and distributes them over karaf and mariadb.
#
# It is the first step of an installation
# -------------------------------------------------------
param(
    [string]$CredentialsFile = (
        Join-Path $HOME '.condast/config/credentials.xml'
    ),
    [string]$KarafAdminId = 'karaf',
    [string]$MariaDbAdminId = 'mariadb1'
)

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

# -------------------------------------------------------
# 1. Load credentials XML
# -------------------------------------------------------

if (-not (Test-Path -LiteralPath $CredentialsFile -PathType Leaf)) {
    throw "Credentials file not found: $CredentialsFile"
}

$xmlSettings = [System.Xml.XmlReaderSettings]::new()
$xmlSettings.DtdProcessing = [System.Xml.DtdProcessing]::Prohibit
$xmlSettings.XmlResolver = $null

$xml = [System.Xml.XmlDocument]::new()
$xml.XmlResolver = $null

$resolvedFile = (Resolve-Path -LiteralPath $CredentialsFile).ProviderPath
$reader = [System.Xml.XmlReader]::Create($resolvedFile, $xmlSettings)

try {
    $xml.Load($reader)
}
finally {
    $reader.Dispose()
}

# -------------------------------------------------------
# 2. Credential lookup functions
# -------------------------------------------------------

function Get-UnitName {
    param(
        [System.Xml.XmlDocument]$Document,
        [string]$Section,
        [string]$Id,
        [string]$Type
    )

    $records = @(
        $Document.SelectNodes("/configuration/$Section/unit-name") |
            Where-Object {
                $_.GetAttribute('id') -ceq $Id -and
                $_.GetAttribute('type') -ceq $Type
            }
    )

    if ($records.Count -ne 1) {
        throw "Expected one credentials entry in '$Section' with id '$Id' and type '$Type'; found $($records.Count)."
    }

    return $records[0]
}

function Get-Field {
    param(
        [System.Xml.XmlElement]$Record,
        [string]$FieldName
    )

    $field = $Record.SelectSingleNode("./$FieldName")

    if ($null -eq $field -or
        [string]::IsNullOrWhiteSpace($field.InnerText)) {
        throw "Missing or empty credential field: $FieldName"
    }

    return $field.InnerText
}

# -------------------------------------------------------
# 3. Read administrator credentials
# -------------------------------------------------------

$karafRecord = Get-UnitName `
    $xml 'application' $KarafAdminId 'system'

$mariaDbRecord = Get-UnitName `
    $xml 'databases' $MariaDbAdminId 'database-admin'

$karafUser = Get-Field $karafRecord 'user-name'
$karafPassword = Get-Field $karafRecord 'password'

$mariaDbUser = Get-Field $mariaDbRecord 'user-name'
$mariaDbPassword = Get-Field $mariaDbRecord 'password'

# -------------------------------------------------------
# 4. Validate credentials
# -------------------------------------------------------

if ($mariaDbUser -cne 'root') {
    throw "MariaDB administrator '$MariaDbAdminId' must have user-name 'root'."
}

if ($karafUser -cnotmatch '^[A-Za-z0-9._-]+$') {
    throw 'Invalid Karaf user-name.'
}

if ($mariaDbPassword -match '[\x00\r\n]') {
    throw 'MariaDB password contains an unsupported control character.'
}

# Karaf users.properties uses commas to separate
# passwords from roles.
if ($karafPassword -match '[\x00\r\n,\\]' -or
    $karafPassword -match '^\s|\s$') {
    throw 'Karaf password contains an unsupported character.'
}

# -------------------------------------------------------
# 5. Determine output directories
# -------------------------------------------------------

$mariaDbDir = Join-Path $PSScriptRoot '../docker/mariadb'
$karafDir = Join-Path $PSScriptRoot '../docker/karaf'

foreach ($directory in @($mariaDbDir, $karafDir)) {
    if (-not (Test-Path -LiteralPath $directory -PathType Container)) {
        throw "Missing deployment directory: $directory"
    }
}

# -------------------------------------------------------
# 6. Generate MariaDB .env
# -------------------------------------------------------

$escapedMariaDbPassword = $mariaDbPassword.Replace("'", "\'")

$envContent =
    "MARIADB_ROOT_PASSWORD='$escapedMariaDbPassword'`n"

$envPath = Join-Path $mariaDbDir '.env'

# -------------------------------------------------------
# 7. Generate Karaf users.properties
# -------------------------------------------------------

$usersContent =
    "$karafUser=$karafPassword,admin,manager,viewer,systembundles,ssh`n"

$usersPath = Join-Path $karafDir 'users.properties'

# -------------------------------------------------------
# 8. Write both files
# -------------------------------------------------------

$utf8NoBom = [System.Text.UTF8Encoding]::new($false)

[System.IO.File]::WriteAllText(
    $envPath,
    $envContent,
    $utf8NoBom
)

[System.IO.File]::WriteAllText(
    $usersPath,
    $usersContent,
    $utf8NoBom
)

Write-Host 'Generated docker/mariadb/.env and docker/karaf/users.properties.'
Write-Host 'Passwords were not displayed. Protect both files and keep them out of Git.'