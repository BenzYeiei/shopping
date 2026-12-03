param(
    [Parameter(Position = 0)]
    [ValidateSet("start", "stop", "restart", "log", "status", "build-cc", "build-ci")]
    [string]$Command = "log"
)

$PidFile = "$PSScriptRoot\logs\app.pid"
$LogFile = "$PSScriptRoot\logs\app.log"

function Get-SavedPid {
    $raw = [string](Get-Content $PidFile -ErrorAction SilentlyContinue)
    if (-not $raw) { return $null }
    return $raw
}

function Get-JavaPid {
    (Get-NetTCPConnection -LocalPort 8080 -ErrorAction SilentlyContinue).OwningProcess | Select-Object -First 1
}

function Show-ProcessStatus {
    $mvnPid  = Get-SavedPid
    $javaPid = Get-JavaPid

    $mvnProc  = if ($mvnPid)  { Get-Process -Id $mvnPid  -ErrorAction SilentlyContinue } else { $null }
    $javaProc = if ($javaPid) { Get-Process -Id $javaPid -ErrorAction SilentlyContinue } else { $null }

    if ($mvnProc) {
        Write-Host "  Maven  : RUNNING (PID $mvnPid)"  -ForegroundColor Green
    } else {
        Write-Host "  Maven  : STOPPED" -ForegroundColor Red
        if ($mvnPid) { Remove-Item $PidFile -ErrorAction SilentlyContinue }
    }

    if ($javaProc) {
        Write-Host "  Java   : RUNNING (PID $javaPid, port 8080)" -ForegroundColor Green
    } else {
        Write-Host "  Java   : STOPPED (port 8080 not in use)" -ForegroundColor Red
    }
}

function Start-Server {
    # kill ทุก process ที่ค้างอยู่บน port 8080 ก่อน start ใหม่
    $pids = (Get-NetTCPConnection -LocalPort 8080 -ErrorAction SilentlyContinue).OwningProcess |
            Sort-Object -Unique
    foreach ($p in $pids) {
        Stop-Process -Id $p -Force -ErrorAction SilentlyContinue
        Write-Host "  Java   : killed stale process (PID $p)" -ForegroundColor Yellow
    }
    if ($pids.Count -gt 0) { Start-Sleep -Milliseconds 500 }

    if (Test-Path $PidFile) {
        $existingPid = Get-SavedPid
        if ($existingPid) {
            $proc = Get-Process -Id $existingPid -ErrorAction SilentlyContinue
            if ($proc) {
                Stop-Process -Id $existingPid -Force -ErrorAction SilentlyContinue
                Write-Host "  Maven  : killed stale process (PID $existingPid)" -ForegroundColor Yellow
            }
        }
        Remove-Item $PidFile -ErrorAction SilentlyContinue
    }

    New-Item -ItemType Directory -Force -Path "$PSScriptRoot\logs" | Out-Null

    $proc = Start-Process -FilePath ".\mvnw.cmd" `
        -ArgumentList "spring-boot:run" `
        -WorkingDirectory $PSScriptRoot `
        -RedirectStandardOutput "logs\mvn.log" `
        -RedirectStandardError "logs\mvn-err.log" `
        -PassThru -WindowStyle Hidden

    $proc.Id | Out-File -FilePath $PidFile -Encoding utf8
    Write-Host "Server starting..." -ForegroundColor Green
    Write-Host "  Maven  : RUNNING (PID $($proc.Id))" -ForegroundColor Green
    Write-Host "  Java   : starting (check with './server.ps1 status')" -ForegroundColor Yellow
    Write-Host "Log: $LogFile"
}

function Kill-Port8080 {
    $pids = (Get-NetTCPConnection -LocalPort 8080 -ErrorAction SilentlyContinue).OwningProcess |
            Sort-Object -Unique
    foreach ($p in $pids) {
        Stop-Process -Id $p -Force -ErrorAction SilentlyContinue
        Write-Host "  Java   : STOPPED (PID $p)" -ForegroundColor Red
    }
    return ($pids.Count -gt 0)
}

function Stop-Server {
    $stopped = $false

    if (Kill-Port8080) { $stopped = $true }

    if (Test-Path $PidFile) {
        $targetPid = Get-SavedPid
        if ($targetPid) {
            $proc = Get-Process -Id $targetPid -ErrorAction SilentlyContinue
            if ($proc) {
                Stop-Process -Id $targetPid -Force -ErrorAction SilentlyContinue
                Write-Host "  Maven  : STOPPED (PID $targetPid)" -ForegroundColor Red
                $stopped = $true
            }
        }
        Remove-Item $PidFile -ErrorAction SilentlyContinue
    }

    if (-not $stopped) {
        Write-Host "No running server found." -ForegroundColor Yellow
    }
}

function Show-Status {
    Write-Host "Server status:" -ForegroundColor Cyan
    Show-ProcessStatus
}

function Tail-Log {
    if (-not (Test-Path $LogFile)) {
        Write-Host "Log file not found: $LogFile" -ForegroundColor Yellow
        Write-Host "Run './server.ps1 start' first"
        return
    }
    Write-Host "Tailing $LogFile (Ctrl+C to stop)" -ForegroundColor Cyan
    Get-Content -Path $LogFile -Wait -Tail 50
}

function Build-CC {
    Write-Host "Running clean compile..." -ForegroundColor Cyan
    & "$PSScriptRoot\mvnw.cmd" clean compile
}

function Build-CI {
    Write-Host "Running clean install..." -ForegroundColor Cyan
    & "$PSScriptRoot\mvnw.cmd" clean install
}

switch ($Command) {
    "start"    { Start-Server }
    "stop"     { Stop-Server }
    "restart"  { Stop-Server; Start-Sleep -Milliseconds 500; Start-Server }
    "status"   { Show-Status }
    "log"      { Tail-Log }
    "build-cc" { Build-CC }
    "build-ci" { Build-CI }
}
