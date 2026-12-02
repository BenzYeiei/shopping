param(
    [Parameter(Position = 0)]
    [ValidateSet("start", "stop", "reload", "status", "log", "deploy")]
    [string]$Command = "status"
)

$ScriptDir    = $PSScriptRoot
$ConfigFile   = "$ScriptDir\nginx.conf"
$FrontendRoot = "$ScriptDir\..\store-shop"

function Find-NginxExe {
    $candidates = @(
        "W:\nginx-1.31.10\nginx.exe",
        "$ScriptDir\nginx.exe",
        "C:\nginx\nginx.exe",
        "C:\ProgramData\chocolatey\lib\nginx\tools\nginx\nginx.exe",
        "$env:USERPROFILE\scoop\apps\nginx\current\nginx.exe"
    )
    foreach ($path in $candidates) {
        if (Test-Path $path) { return $path }
    }
    return $null
}

function Get-NginxExe {
    $exe = Find-NginxExe
    if (-not $exe) {
        Write-Host "nginx.exe not found. Install nginx first:" -ForegroundColor Red
        Write-Host "  choco install nginx" -ForegroundColor Yellow
        Write-Host "  scoop install nginx" -ForegroundColor Yellow
        exit 1
    }
    return $exe
}

function Get-NginxDir {
    Split-Path (Get-NginxExe) -Parent
}

function Get-NginxPid {
    (Get-NetTCPConnection -LocalPort 80 -ErrorAction SilentlyContinue).OwningProcess | Select-Object -First 1
}

function Copy-NginxConfig {
    $confDir = "$(Get-NginxDir)\conf"
    Copy-Item -Path $ConfigFile -Destination "$confDir\nginx.conf" -Force
}

function Print-NginxStatus {
    $pid80 = Get-NginxPid
    $proc  = if ($pid80) { Get-Process -Id $pid80 -ErrorAction SilentlyContinue } else { $null }

    if ($proc) {
        Write-Host "  nginx  : RUNNING (PID $pid80, port 80)" -ForegroundColor Green
    } else {
        Write-Host "  nginx  : STOPPED (port 80 not in use)" -ForegroundColor Red
    }
}

function Start-Nginx {
    $pid80 = Get-NginxPid
    if ($pid80) {
        Write-Host "nginx is already running:" -ForegroundColor Yellow
        Print-NginxStatus
        return
    }

    $exe = Get-NginxExe
    $dir = Get-NginxDir

    Copy-NginxConfig
    Write-Host "Config copied." -ForegroundColor Cyan

    Start-Process -FilePath $exe -WorkingDirectory $dir -WindowStyle Hidden

    Start-Sleep -Milliseconds 500
    Write-Host "nginx status:" -ForegroundColor Cyan
    Print-NginxStatus
}

function Stop-Nginx {
    $procs = Get-Process -Name nginx -ErrorAction SilentlyContinue
    if (-not $procs) {
        Write-Host "No running nginx found." -ForegroundColor Yellow
        return
    }

    $procs | ForEach-Object {
        Stop-Process -Id $_.Id -Force -ErrorAction SilentlyContinue
        Write-Host "  nginx  : STOPPED (PID $($_.Id))" -ForegroundColor Red
    }
}

function Reload-Nginx {
    $pid80 = Get-NginxPid
    if (-not $pid80) {
        Write-Host "nginx is not running. Use start instead." -ForegroundColor Yellow
        return
    }

    $exe = Get-NginxExe
    $dir = Get-NginxDir

    Copy-NginxConfig
    Write-Host "Config copied." -ForegroundColor Cyan

    Start-Process -FilePath $exe -ArgumentList "-s reload" -WorkingDirectory $dir -WindowStyle Hidden -Wait
    Write-Host "  nginx  : RELOADED (PID $pid80)" -ForegroundColor Green
}

function Status-Nginx {
    Write-Host "nginx status:" -ForegroundColor Cyan
    Print-NginxStatus
    Write-Host ""
    Write-Host "  exe    : $(Find-NginxExe)" -ForegroundColor DarkGray
    Write-Host "  config : $ConfigFile" -ForegroundColor DarkGray
}

function Log-Nginx {
    $logFile = "$(Get-NginxDir)\logs\error.log"
    if (-not (Test-Path $logFile)) {
        Write-Host "Log file not found: $logFile" -ForegroundColor Yellow
        Write-Host "Run './nginx.ps1 start' first"
        return
    }
    Write-Host "Tailing $logFile (Ctrl+C to stop)" -ForegroundColor Cyan
    Get-Content -Path $logFile -Wait -Tail 50
}

function Deploy-Frontend {
    Write-Host "Building Angular..." -ForegroundColor Cyan
    Push-Location "$FrontendRoot"
    & npm run build
    $exitCode = $LASTEXITCODE
    Pop-Location

    if ($exitCode -ne 0) {
        Write-Host "Build failed." -ForegroundColor Red
        return
    }

    Write-Host "Build complete." -ForegroundColor Green
    Write-Host "  output : $FrontendRoot\dist\store-shop\browser" -ForegroundColor DarkGray

    $pid80 = Get-NginxPid
    if ($pid80) {
        Write-Host "nginx is running -- static files updated, no reload needed." -ForegroundColor Cyan
    }
}

switch ($Command) {
    "start"  { Start-Nginx }
    "stop"   { Stop-Nginx }
    "reload" { Reload-Nginx }
    "status" { Status-Nginx }
    "log"    { Log-Nginx }
    "deploy" { Deploy-Frontend }
}
