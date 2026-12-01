param(
    [Parameter(Position = 0)]
    [ValidateSet("start", "stop", "log", "status", "build-cc", "build-ci")]
    [string]$Command = "log"
)

$PidFile = "$PSScriptRoot\logs\app.pid"
$LogFile = "$PSScriptRoot\logs\app.log"

function Start-Server {
    if (Test-Path $PidFile) {
        $existingPid = Get-Content $PidFile
        if (Get-Process -Id $existingPid -ErrorAction SilentlyContinue) {
            Write-Host "Server is already running (PID $existingPid)" -ForegroundColor Yellow
            return
        }
    }

    New-Item -ItemType Directory -Force -Path "$PSScriptRoot\logs" | Out-Null

    $proc = Start-Process -FilePath ".\mvnw.cmd" `
        -ArgumentList "spring-boot:run" `
        -WorkingDirectory $PSScriptRoot `
        -RedirectStandardOutput "logs\mvn.log" `
        -RedirectStandardError "logs\mvn-err.log" `
        -PassThru -NoNewWindow

    $proc.Id | Out-File -FilePath $PidFile -Encoding utf8
    Write-Host "Server started (PID $($proc.Id))" -ForegroundColor Green
    Write-Host "Log: $LogFile"
    Write-Host "Run './server.ps1 log' to tail the log"
}

function Get-SavedPid {
    $raw = (Get-Content $PidFile -ErrorAction SilentlyContinue).Trim()
    if (-not $raw) { return $null }
    return $raw
}

function Stop-Server {
    # Kill Java process on port 8080 (any TCP state)
    $javaPid = (Get-NetTCPConnection -LocalPort 8080 -ErrorAction SilentlyContinue).OwningProcess | Select-Object -First 1
    if ($javaPid) {
        Stop-Process -Id $javaPid -Force -ErrorAction SilentlyContinue
        Write-Host "Java process stopped (PID $javaPid)" -ForegroundColor Red
    }

    # Kill the Maven wrapper process saved in PID file
    if (Test-Path $PidFile) {
        $targetPid = Get-SavedPid
        if ($targetPid) {
            $proc = Get-Process -Id $targetPid -ErrorAction SilentlyContinue
            if ($proc) {
                Stop-Process -Id $targetPid -Force -ErrorAction SilentlyContinue
                Write-Host "Server stopped (PID $targetPid)" -ForegroundColor Red
            }
        }
        Remove-Item $PidFile -ErrorAction SilentlyContinue
    }

    if (-not $javaPid -and -not (Test-Path $PidFile)) {
        Write-Host "No running server found." -ForegroundColor Yellow
    }
}

function Show-Status {
    if (-not (Test-Path $PidFile)) {
        Write-Host "Status: STOPPED" -ForegroundColor Red
        return
    }

    $targetPid = Get-SavedPid
    if (-not $targetPid) {
        Write-Host "Status: STOPPED (empty PID file)" -ForegroundColor Yellow
        Remove-Item $PidFile -ErrorAction SilentlyContinue
        return
    }

    $proc = Get-Process -Id $targetPid -ErrorAction SilentlyContinue
    if ($proc) {
        Write-Host "Status: RUNNING (PID $targetPid)" -ForegroundColor Green
    } else {
        Write-Host "Status: STOPPED (stale PID file)" -ForegroundColor Yellow
        Remove-Item $PidFile -ErrorAction SilentlyContinue
    }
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
    "status"   { Show-Status }
    "log"      { Tail-Log }
    "build-cc" { Build-CC }
    "build-ci" { Build-CI }
}
