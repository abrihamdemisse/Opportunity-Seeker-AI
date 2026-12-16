# Stops the Opportunity Seeker app and the local PostgreSQL database.
$ErrorActionPreference = "Continue"
$root = Split-Path -Parent $PSScriptRoot

& powershell.exe -NoProfile -ExecutionPolicy Bypass -File (Join-Path $root "scripts\stop-app.ps1")
& powershell.exe -NoProfile -ExecutionPolicy Bypass -File (Join-Path $root "scripts\stop-db.ps1")
