# Intended for Windows PowerShell 5.1 and PowerShell 7 (not runtime-tested).
# Launch from Eclipse. Uses direct SSH, like deploy.ps1; no Docker socket tunnel.
# Preview by default. Use -Apply to create missing databases/accounts and grant access.
# Existing passwords are never rotated; existing extra grants are never revoked.
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$CredentialsFile,

    [string]$SshServer = "condast@www.condast.com",

    [hashtable]$DatabaseServers = @{
        "mariadb1" = "condast-mariadb"
        # "mariadb2" = "condast-mariadb-na" # Enable after deployment.
    },

    [switch]$Apply
)

$ErrorActionPreference = 'Stop'

function Get-UnitValue {
    param($Unit, [string]$Name)
    $node = $Unit.SelectSingleNode($Name)
    if ($null -eq $node) { return '' }
    return [string]$node.InnerText
}

function Quote-ShellArgument {
    param([string]$Value)
    # POSIX single-quote escaping; no embedded double quotes are needed.
    return "'" + $Value.Replace("'", "'\''") + "'"
}

function Invoke-ContainerCommand {
    param(
        [string]$Container,
        [string[]]$Command,
        [string[]]$InputLines = @()
    )
    $arguments = @('docker', 'exec', '-i', $Container) + $Command
    $remoteCommand = ($arguments | ForEach-Object { Quote-ShellArgument $_ }) -join ' '

    # SQL/SSH diagnostics may contain credentials. Never print raw output.
    $ErrorActionPreference = 'Continue'
    $output = @($InputLines | & ssh -T $SshServer $remoteCommand 2>$null)
    $code = $LASTEXITCODE
    return [pscustomobject]@{ ExitCode = $code; Output = $output }
}

function Invoke-AdminSql {
    param([string]$Container, [string[]]$Sql)
    $command = @('sh', '-c', 'MYSQL_PWD=${MARIADB_ROOT_PASSWORD:-$MYSQL_ROOT_PASSWORD} mariadb --binary-mode --skip-reconnect --default-character-set=utf8mb4 --batch --skip-column-names -u root')
    return Invoke-ContainerCommand -Container $Container -Command $command -InputLines $Sql
}

function Test-ApplicationLogin {
    param([string]$Container, [string]$Username, [string]$Database, [string]$Password)
    # Base64 is transport encoding, not encryption. Direct SSH protects
    # transport; the password is not placed in Docker command arguments.
    $encoded = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes($Password))
    # base64 -di ignores the CR that Windows PowerShell may append to the line.
    # The only unquoted substitutions are validated identifiers and base64 data.
    $shell = 'IFS= read -r p || exit 1; MYSQL_PWD=$(printf %s $p | base64 -di) mariadb --protocol=TCP --host=127.0.0.1 --user=$1 --database=$2 --default-character-set=utf8mb4 --batch --skip-column-names --execute=''SELECT CURRENT_USER(), DATABASE();'''
    $result = Invoke-ContainerCommand -Container $Container -Command @('sh','-c',$shell,'sh',$Username,$Database) -InputLines @($encoded)
    $expected = "$Username@%`t$Database"
    return ($result.ExitCode -eq 0 -and $result.Output.Count -eq 1 -and [string]$result.Output[0] -ceq $expected)
}

if ($SshServer -notmatch '^[a-zA-Z0-9_.-]+@[a-zA-Z0-9][a-zA-Z0-9_.-]*$') {
    throw 'Invalid SSH destination. Use user@hostname.'
}
if (-not (Get-Command ssh -ErrorAction SilentlyContinue)) {
    throw 'OpenSSH client was not found.'
}
if (-not (Test-Path -LiteralPath $CredentialsFile -PathType Leaf)) {
    throw 'Credentials XML file was not found.'
}
try {
    [xml]$configuration = Get-Content -LiteralPath $CredentialsFile -Raw -Encoding UTF8
} catch {
    throw 'Could not read the credentials XML. Check the file and its XML syntax locally.'
}
$units = @($configuration.SelectNodes('/configuration/databases/unit-name[@type="database"]'))
if ($units.Count -eq 0) { throw 'No database entries found in the credentials XML.' }

# Validate the complete configuration before making any changes.
$entries = @(foreach ($unit in $units) {
    $id = $unit.GetAttribute('id')
    $server = $unit.GetAttribute('server')
    $database = Get-UnitValue $unit 'database-name'
    $connection = Get-UnitValue $unit 'connection'
    if ([string]::IsNullOrWhiteSpace($connection)) { $connection = $database }
    $username = Get-UnitValue $unit 'user'
    $password = Get-UnitValue $unit 'password'

    if ($id -notmatch '^[a-zA-Z0-9_.-]+$') { throw 'Invalid or missing database unit id.' }
    if ([string]::IsNullOrWhiteSpace($server) -or -not $DatabaseServers.ContainsKey($server)) { throw "Unknown database server for unit: $id" }
    $container = [string]$DatabaseServers[$server]
    if ($container -notmatch '^[a-zA-Z0-9][a-zA-Z0-9_.-]*$') { throw "Invalid container mapping for unit: $id" }
    # Restrict database identifiers to alphanumeric characters so GRANT does
    # not interpret underscore/percent as database-name wildcard patterns.
    if ($database -cnotmatch '^[a-zA-Z0-9]{1,64}$' -or $database -in @('mysql','sys','information_schema','performance_schema')) {
        throw "Invalid or reserved database name for unit: $id"
    }
    if ($username -cnotmatch '^[a-zA-Z0-9_]{1,64}$' -or $username -in @('root','healthcheck')) {
        throw "Invalid or reserved database username for unit: $id"
    }
    if ([string]::IsNullOrEmpty($password) -or $password -match '[\x00-\x1F\x7F]' -or $password -match '^\.+$') {
        throw "Missing, placeholder or unsupported password for unit: $id"
    }
    [pscustomobject]@{ Id=$id; Server=$server; Container=$container; Database=$database; Connection=$connection; Username=$username; Password=$password }
})

foreach ($group in @($entries | Group-Object Id -CaseSensitive)) {
    if ($group.Count -gt 1) { throw "Duplicate database unit id: $($group.Name)" }
}

# Group by actual container, not just the logical server id, to catch aliases.
$plans = @(foreach ($serverGroup in @($entries | Group-Object Container -CaseSensitive)) {
    $names = @($serverGroup.Group | ForEach-Object { $_.Database } | Sort-Object -CaseSensitive -Unique)
    $accounts = @(foreach ($account in @($serverGroup.Group | Group-Object Username -CaseSensitive)) {
        $password = $account.Group[0].Password
        foreach ($entry in $account.Group) {
            if ($entry.Password -cne $password) { throw "Conflicting passwords for account $($account.Name) on $($serverGroup.Name)" }
        }
        $accountDatabases = @($account.Group | ForEach-Object { $_.Database } | Sort-Object -CaseSensitive -Unique)
        [pscustomobject]@{ Username=$account.Name; Password=$password; Databases=$accountDatabases }
    })
    [pscustomobject]@{ Container=$serverGroup.Name; Databases=$names; Accounts=$accounts }
})

Write-Host "SSH destination: $SshServer"
foreach ($entry in $entries) {
    Write-Host "Unit $($entry.Id): connection=$($entry.Connection), database=$($entry.Database), server=$($entry.Server)"
}
foreach ($plan in $plans) {
    Write-Host "Container: $($plan.Container)"
    foreach ($account in $plan.Accounts) {
        Write-Host "  $($account.Username) -> $($account.Databases -join ', ')"
    }
}
if (-not $Apply) {
    Write-Host 'Preview only. No SSH connection or database changes made. Use -Apply to provision.'
    return
}

$previousEncoding = $OutputEncoding
try {
    $OutputEncoding = [System.Text.UTF8Encoding]::new($false)

    # Check all configured servers before making any changes.
    foreach ($plan in $plans) {
        $result = Invoke-AdminSql -Container $plan.Container -Sql @('SELECT CURRENT_USER();')
        if ($result.ExitCode -ne 0 -or $result.Output.Count -ne 1 -or [string]$result.Output[0] -notmatch '^root@') {
            throw "Administrative connection failed on $($plan.Container). Check SSH access, Docker permissions and the container root password."
        }
    }

    foreach ($plan in $plans) {
        foreach ($name in $plan.Databases) {
            $sql = 'CREATE DATABASE IF NOT EXISTS `{0}` CHARACTER SET utf8mb4;' -f $name
            $result = Invoke-AdminSql -Container $plan.Container -Sql @($sql)
            if ($result.ExitCode -ne 0) { throw "Database provisioning failed for $name on $($plan.Container)." }
            Write-Host "Database ready: $name"
        }
        foreach ($account in $plan.Accounts) {
            $username = $account.Username
            $escapedPassword = $account.Password.Replace("'", "''")
            $sql = @(
                "SET SESSION sql_mode = 'NO_BACKSLASH_ESCAPES,NO_AUTO_CREATE_USER';"
                "CREATE USER IF NOT EXISTS '$username'@'%' IDENTIFIED BY '$escapedPassword';"
                foreach ($name in $account.Databases) {
                    'GRANT ALL PRIVILEGES ON `{0}`.* TO ''{1}''@''%'';' -f $name, $username
                }
            )
            $result = Invoke-AdminSql -Container $plan.Container -Sql $sql
            if ($result.ExitCode -ne 0) { throw "Account provisioning failed for $username on $($plan.Container). SQL diagnostics suppressed to protect passwords." }
            $sql = $null
            $escapedPassword = $null
            Write-Host "Account ready: $username"
        }
    }

    # Verify the exact account and each configured database using TCP.
    $failed = @()
    foreach ($plan in $plans) {
        foreach ($account in $plan.Accounts) {
            foreach ($name in $account.Databases) {
                if (Test-ApplicationLogin -Container $plan.Container -Username $account.Username -Database $name -Password $account.Password) {
                    Write-Host "Verified: $($plan.Container) / $name / $($account.Username)"
                } else {
                    $failed += "$($plan.Container) / $name / $($account.Username)"
                }
            }
        }
    }
    if ($failed.Count -gt 0) {
        throw "Login verification failed: $($failed -join '; '). Check existing passwords and host-specific accounts. No passwords were changed."
    }
    Write-Host 'Database provisioning and application login verification completed.'
} finally {
    $OutputEncoding = $previousEncoding
}