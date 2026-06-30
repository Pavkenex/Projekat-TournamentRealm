[CmdletBinding()]
param(
    [int]$TimeoutSeconds = 600,
    [switch]$StartAllServices,
    [switch]$SeedData
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

# In newer PowerShell versions, native stderr can be promoted to Error records.
# Docker often emits non-fatal host capability warnings on stderr, so rely on exit codes instead.
if (Get-Variable -Name PSNativeCommandUseErrorActionPreference -ErrorAction SilentlyContinue) {
    $PSNativeCommandUseErrorActionPreference = $false
}

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$repoRoot = Resolve-Path (Join-Path $scriptDir "..")
Set-Location $repoRoot

$composeFile = Join-Path $repoRoot "docker-compose.yml"
if (-not (Test-Path $composeFile)) {
    throw "docker-compose.yml was not found in repository root: $repoRoot"
}

function Get-ComposeFlavor {
    if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
        throw "Docker CLI was not found. Install Docker Desktop first."
    }

    docker compose version 1>$null 2>$null
    if ($LASTEXITCODE -eq 0) {
        return "docker"
    }

    if (Get-Command docker-compose -ErrorAction SilentlyContinue) {
        return "docker-compose"
    }

    throw "Docker Compose was not found. Install Docker Compose V2 or docker-compose."
}

$composeFlavor = Get-ComposeFlavor

function Invoke-Compose {
    param(
        [string[]]$ComposeArgs
    )

    if ($composeFlavor -eq "docker") {
        & docker compose @ComposeArgs
    }
    else {
        & docker-compose @ComposeArgs
    }

    if ($LASTEXITCODE -ne 0) {
        throw "Docker Compose command failed: $($ComposeArgs -join ' ')"
    }
}

function Wait-ForHealthy {
    param(
        [string]$ContainerName,
        [int]$TimeoutSeconds
    )

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    $lastStatus = "unknown"

    while ((Get-Date) -lt $deadline) {
        $lastStatus = (& docker inspect --format "{{if .State.Health}}{{.State.Health.Status}}{{else}}{{.State.Status}}{{end}}" $ContainerName 2>$null).Trim()

        if ($LASTEXITCODE -eq 0) {
            if ($lastStatus -eq "healthy" -or $lastStatus -eq "running") {
                return
            }

            # During first MySQL bootstrap, Docker can briefly mark health as "unhealthy"
            # before the service settles. Keep waiting until timeout unless the container exits.
            if ($lastStatus -eq "dead" -or $lastStatus -eq "exited") {
                throw "Container '$ContainerName' is in bad state '$lastStatus'. Check logs with: docker logs $ContainerName"
            }
        }

        Start-Sleep -Seconds 2
    }

    throw "Timed out after $TimeoutSeconds seconds waiting for '$ContainerName'. Last status: $lastStatus. Check logs with: docker logs $ContainerName"
}

function Get-EnvFileValues {
    param(
        [string]$EnvFilePath
    )

    $values = @{}
    if (-not (Test-Path $EnvFilePath)) {
        return $values
    }

    foreach ($rawLine in Get-Content $EnvFilePath) {
        $line = $rawLine.Trim()
        if ([string]::IsNullOrWhiteSpace($line) -or $line.StartsWith("#")) {
            continue
        }

        $separatorIndex = $line.IndexOf("=")
        if ($separatorIndex -lt 1) {
            continue
        }

        $key = $line.Substring(0, $separatorIndex).Trim()
        $value = $line.Substring($separatorIndex + 1).Trim()

        if ($value.Length -ge 2 -and (($value.StartsWith('"') -and $value.EndsWith('"')) -or ($value.StartsWith("'") -and $value.EndsWith("'")))) {
            $value = $value.Substring(1, $value.Length - 2)
        }

        $values[$key] = $value
    }

    return $values
}

function Get-EnvValue {
    param(
        [hashtable]$EnvValues,
        [string]$Key,
        [string]$DefaultValue
    )

    if ($EnvValues.ContainsKey($Key) -and -not [string]::IsNullOrWhiteSpace([string]$EnvValues[$Key])) {
        return [string]$EnvValues[$Key]
    }

    return $DefaultValue
}

function Wait-ForMysqlTable {
    param(
        [string]$ContainerName,
        [string]$DbName,
        [string]$DbPassword,
        [string]$TableName,
        [int]$TimeoutSeconds
    )

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    $query = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='$DbName' AND table_name='$TableName';"

    while ((Get-Date) -lt $deadline) {
        $previousEap = $ErrorActionPreference
        $mysqlOutput = $null
        $mysqlExitCode = -1

        try {
            $ErrorActionPreference = "Continue"
            $mysqlOutput = & docker exec $ContainerName mysql "-uroot" "-p$DbPassword" "-Nse" $query 2>$null
            $mysqlExitCode = $LASTEXITCODE
        }
        finally {
            $ErrorActionPreference = $previousEap
        }

        if ($mysqlExitCode -eq 0) {
            $tableExists = ($mysqlOutput |
                Where-Object { $_ -and ($_ -notmatch '^mysql:\s+\[Warning\]') } |
                Select-Object -Last 1)

            if ($null -ne $tableExists -and $tableExists.ToString().Trim() -eq "1") {
                return
            }
        }

        Start-Sleep -Seconds 2
    }

    throw "Timed out waiting for table '$TableName' in database '$DbName'. Ensure Flyway migrations have run (tip: use -StartAllServices on first run)."
}

function Invoke-MysqlScript {
    param(
        [string]$ContainerName,
        [string]$DbName,
        [string]$DbPassword,
        [string]$SqlFilePath
    )

    if (-not (Test-Path $SqlFilePath)) {
        throw "Seed SQL file not found: $SqlFilePath"
    }

    $previousEap = $ErrorActionPreference
    $mysqlExecOutput = $null
    $mysqlExitCode = -1

    try {
        $ErrorActionPreference = "Continue"
        $mysqlExecOutput = Get-Content -Raw $SqlFilePath | & docker exec -i $ContainerName mysql "-uroot" "-p$DbPassword" $DbName 2>&1
        $mysqlExitCode = $LASTEXITCODE
    }
    finally {
        $ErrorActionPreference = $previousEap
    }

    if ($mysqlExitCode -ne 0) {
        $details = ($mysqlExecOutput | Out-String).Trim()
        if ([string]::IsNullOrWhiteSpace($details)) {
            throw "Failed to execute seed SQL: $SqlFilePath"
        }

        throw "Failed to execute seed SQL: $SqlFilePath`n$details"
    }
}

$envPath = Join-Path $repoRoot ".env"
$envExamplePath = Join-Path $repoRoot ".env.example"
if (-not (Test-Path $envPath) -and (Test-Path $envExamplePath)) {
    Copy-Item $envExamplePath $envPath
    Write-Host "Created .env from .env.example"
}

$envValues = Get-EnvFileValues -EnvFilePath $envPath

$playerDbName = Get-EnvValue -EnvValues $envValues -Key "PLAYER_DB_NAME" -DefaultValue "player_db"
$playerDbPassword = Get-EnvValue -EnvValues $envValues -Key "PLAYER_DB_PASSWORD" -DefaultValue "root"

$tournamentDbName = Get-EnvValue -EnvValues $envValues -Key "TOURNAMENT_DB_NAME" -DefaultValue "tournament_db"
$tournamentDbPassword = Get-EnvValue -EnvValues $envValues -Key "TOURNAMENT_DB_PASSWORD" -DefaultValue "root"

$rewardDbName = Get-EnvValue -EnvValues $envValues -Key "REWARD_DB_NAME" -DefaultValue "reward_db"
$rewardDbPassword = Get-EnvValue -EnvValues $envValues -Key "REWARD_DB_PASSWORD" -DefaultValue "root"

$dbServices = @("mysql-player", "mysql-tournament", "mysql-reward")

Write-Host "Starting database containers..."
Invoke-Compose -ComposeArgs ((@("-f", $composeFile, "up", "-d") + $dbServices))

foreach ($container in $dbServices) {
    Write-Host "Waiting for $container to become healthy..."
    Wait-ForHealthy -ContainerName $container -TimeoutSeconds $TimeoutSeconds
    Write-Host "$container is healthy."
}

if ($StartAllServices) {
    Write-Host "Starting all application services..."
    Invoke-Compose -ComposeArgs @("-f", $composeFile, "up", "-d")
}

if ($SeedData) {
    $seedDir = Join-Path $repoRoot "scripts\\seed"
    $playerSeedPath = Join-Path $seedDir "player-seed.sql"
    $tournamentSeedPath = Join-Path $seedDir "tournament-seed.sql"
    $rewardSeedPath = Join-Path $seedDir "reward-seed.sql"

    Write-Host "Waiting for Flyway schema tables before seeding..."
    Wait-ForMysqlTable -ContainerName "mysql-player" -DbName $playerDbName -DbPassword $playerDbPassword -TableName "player" -TimeoutSeconds $TimeoutSeconds
    Wait-ForMysqlTable -ContainerName "mysql-tournament" -DbName $tournamentDbName -DbPassword $tournamentDbPassword -TableName "tournament" -TimeoutSeconds $TimeoutSeconds
    Wait-ForMysqlTable -ContainerName "mysql-reward" -DbName $rewardDbName -DbPassword $rewardDbPassword -TableName "wallet" -TimeoutSeconds $TimeoutSeconds

    Write-Host "Applying seed data to player DB..."
    Invoke-MysqlScript -ContainerName "mysql-player" -DbName $playerDbName -DbPassword $playerDbPassword -SqlFilePath $playerSeedPath

    Write-Host "Applying seed data to tournament DB..."
    Invoke-MysqlScript -ContainerName "mysql-tournament" -DbName $tournamentDbName -DbPassword $tournamentDbPassword -SqlFilePath $tournamentSeedPath

    Write-Host "Applying seed data to reward DB..."
    Invoke-MysqlScript -ContainerName "mysql-reward" -DbName $rewardDbName -DbPassword $rewardDbPassword -SqlFilePath $rewardSeedPath

    Write-Host "Seed data applied successfully."
}

Write-Host ""
Write-Host "Databases are ready:"
Write-Host "- $playerDbName on localhost:3307"
Write-Host "- $tournamentDbName on localhost:3308"
Write-Host "- $rewardDbName on localhost:3309"
Write-Host ""

Invoke-Compose -ComposeArgs @("-f", $composeFile, "ps")
