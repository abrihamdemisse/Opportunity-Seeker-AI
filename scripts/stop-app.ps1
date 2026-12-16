# Stops the Opportunity Seeker app on the configured port and its Maven runner.
$root = Split-Path -Parent $PSScriptRoot
$port = 8080
if ($env:PORT) { $port = [int]$env:PORT }

$pids = New-Object System.Collections.Generic.HashSet[int]

# 1. The process that listens on the app port.
Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue |
    Where-Object { $_.OwningProcess -gt 0 } |
    ForEach-Object { [void]$pids.Add([int]$_.OwningProcess) }

# 2. The Maven runner (mvn spring-boot:run) started from this project folder.
Get-CimInstance Win32_Process -Filter "Name = 'java.exe' OR Name = 'mvn.cmd' OR Name = 'cmd.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -and ($_.CommandLine -like "*$root*") -and ($_.CommandLine -like "*spring-boot:run*" -or $_.CommandLine -like "*OpportunitySeeker*") } |
    ForEach-Object { [void]$pids.Add([int]$_.ProcessId) }

if ($pids.Count -eq 0) {
    Write-Host "The app is not running on port $port."
    exit 0
}

foreach ($id in $pids) {
    Write-Host "Stopping app process $id ..."
    & taskkill.exe /PID $id /T /F *> $null
}

Start-Sleep -Milliseconds 800
Write-Host "The app is stopped on port $port."
