#!/usr/bin/env pwsh
param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$AdminJwt,
    [string]$PlayerJwt
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

# ── ANSI colours ──────────────────────────────────────────────────────
$fmt = @{
    Reset   = "$([char]27)[0m"
    Bold    = "$([char]27)[1m"
    Dim     = "$([char]27)[2m"
    Green   = "$([char]27)[38;5;40m"
    Cyan    = "$([char]27)[38;5;45m"
    Yellow  = "$([char]27)[38;5;220m"
    Magenta = "$([char]27)[38;5;201m"
    Red     = "$([char]27)[38;5;196m"
    White   = "$([char]27)[38;5;255m"
    Orange  = "$([char]27)[38;5;214m"
    BgGreen = "$([char]27)[48;5;28m"
    BgRed   = "$([char]27)[48;5;52m"
}

# ── Helpers ───────────────────────────────────────────────────────────
function Banner($t) {
    $line = "+" + ("=" * 70) + "+"
    $mid  = "|" + (" " * 70) + "|"
    $text = "|  $($fmt.Bold)$($fmt.White)$t$($fmt.Reset)" + (" " * (67 - $t.Length)) + "|"
    Write-Host "`n$line" -ForegroundColor Cyan
    Write-Host $mid -ForegroundColor Cyan
    Write-Host $text -ForegroundColor Cyan
    Write-Host $mid -ForegroundColor Cyan
    Write-Host ("+" + ("=" * 70) + "+") -ForegroundColor Cyan
}

function Div { Write-Host (" " + ("─" * 72)) -ForegroundColor DarkGray }

function Ok($m)  { Write-Host "  $($fmt.Green)✓$($fmt.Reset) $m" }
function Info($m){ Write-Host "  $($fmt.Cyan)ℹ$($fmt.Reset) $m" }
function Warn($m){ Write-Host "  $($fmt.Yellow)⚠$($fmt.Reset) $m" }
function Err($m) { Write-Host "  $($fmt.Red)✗$($fmt.Reset) $m" }

function Pause-BeforeExit($Message = "Press Enter to close") {
    try { $null = Read-Host "`n  $Message" } catch {}
}

function Stop-Simulation($Message) {
    Err $Message
    Pause-BeforeExit
    exit 1
}

function Clear-ScreenSafe {
    try { Clear-Host } catch { Write-Host "" }
}

trap {
    Write-Host "`n  $($fmt.Red)$($fmt.Bold)SCRIPT CRASHED$($fmt.Reset)"
    Write-Host "  $($fmt.Red)$($_.Exception.Message)$($fmt.Reset)"
    if ($_.InvocationInfo) {
        Write-Host "`n  $($fmt.Dim)$($_.InvocationInfo.PositionMessage)$($fmt.Reset)"
    }
    Pause-BeforeExit
    exit 1
}

# ── JWT Generator ─────────────────────────────────────────────────────
function New-GameHubJwt {
    param([string]$Username, [string]$Role, [string]$Secret)
    $hmac = [System.Security.Cryptography.HMACSHA256]::new([Text.Encoding]::UTF8.GetBytes($Secret))
    $now = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds()
    $exp = $now + 86400
    $h = '{"alg":"HS256","typ":"JWT"}'
    $p = '{"sub":"' + $Username + '","role":"' + $Role + '","iat":' + $now + ',"exp":' + $exp + '}'
    function b64($b) { return [Convert]::ToBase64String($b).TrimEnd('=').Replace('+','-').Replace('/','_') }
    $bh = b64 ([Text.Encoding]::UTF8.GetBytes($h))
    $bp = b64 ([Text.Encoding]::UTF8.GetBytes($p))
    $sig = $hmac.ComputeHash([Text.Encoding]::UTF8.GetBytes($bh + '.' + $bp))
    return $bh + '.' + $bp + '.' + (b64 $sig)
}

# ── API Call (always prints request & response) ──────────────────────
function Call-Api {
    param(
        [string]$Method = "GET",
        [string]$Endpoint,
        $Body,
        [string]$Jwt,
        [string]$Label = ""
    )
    $url = "$BaseUrl$Endpoint"
    $methodColor = @{GET="Cyan"; POST="Green"; PUT="Yellow"; PATCH="Magenta"; DELETE="Red"}

    # Print request
    $mc = $methodColor[$Method]
    $prettyBody = ""
    if ($Body) { $prettyBody = ($Body | ConvertTo-Json -Compress) }
    Write-Host "  $($fmt.Dim)─── $($fmt.$mc)$Method$($fmt.Reset)$($fmt.Dim) $Endpoint$($fmt.Reset)" -NoNewline
    if ($prettyBody) { Write-Host " $($fmt.Dim)› $prettyBody$($fmt.Reset)" } else { Write-Host "" }

    $params = @{ Method = $Method; Uri = $url; Headers = @{ "Content-Type" = "application/json" }; UseBasicParsing = $true }
    if ($PSVersionTable.PSVersion.Major -ge 6) { $params.SkipCertificateCheck = $true }
    if ($Jwt) { $params.Headers["Authorization"] = "Bearer $Jwt" }
    if ($Body) { $params.Body = ($Body | ConvertTo-Json -Depth 10 -Compress) }

    try {
        $resp = Invoke-WebRequest @params
        $status = [int]$resp.StatusCode
        $raw = $resp.Content
        $parsed = if ($raw -and $raw.Trim().Length -gt 0) { $raw | ConvertFrom-Json -ErrorAction SilentlyContinue } else { $null }
        $statusColor = if ($status -ge 200 -and $status -lt 300) { "Green" } elseif ($status -lt 500) { "Yellow" } else { "Red" }
        Write-Host "  $($fmt.Dim)└─› $($fmt.$statusColor)$status$($fmt.Reset) $($fmt.Dim)$($fmt.White)$($Label)$($fmt.Reset)"
        return @{ Status = $status; Data = $parsed; Raw = $raw }
    }
    catch {
        $code = 0; $msg = ""; $raw = ""
        try { $code = [int]$_.Exception.Response.StatusCode.value__ } catch {}
        try {
            $resp = $_.Exception.Response
            if ($resp) {
                # PS Core 7+ uses HttpResponseMessage.Content, Windows PS uses WebResponse.GetResponseStream
                try { $raw = $resp.Content.ReadAsStringAsync().GetAwaiter().GetResult() } catch {}
                if (-not $raw) { try { $raw = New-Object System.IO.StreamReader($resp.GetResponseStream()) | % { $_.ReadToEnd() } } catch {} }
                if (-not $raw) { try { $raw = $resp.ToString() } catch {} }
                $msg = $raw
                try { $p = $raw | ConvertFrom-Json; if ($p.message) { $msg = $p.message } } catch {}
            } else { $msg = $_.Exception.Message }
        } catch { $msg = $_.Exception.Message }

        if ($code -ne 0) {
            $c = if ($code -lt 500) { "Yellow" } else { "Red" }
            Write-Host "  $($fmt.Dim)└─› $($fmt.$c)$code$($fmt.Reset) $($fmt.Dim)$msg$($fmt.Reset)"
            return @{ Status = $code; Data = $null; Raw = $raw; Error = $msg }
        }
        Write-Host "  $($fmt.Dim)└─› $($fmt.Red)CONNECTION ERROR$($fmt.Reset) $($fmt.Dim)$msg$($fmt.Reset)"
        return @{ Status = 0; Data = $null; Raw = ""; Error = $msg }
    }
}

function Get-ApiError($Response) {
    if ($Response -and $Response.ContainsKey("Error")) { return $Response.Error }
    return $null
}

function Is-CurrentTournamentMatch($Match, [long]$TournamentId) {
    if (-not $Match) { return $false }
    if ($Match.tournamentId) { return ([long]$Match.tournamentId -eq $TournamentId) }
    return $true
}

# ── Random name generator ─────────────────────────────────────────────
$randomFirst = @("Alex","Morgan","Jordan","Casey","Riley","Quinn","Avery","Skyler","Parker","Blake",
                 "Tyler","Dakota","Logan","Hayden","Reese","Cameron","Drew","Sage","Rowan","Emery",
                 "Finley","Harper","Liam","Noah","Emma","Olivia","Aria","Ezra","Milo","Luna")
$randomLast  = @("Storm","Frost","Blaze","Shadow","Thorn","Wolf","Hawk","Knight","Phoenix","Raven",
                 "Stone","Steel","Cloud","Flame","Arrow","Drake","Viper","Fang","Claw","Shield",
                 "Crest","Spire","Vale","Glen","Ward","Cruz","Hart","Nash","Ford","Cole")

function New-RandomName { $randomFirst[(Get-Random -Max $randomFirst.Count)] + " " + $randomLast[(Get-Random -Max $randomLast.Count)] }

# ── MySQL helper (for cleanup) ────────────────────────────────────────
function Invoke-Mysql {
    param([string]$Container, [string]$Db, [string]$Sql)
    try {
        $null = & "docker" exec -i $Container mysql -uroot -proot $Db -e $Sql 2>&1
        return ($LASTEXITCODE -eq 0)
    } catch { return $false }
}

function Get-TournamentMatchIds {
    param([long]$TournamentId)
    try {
        $sql = "SELECT id FROM ``match`` WHERE tournament_id = $TournamentId ORDER BY round_number, id"
        $rows = & "docker" exec -i mysql-tournament mysql -N -B -uroot -proot tournament_db -e $sql 2>$null
        if ($LASTEXITCODE -ne 0 -or -not $rows) { return @() }
        return @($rows | ForEach-Object { [long]$_ })
    } catch { return @() }
}
function New-RandomUsername { ($randomFirst[(Get-Random -Max $randomFirst.Count)] + (Get-Random -Max 999)).ToLower() }

# ── Team name generator ───────────────────────────────────────────────
$teamPrefixes = @("Alpha","Beta","Gamma","Delta","Epsilon","Zeta","Omega","Sigma","Nova","Apex",
                  "Elite","Prime","Fury","Storm","Blitz","Crimson","Shadow","Thunder","Valor","Ember")
function New-TeamName { $teamPrefixes[(Get-Random -Max $teamPrefixes.Count)] + " " + @("Team","Squad","Crew","Unit","Force")[(Get-Random -Max 5)] }

function New-SimulationSuffix { "sim" + (Get-Date -Format "yyyyMMddHHmmss") + (Get-Random -Minimum 100 -Maximum 999) }

# ── Bracket renderer ──────────────────────────────────────────────────
function Show-Bracket {
    param($Matches, $Teams)

    if (-not $Matches -or $Matches.Count -eq 0) { Warn "No matches to display"; return }

    $grouped = @{}
    foreach ($m in $Matches) {
        $r = if ($m.Round -and $m.Round -gt 0) { $m.Round } else { 1 }
        if (-not $grouped.ContainsKey($r)) { $grouped[$r] = @() }
        $grouped[$r] += $m
    }
    $rounds = $grouped.Keys | Sort-Object

    $maxMatchesInRound = ($grouped.Values | ForEach-Object { $_.Count } | Measure-Object -Maximum).Maximum
    $heightPerMatch = 5
    $colWidth = 42

    function TeamNameOrTbd($tid) {
        if (-not $tid -or $tid -eq 0) { return "???" }
        $team = $Teams | Where-Object { $_.Id -eq $tid } | Select-Object -First 1
        if ($team) { $team.Name } else { "Team#$tid" }
    }

    function ScoreStr($a, $b) {
        if ($null -eq $a -or $null -eq $b) { " - " }
        else { "$a - $b" }
    }

    function WinnerStr($wid) {
        if (-not $wid -or $wid -eq 0) { return $fmt.Dim + "TBD" + $fmt.Reset }
        $name = TeamNameOrTbd $wid
        return $fmt.Green + $name + $fmt.Reset
    }

    # Print round headers
    Write-Host ""
    $headerLine = " "
    $roundHeaders = @()
    foreach ($r in $rounds) {
        $roundName = if ($r -eq $rounds[-1]) { " FINAL " } elseif ($r -eq $rounds[-2]) { " SEMI-FINALS " } else { " ROUND $r " }
        $half = [Math]::Max(0, [int](($colWidth - $roundName.Length) / 2))
        $roundHeaders += (" " * $half) + $fmt.Bold + $fmt.White + $roundName + $fmt.Reset + (" " * ($colWidth - $half - $roundName.Length))
    }
    Write-Host ($headerLine + ($roundHeaders -join "  "))

    $separator = " " + ("─" * $colWidth)
    Write-Host (" " + ($rounds | ForEach-Object { "─" * $colWidth }) -join "  ")

    # Print matches row by row
    for ($row = 0; $row -lt $maxMatchesInRound; $row++) {
        $rowLines = @("", "", "", "", "")
        foreach ($r in $rounds) {
            $matchList = $grouped[$r]
            if ($row -lt $matchList.Count) {
                $m = $matchList[$row]
                $tA = TeamNameOrTbd $m.TeamAId
                $tB = TeamNameOrTbd $m.TeamBId
                $sc = ScoreStr $m.ScoreA $m.ScoreB
                $wStr = WinnerStr $m.WinnerTeamId

                $line1 = "  $($fmt.Cyan)⚔$($fmt.Reset) $tA"
                if ($tA.Length -lt 15) { $line1 += " " * (15 - $tA.Length) }
                $line1 += " vs $tB"
                $line2 = "     Score: $sc"
                if ($m.WinnerTeamId -and $m.WinnerTeamId -ne 0) {
                    $line3 = "     Winner: $wStr"
                } else {
                    $line3 = "     $($fmt.Dim)Status: $($m.Status)$($fmt.Reset)"
                }
                $line4 = "     $($fmt.Dim)Match #$($m.Id)$($fmt.Reset)"

                $maxLen = [Math]::Max(($line1 -replace '\e\[[0-9;]*m','').Length,
                                       ($line2 -replace '\e\[[0-9;]*m','').Length)
                $maxLen = [Math]::Max($maxLen, ($line3 -replace '\e\[[0-9;]*m','').Length)
                $maxLen = [Math]::Max($maxLen, ($line4 -replace '\e\[[0-9;]*m','').Length)

                $rowLines[0] += "┌" + ("─" * ($colWidth - 2)) + "┐" + "  "
                $rowLines[1] += ("│" + $line1.PadRight($colWidth - 2) + "│") + "  "
                $rowLines[2] += ("│" + $line2.PadRight($colWidth - 2) + "│") + "  "
                $rowLines[3] += ("│" + $line3.PadRight($colWidth - 2) + "│") + "  "
                $rowLines[4] += ("│" + $line4.PadRight($colWidth - 2) + "│") + "  "
            } else {
                $rowLines[0] += (" " * $colWidth) + "  "
                $rowLines[1] += (" " * $colWidth) + "  "
                $rowLines[2] += (" " * $colWidth) + "  "
                $rowLines[3] += (" " * $colWidth) + "  "
                $rowLines[4] += (" " * $colWidth) + "  "
            }
        }
        Write-Host " $($rowLines[0])"
        Write-Host " $($rowLines[1])"
        Write-Host " $($rowLines[2])"
        Write-Host " $($rowLines[3])"
        Write-Host " $($rowLines[4])"

        # Connector row between rounds
        if ($row -lt $maxMatchesInRound - 1) {
            $connLine = " "
            foreach ($r in $rounds) {
                $matchList = $grouped[$r]
                $connLine += ("│" + (" " * ($colWidth - 2)) + "│") + "  "
            }
            Write-Host $connLine
        }
    }
    Write-Host ""
}

# ── MAIN ──────────────────────────────────────────────────────────────
Clear-ScreenSafe
Banner "TOURNAMENT REALM - INTERACTIVE BRACKET SIMULATION"

# ── Step 0: JWT Setup ────────────────────────────────────────────────
$jwtSecret = $env:JWT_SECRET
if ([string]::IsNullOrWhiteSpace($jwtSecret)) {
    Stop-Simulation "JWT_SECRET must be set to generate or validate JWT tokens"
}
if (-not $AdminJwt) { $AdminJwt = $env:ADMIN_JWT }
if (-not $PlayerJwt) { $PlayerJwt = $env:PLAYER_JWT }
if (-not $AdminJwt -or -not $PlayerJwt) {
    Write-Host "`n  Auto-generating JWT tokens..."
    if (-not $AdminJwt) { $AdminJwt = New-GameHubJwt -Username "admin" -Role "ADMIN" -Secret $jwtSecret }
    if (-not $PlayerJwt) { $PlayerJwt = New-GameHubJwt -Username "player1" -Role "PLAYER" -Secret $jwtSecret }
    Ok "Tokens generated"
}
Write-Host ("  Admin JWT: " + $fmt.Dim + $AdminJwt.Substring(0, [Math]::Min(25, $AdminJwt.Length)) + "..." + $fmt.Reset)
Write-Host ("  Player JWT: " + $fmt.Dim + $PlayerJwt.Substring(0, [Math]::Min(25, $PlayerJwt.Length)) + "..." + $fmt.Reset)

# Quick validity check. A 404 from player-service is acceptable here: it means
# the gateway accepted the JWT and forwarded the request to the service.
Write-Host "  $($fmt.Dim)Validating tokens...$($fmt.Reset)"
$adminCheck = Call-Api -Method GET -Endpoint "/api/players/1" -Jwt $AdminJwt -Label "Validate admin JWT"
if ($adminCheck.Status -eq 0) { Stop-Simulation "Cannot reach gateway" }
if ($adminCheck.Status -eq 401) {
    Warn "ADMIN JWT rejected (401) — secret mismatch with gateway"
    $fix = Read-Host "  Regenerate tokens? (y/n) [y]"
    if ($fix -ne 'n') {
        $AdminJwt = New-GameHubJwt -Username "admin" -Role "ADMIN" -Secret $jwtSecret
        $PlayerJwt = New-GameHubJwt -Username "player1" -Role "PLAYER" -Secret $jwtSecret
        Write-Host ("  Admin JWT: " + $fmt.Dim + $AdminJwt.Substring(0, [Math]::Min(25, $AdminJwt.Length)) + "..." + $fmt.Reset)
        $adminCheck = Call-Api -Method GET -Endpoint "/api/players/1" -Jwt $AdminJwt -Label "Validate regenerated admin JWT"
        if ($adminCheck.Status -eq 401) { Stop-Simulation "Still rejected - check JWT_SECRET in .env" }
    } else { Warn "Continuing with possibly invalid tokens — calls may fail" }
}

$playerCheck = Call-Api -Method GET -Endpoint "/api/players/1" -Jwt $PlayerJwt -Label "Validate player JWT"
if ($playerCheck.Status -eq 401) {
    Warn "PLAYER JWT rejected (401) — regenerating player token"
    $PlayerJwt = New-GameHubJwt -Username "player1" -Role "PLAYER" -Secret $jwtSecret
    $playerCheck = Call-Api -Method GET -Endpoint "/api/players/1" -Jwt $PlayerJwt -Label "Validate regenerated player JWT"
    if ($playerCheck.Status -eq 401) { Stop-Simulation "Player JWT still rejected - check JWT_SECRET in .env" }
}
if ($adminCheck.Status -eq 403) { Stop-Simulation "Admin token is valid but does not have ADMIN role" }
if ($playerCheck.Status -eq 403) { Stop-Simulation "Player token is valid but does not have PLAYER/ADMIN role" }
Ok "Tokens validated"

# ── Step 1: Collect tournament info ───────────────────────────────────
Banner "TOURNAMENT SETUP"

$youName = Read-Host "  Enter your player name [$($fmt.Cyan)You$($fmt.Reset)]"
if ([string]::IsNullOrWhiteSpace($youName)) { $youName = "You" }

$numTeams = 0
do {
    $nt = Read-Host "  Number of teams (must be power of 2: 2, 4, 8) [4]"
    if ([string]::IsNullOrWhiteSpace($nt)) { $nt = "4" }
    $numTeams = [int]$nt
} while ($numTeams -lt 2 -or ($numTeams -band ($numTeams - 1)) -ne 0)

$playersPerTeam = 0
do {
    $ppt = Read-Host "  Players per team [2]"
    if ([string]::IsNullOrWhiteSpace($ppt)) { $ppt = "2" }
    $playersPerTeam = [int]$ppt
} while ($playersPerTeam -lt 1)

$totalPlayers = $numTeams * $playersPerTeam
$simulationSuffix = New-SimulationSuffix
Write-Host "  $($fmt.Yellow)$totalPlayers players$($fmt.Reset) across $($fmt.Yellow)$numTeams teams$($fmt.Reset) ($playersPerTeam each)"

$tName = Read-Host "  Tournament name [$($fmt.Cyan)Battle Royale$($fmt.Reset)]"
if ([string]::IsNullOrWhiteSpace($tName)) { $tName = "Battle Royale" }

$gameName = Read-Host "  Game name [$($fmt.Cyan)CS2$($fmt.Reset)]"
if ([string]::IsNullOrWhiteSpace($gameName)) { $gameName = "CS2" }

$prizeRaw = Read-Host "  Prize pool [$($fmt.Cyan)1000$($fmt.Reset)]"
if ([string]::IsNullOrWhiteSpace($prizeRaw)) { $prizeRaw = "1000" }
$prizePool = [double]$prizeRaw

# ── Step 2: Generate players ──────────────────────────────────────────
Banner "GENERATING PLAYERS & TEAMS"

$youUsername = (($youName.ToLower() -replace '\s+', '_') -replace '[^a-z0-9_]', '') + "_$simulationSuffix"
Write-Host "`n  $($fmt.Dim)Registering you ($youName)...$($fmt.Reset)"
$r = Call-Api -Method POST -Endpoint "/api/players/register" -Body @{
    username = $youUsername
    email    = "$youUsername@example.com"
    password = "pass123"
} -Jwt $AdminJwt -Label "Register $youName"

$yourId = $null
if ($r.Data -and $r.Data.id) { $yourId = [int]$r.Data.id }
else {
    Stop-Simulation "Could not register you. Check gateway."
}
Start-Sleep -Milliseconds 200

$allPlayers = @(@{ Id = $yourId; Name = $youName; Username = $youUsername })
$otherCount = $totalPlayers - 1
Write-Host "  $($fmt.Dim)Registering $otherCount random players...$($fmt.Reset)"
for ($i = 0; $i -lt $otherCount; $i++) {
    $name = New-RandomName
    $uname = (New-RandomUsername) + "_$simulationSuffix" + "_$i"
    $r = Call-Api -Method POST -Endpoint "/api/players/register" -Body @{
        username = $uname
        email    = "$uname@example.com"
        password = "pass123"
    } -Label "Register $name"
    if ($r.Data -and $r.Data.id) {
        $allPlayers += @{ Id = [int]$r.Data.id; Name = $name; Username = $uname }
    }
    Start-Sleep -Milliseconds 150
}
Ok "Registered $($allPlayers.Count) players"

# ── Step 3: Create teams ─────────────────────────────────────────────
Write-Host "`n  $($fmt.Dim)Creating $numTeams teams...$($fmt.Reset)"
$teams = @()
for ($ti = 0; $ti -lt $numTeams; $ti++) {
    $isYourTeam = ($ti -eq 0)
    $owner = if ($isYourTeam) { $allPlayers[0] } else { $allPlayers[1 + (Get-Random -Max ($allPlayers.Count - 1))] }
    $teamName = if ($isYourTeam) { Read-Host "  Name for YOUR team [$($fmt.Cyan)Alpha Squad$($fmt.Reset)]" } else { New-TeamName }
    if ($isYourTeam -and [string]::IsNullOrWhiteSpace($teamName)) { $teamName = "Alpha Squad" }
    $teamName = "$teamName $simulationSuffix $ti"

    $r = Call-Api -Method POST -Endpoint "/api/teams" -Body @{
        name    = $teamName
        ownerId = $owner.Id
    } -Jwt $PlayerJwt -Label "Create '$teamName'"
    if ($r.Data -and $r.Data.id) {
        $teams += @{ Id = [int]$r.Data.id; Name = $teamName; OwnerId = $owner.Id; OwnerName = $owner.Name; PlayerIds = @($owner.Id) }
    }
    Start-Sleep -Milliseconds 150
}
Ok "Created $($teams.Count) teams"

# ── Step 4: Assign players to teams ──────────────────────────────────
$unassigned = @()
for ($pi = 0; $pi -lt $allPlayers.Count; $pi++) {
    $p = $allPlayers[$pi]
    $alreadyOwner = $false
    foreach ($t in $teams) { if ($t.OwnerId -eq $p.Id) { $alreadyOwner = $true; break } }
    if (-not $alreadyOwner) { $unassigned += $p }
}
$teamIdx = 0
foreach ($p in $unassigned) {
    $team = $teams[$teamIdx % $teams.Count]
    if ($team.PlayerIds.Count -lt $playersPerTeam) {
        $r = Call-Api -Method POST -Endpoint "/api/teams/join" -Body @{
            teamId   = $team.Id
            playerId = $p.Id
        } -Jwt $PlayerJwt -Label "$($p.Name) joins '$($team.Name)'"
        if ($r.Status -eq 200 -or $r.Status -eq 201) { $team.PlayerIds += $p.Id }
        $teamIdx++
        Start-Sleep -Milliseconds 100
    }
}
Ok "Players assigned to teams"

# Show teams summary
Write-Host "`n  $($fmt.Bold)Team Roster:$($fmt.Reset)"
foreach ($t in $teams) {
    $members = $allPlayers | Where-Object { $t.PlayerIds -contains $_.Id }
    $names = $members | ForEach-Object { $_.Name }
    Write-Host ("    $($fmt.Magenta)◆$($fmt.Reset) $($fmt.Bold)'$($t.Name)'$($fmt.Reset)  →  " + ($names -join ", "))
}

# ── Step 5: Create Tournament ────────────────────────────────────────
Banner "TOURNAMENT CREATION"
$r = Call-Api -Method POST -Endpoint "/api/tournaments" -Body @{
    name      = $tName
    gameName  = $gameName
    startDate = (Get-Date).AddDays(7).ToString("yyyy-MM-dd")
    maxTeams  = $numTeams
    prizePool = $prizePool
} -Jwt $AdminJwt -Label "Create tournament"

$tournamentId = $null
if ($r.Data -and $r.Data.id) { $tournamentId = [int]$r.Data.id }
elseif ($r.Data -and $r.Data.tournamentId) { $tournamentId = [int]$r.Data.tournamentId }
else { $tournamentId = [int](Read-Host "  Enter tournament ID manually") }

Write-Host "  $($fmt.Yellow)🏆 Tournament #$tournamentId : $tName | `$$prizePool prize pool$($fmt.Reset)"

# ── Step 6: Register Teams ───────────────────────────────────────────
Banner "TEAM REGISTRATION"
foreach ($team in $teams) {
    $r = Call-Api -Method POST -Endpoint "/api/tournaments/$tournamentId/register" -Body @{
        teamId = $team.Id
    } -Jwt $PlayerJwt -Label "'$($team.Name)' registers"
    Start-Sleep -Milliseconds 100
}
Ok "All teams registered"

# ── Step 7: Approve Teams via API ───────────────────────────────────
Banner "APPROVING TEAMS"
foreach ($team in $teams) {
    $r = Call-Api -Method PATCH -Endpoint "/api/tournaments/$tournamentId/approve?teamId=$($team.Id)" -Jwt $AdminJwt -Label "Approve '$($team.Name)'"
    Start-Sleep -Milliseconds 100
}
Ok "All teams approved"

# ── Step 8: Generate Bracket ─────────────────────────────────────────
Banner "BRACKET GENERATION"
$r = Call-Api -Method POST -Endpoint "/api/tournaments/$tournamentId/bracket/generate" -Jwt $AdminJwt -Label "Generate bracket"
if ($r.Data) {
    $msg = if ($r.Data.message) { $r.Data.message } else { $r.Raw }
    Ok "Bracket: $msg"
}

# ── Step 9: Fetch Matches ────────────────────────────────────────────
$totalRounds = [Math]::Ceiling([Math]::Log($numTeams, 2))
$totalMatchEstimate = 0
for ($rr = 0; $rr -lt $totalRounds; $rr++) { $totalMatchEstimate += $numTeams / [Math]::Pow(2, $rr + 1) }

Write-Host "  $($fmt.Dim)Fetching bracket matches...$($fmt.Reset)"
$allMatches = @()
$matchIds = @(Get-TournamentMatchIds -TournamentId $tournamentId)
if ($matchIds.Count -eq 0) { $matchIds = 1..($totalMatchEstimate + 5) }
foreach ($mid in $matchIds) {
    $r = Call-Api -Method GET -Endpoint "/api/tournaments/matches/$mid" -Jwt $PlayerJwt
    if ($r.Data -and (-not (Get-ApiError $r)) -and (Is-CurrentTournamentMatch $r.Data $tournamentId)) {
        $matchId = if ($r.Data.id) { [long]$r.Data.id } else { [long]$mid }
        $round = if ($r.Data.roundNumber) { [int]$r.Data.roundNumber } else { 1 }
        $tA = if ($r.Data.teamAId) { $r.Data.teamAId } else { $null }
        $tB = if ($r.Data.teamBId) { $r.Data.teamBId } else { $null }
        $sA = $r.Data.scoreA; $sB = $r.Data.scoreB
        $wId = if ($r.Data.winnerTeamId) { $r.Data.winnerTeamId } else { $null }
        $status = if ($r.Data.status) { $r.Data.status } else { "SCHEDULED" }
        $allMatches += @{
            Id = $matchId; Round = $round; TeamAId = $tA; TeamBId = $tB
            ScoreA = $sA; ScoreB = $sB; WinnerTeamId = $wId; Status = $status
        }
    } elseif ($matchIds.Count -gt $totalMatchEstimate) { break }
}

if ($allMatches.Count -eq 0) {
    Err "No matches found"
    $manualIds = Read-Host "  Enter match IDs separated by commas"
    if ($manualIds) {
        $manualIds -split ',' | ForEach-Object {
            $allMatches += @{ Id = [int]$_.Trim(); Round = 1; TeamAId = $null; TeamBId = $null; ScoreA = $null; ScoreB = $null; WinnerTeamId = $null; Status = "SCHEDULED" }
        }
    }
}

# Retrieve team names from IDs for display
$teamNames = @{}
foreach ($t in $teams) { $teamNames[$t.Id] = $t.Name }

# ── Step 10: Simulate Matches ────────────────────────────────────────
Banner "MATCH SIMULATION"

$simMatches = @($allMatches | Sort-Object Round, Id)
$remainingMatches = @($simMatches)

while ($remainingMatches.Count -gt 0) {
    Clear-ScreenSafe
    Banner "TOURNAMENT BRACKET"
    Write-Host "  $($fmt.Cyan)$tName$($fmt.Reset)  —  `$$prizePool prize pool"
    Show-Bracket -Matches $simMatches -Teams $teams

    # Find the next match to play (earliest round with PENDING/SCHEDULED status that has 2 teams)
    $nextMatch = $null
    foreach ($m in $remainingMatches) {
        if ($m.Status -ne "COMPLETED" -and $m.TeamAId -and $m.TeamBId) {
            $nextMatch = $m; break
        }
    }

    if (-not $nextMatch) {
        # Find any non-completed match
        foreach ($m in $remainingMatches) {
            if ($m.Status -ne "COMPLETED") { $nextMatch = $m; break }
        }
    }

    if (-not $nextMatch) {
        Ok "All matches completed!"
        break
    }

    $tA = $teamNames[[int]$nextMatch.TeamAId]
    $tB = $teamNames[[int]$nextMatch.TeamBId]
    if (-not $tA) { $tA = "Team #$($nextMatch.TeamAId)" }
    if (-not $tB) { $tB = "Team #$($nextMatch.TeamBId)" }

    $roundLabel = if ($nextMatch.Round -eq $totalRounds) { "FINAL" } elseif ($nextMatch.Round -eq ($totalRounds - 1)) { "SEMI-FINAL" } else { "Round $($nextMatch.Round)" }

    Write-Host "`n  $($fmt.Yellow)$($fmt.Bold)Next Match: $roundLabel$($fmt.Reset)"
    Write-Host "  $($fmt.Magenta)⚔$($fmt.Reset)  $($fmt.Bold)$tA$($fmt.Reset)  vs  $($fmt.Bold)$tB$($fmt.Reset)"
    Write-Host "  $($fmt.Dim)Press Enter to simulate random result...$($fmt.Reset)"
    $null = Read-Host

    # Random scores (no ties)
    $scoreA = Get-Random -Minimum 0 -Maximum 7
    $scoreB = Get-Random -Minimum 0 -Maximum 7
    while ($scoreA -eq $scoreB) { $scoreA = Get-Random -Minimum 0 -Maximum 7 }

    $winnerName = if ($scoreA -gt $scoreB) { $tA } else { $tB }
    $loserName = if ($scoreA -gt $scoreB) { $tB } else { $tA }

    Write-Host "  $($fmt.White)$($fmt.BgGreen) RESULT: $tA $scoreA - $scoreB $tB  →  $winnerName wins! $($fmt.Reset)"

    $r = Call-Api -Method PUT -Endpoint "/api/tournaments/matches/$($nextMatch.Id)/complete" -Body @{
        scoreA = $scoreA
        scoreB = $scoreB
    } -Jwt $PlayerJwt -Label "$winnerName advances"

    # Update match in list
    for ($i = 0; $i -lt $simMatches.Count; $i++) {
        if ($simMatches[$i].Id -eq $nextMatch.Id) {
            $simMatches[$i].ScoreA = $scoreA
            $simMatches[$i].ScoreB = $scoreB
            $simMatches[$i].WinnerTeamId = if ($scoreA -gt $scoreB) { $nextMatch.TeamAId } else { $nextMatch.TeamBId }
            $simMatches[$i].Status = "COMPLETED"
        }
    }
    # Remove from remaining
    $remainingMatches = @($remainingMatches | Where-Object { $_.Id -ne $nextMatch.Id })

    # Re-probe all matches for next-round updates
    Start-Sleep -Milliseconds 200
    Write-Host "  $($fmt.Dim)Refreshing bracket...$($fmt.Reset)"
    $matchIds = @(Get-TournamentMatchIds -TournamentId $tournamentId)
    if ($matchIds.Count -eq 0) { $matchIds = 1..($totalMatchEstimate + 5) }
    foreach ($mid in $matchIds) {
        $r = Call-Api -Method GET -Endpoint "/api/tournaments/matches/$mid" -Jwt $PlayerJwt
        if ($r.Data -and (-not (Get-ApiError $r)) -and (Is-CurrentTournamentMatch $r.Data $tournamentId)) {
            $matchId = if ($r.Data.id) { [long]$r.Data.id } else { [long]$mid }
            $round = if ($r.Data.roundNumber) { [int]$r.Data.roundNumber } else { 1 }
            $tA = if ($r.Data.teamAId) { $r.Data.teamAId } else { $null }
            $tB = if ($r.Data.teamBId) { $r.Data.teamBId } else { $null }
            $sA = $r.Data.scoreA; $sB = $r.Data.scoreB
            $wId = if ($r.Data.winnerTeamId) { $r.Data.winnerTeamId } else { $null }
            $status = if ($r.Data.status) { $r.Data.status } else { "SCHEDULED" }
            $found = $false
            for ($i = 0; $i -lt $simMatches.Count; $i++) {
                if ($simMatches[$i].Id -eq $matchId) {
                    $simMatches[$i].TeamAId = $tA
                    $simMatches[$i].TeamBId = $tB
                    $simMatches[$i].ScoreA = $sA
                    $simMatches[$i].ScoreB = $sB
                    $simMatches[$i].WinnerTeamId = $wId
                    $simMatches[$i].Status = $status
                    $found = $true; break
                }
            }
            if (-not $found) {
                $simMatches += @{ Id = $matchId; Round = $round; TeamAId = $tA; TeamBId = $tB; ScoreA = $sA; ScoreB = $sB; WinnerTeamId = $wId; Status = $status }
                # Check if it should be in remaining
                if ($status -ne "COMPLETED" -and $tA -and $tB) {
                    $already = $false
                    foreach ($rm in $remainingMatches) { if ($rm.Id -eq $matchId) { $already = $true; break } }
                    if (-not $already) { $remainingMatches += $simMatches[-1] }
                }
            }
        } elseif ($matchIds.Count -gt $totalMatchEstimate) { break }
    }
}

# ── Step 11: Wallet & Reward ─────────────────────────────────────────
Banner "REWARD DISTRIBUTION"
$winnerTeamId = $null
$winnerTeam = $null
foreach ($m in $simMatches) {
    if ($m.WinnerTeamId -and $m.WinnerTeamId -ne 0) { $winnerTeamId = $m.WinnerTeamId }
}
if ($winnerTeamId) {
    $winnerTeam = $teams | Where-Object { $_.Id -eq $winnerTeamId } | Select-Object -First 1
}
if (-not $winnerTeam) { $winnerTeam = $teams[0] }

Write-Host "  $($fmt.Yellow)🏆 Champion: $($winnerTeam.Name) (owner: $($winnerTeam.OwnerName))$($fmt.Reset)"

# Create wallet
$walletId = $null
$r = Call-Api -Method POST -Endpoint "/api/wallets" -Body @{ playerId = $winnerTeam.OwnerId } -Jwt $PlayerJwt -Label "Create wallet for $($winnerTeam.OwnerName)"
if ($r.Data -and $r.Data.id) { $walletId = [int]$r.Data.id }
elseif ($r.Status -eq 409 -or ((Get-ApiError $r) -and (Get-ApiError $r) -match "already exists")) {
    Ok "Wallet already exists"
    # Fetch the existing wallet ID
    $wr = Call-Api -Method GET -Endpoint "/api/wallets/player/$($winnerTeam.OwnerId)"
    if ($wr.Data -and $wr.Data.id) { $walletId = [int]$wr.Data.id }
}

# Init reward
$r = Call-Api -Method POST -Endpoint "/api/rewards" -Body @{ tournamentId = $tournamentId; totalAmount = $prizePool } -Jwt $PlayerJwt -Label "Initialize reward"
$rewardId = $null
if ($r.Data -and $r.Data.id) { $rewardId = [int]$r.Data.id }
elseif ($r.Data -and $r.Data.rewardId) { $rewardId = [int]$r.Data.rewardId }

# Distribute
if ($rewardId) {
    $r = Call-Api -Method POST -Endpoint "/api/rewards/distribute" -Body @{ rewardId = $rewardId; winnerId = $winnerTeam.OwnerId } -Jwt $PlayerJwt -Label "Distribute `$$prizePool to $($winnerTeam.OwnerName)"
    if ($r.Status -eq 200) { Ok "Reward distributed!" }
    else { Warn "Distribution issue: $(Get-ApiError $r)" }
}

# ── Final Bracket ────────────────────────────────────────────────────
Clear-ScreenSafe
Banner "TOURNAMENT COMPLETE!"
Write-Host "  $($fmt.Cyan)$tName  |  `$$prizePool prize pool$($fmt.Reset)"
Show-Bracket -Matches $simMatches -Teams $teams

Write-Host @"

  $($fmt.Bold)Champion:$($fmt.Reset)  $($fmt.Yellow)$($winnerTeam.Name)$($fmt.Reset)  (owned by $($winnerTeam.OwnerName))
  $($fmt.Bold)Total Players:$($fmt.Reset) $($allPlayers.Count)
  $($fmt.Bold)Total Teams:$($fmt.Reset) $($teams.Count)
  $($fmt.Bold)Matches Played:$($fmt.Reset) $(@($simMatches | Where-Object { $_.Status -eq "COMPLETED" }).Count)

  $($fmt.Dim)API calls shown throughout. Verify at:
    Tournament: $BaseUrl/api/tournaments/$tournamentId
    Eureka:     http://localhost:8761$($fmt.Reset)

"@

# ── Cleanup ──────────────────────────────────────────────────────────
Write-Host "  $($fmt.Yellow)Wipe all data created during this simulation?$($fmt.Reset)"
Write-Host "  This deletes players, teams, tournament, matches, wallets, and rewards"
Write-Host "  from all three databases (player_db, tournament_db, reward_db)."
$cleanup = Read-Host "  Proceed? (y/N)"

if ($cleanup -eq "y" -or $cleanup -eq "Y") {
    Banner "CLEANING UP DATA"

    $allPlayerIds = $allPlayers | ForEach-Object { $_.Id }
    $allTeamIds = $teams | ForEach-Object { $_.Id }
    $playerIdList = $allPlayerIds -join ", "
    $teamIdList = $allTeamIds -join ", "

    Write-Host "  $($fmt.Dim)Cleaning tournament_db...$($fmt.Reset)"

    # tournament_db — use db-qualified names to avoid reserved-word quoting
    if ($tournamentId) {
        Invoke-Mysql -Container "mysql-tournament" -Db "tournament_db" -Sql "DELETE FROM ``match`` WHERE tournament_id = $tournamentId" | Out-Null
        Invoke-Mysql -Container "mysql-tournament" -Db "tournament_db" -Sql "DELETE FROM tournament_db.bracket_round WHERE tournament_id = $tournamentId" | Out-Null
        Invoke-Mysql -Container "mysql-tournament" -Db "tournament_db" -Sql "DELETE FROM tournament_db.tournament_team WHERE tournament_id = $tournamentId" | Out-Null
        Invoke-Mysql -Container "mysql-tournament" -Db "tournament_db" -Sql "DELETE FROM tournament_db.tournament WHERE id = $tournamentId" | Out-Null
    }
    if ($teamIdList) {
        Invoke-Mysql -Container "mysql-tournament" -Db "tournament_db" -Sql "DELETE FROM tournament_db.tournament_team WHERE team_id IN ($teamIdList)" | Out-Null
    }
    Invoke-Mysql -Container "mysql-tournament" -Db "tournament_db" -Sql "ALTER TABLE ``match`` AUTO_INCREMENT = 1" | Out-Null
    Invoke-Mysql -Container "mysql-tournament" -Db "tournament_db" -Sql "ALTER TABLE tournament_db.bracket_round AUTO_INCREMENT = 1" | Out-Null
    Invoke-Mysql -Container "mysql-tournament" -Db "tournament_db" -Sql "ALTER TABLE tournament_db.tournament_team AUTO_INCREMENT = 1" | Out-Null
    Invoke-Mysql -Container "mysql-tournament" -Db "tournament_db" -Sql "ALTER TABLE tournament_db.tournament AUTO_INCREMENT = 1" | Out-Null
    Ok "tournament_db cleaned"

    Write-Host "  $($fmt.Dim)Cleaning reward_db...$($fmt.Reset)"
    if ($rewardId) {
        Invoke-Mysql -Container "mysql-reward" -Db "reward_db" -Sql "DELETE FROM reward_db.reward_distribution WHERE reward_id = $rewardId" | Out-Null
        Invoke-Mysql -Container "mysql-reward" -Db "reward_db" -Sql "DELETE FROM reward_db.reward WHERE id = $rewardId" | Out-Null
    }
    if ($walletId) {
        Invoke-Mysql -Container "mysql-reward" -Db "reward_db" -Sql "DELETE FROM ``transaction`` WHERE wallet_id = $walletId" | Out-Null
        Invoke-Mysql -Container "mysql-reward" -Db "reward_db" -Sql "DELETE FROM reward_db.wallet WHERE id = $walletId" | Out-Null
    }
    if ($playerIdList) {
        Invoke-Mysql -Container "mysql-reward" -Db "reward_db" -Sql "DELETE FROM reward_db.wallet WHERE player_id IN ($playerIdList)" | Out-Null
        Invoke-Mysql -Container "mysql-reward" -Db "reward_db" -Sql "DELETE FROM reward_db.reward_distribution WHERE player_id IN ($playerIdList)" | Out-Null
    }
    Ok "reward_db cleaned"

    Write-Host "  $($fmt.Dim)Cleaning player_db...$($fmt.Reset)"
    if ($teamIdList) {
        Invoke-Mysql -Container "mysql-player" -Db "player_db" -Sql "DELETE FROM player_db.team_member WHERE team_id IN ($teamIdList)" | Out-Null
    }
    if ($playerIdList) {
        Invoke-Mysql -Container "mysql-player" -Db "player_db" -Sql "DELETE FROM player_db.team_member WHERE player_id IN ($playerIdList)" | Out-Null
        Invoke-Mysql -Container "mysql-player" -Db "player_db" -Sql "DELETE FROM player_db.player_stats WHERE player_id IN ($playerIdList)" | Out-Null
        Invoke-Mysql -Container "mysql-player" -Db "player_db" -Sql "DELETE FROM player_db.team WHERE owner_id IN ($playerIdList)" | Out-Null
    }
    if ($teamIdList) {
        Invoke-Mysql -Container "mysql-player" -Db "player_db" -Sql "DELETE FROM player_db.team WHERE id IN ($teamIdList)" | Out-Null
    }
    if ($playerIdList) {
        Invoke-Mysql -Container "mysql-player" -Db "player_db" -Sql "DELETE FROM player_db.player WHERE id IN ($playerIdList)" | Out-Null
    }
    Invoke-Mysql -Container "mysql-player" -Db "player_db" -Sql "ALTER TABLE player_db.team_member AUTO_INCREMENT = 1" | Out-Null
    Invoke-Mysql -Container "mysql-player" -Db "player_db" -Sql "ALTER TABLE player_db.player_stats AUTO_INCREMENT = 1" | Out-Null
    Invoke-Mysql -Container "mysql-player" -Db "player_db" -Sql "ALTER TABLE player_db.team AUTO_INCREMENT = 1" | Out-Null
    Invoke-Mysql -Container "mysql-player" -Db "player_db" -Sql "ALTER TABLE player_db.player AUTO_INCREMENT = 1" | Out-Null
    Ok "player_db cleaned"

    Write-Host "  $($fmt.Green)All simulation data removed.$($fmt.Reset)"
}
else { Write-Host "  $($fmt.Dim)Cleanup skipped. Data preserved.$($fmt.Reset)" }

Pause-BeforeExit
