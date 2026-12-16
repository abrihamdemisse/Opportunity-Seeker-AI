# Stops the local PostgreSQL that is inside the project folder.
$root = Split-Path -Parent $PSScriptRoot
$pgBin = Join-Path $root ".tools\pgsql\bin"
$pgData = Join-Path $root ".tools\pgdata"

& "$pgBin\pg_ctl.exe" -D $pgData stop
