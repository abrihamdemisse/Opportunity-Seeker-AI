# Starts PostgreSQL (if needed) and the Opportunity Seeker app.
# Run from VS Code: Terminal -> Run Task -> "Start Opportunity Seeker (DB + app)".
$ErrorActionPreference = "Continue"

$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$javaHome = Join-Path $root ".tools\jdk-21.0.13.1+2"
$mavenHome = Join-Path $root ".tools\apache-maven-3.9.9"
$pgBin = Join-Path $root ".tools\pgsql\bin"
$pgData = Join-Path $root ".tools\pgdata"
$pgLog = Join-Path $root ".tools\pg.log"

# 1. Start PostgreSQL when it is not already running.
& "$pgBin\pg_isready.exe" -h 127.0.0.1 -p 5432 *> $null
if ($LASTEXITCODE -ne 0) {
    Write-Host "Starting PostgreSQL..."
    $pgCtl = Join-Path $pgBin "pg_ctl.exe"
    Start-Process -FilePath $pgCtl -ArgumentList @("-D", "`"$pgData`"", "-l", "`"$pgLog`"", "start") -WindowStyle Hidden
    for ($i = 0; $i -lt 40; $i++) {
        Start-Sleep -Milliseconds 500
        & "$pgBin\pg_isready.exe" -h 127.0.0.1 -p 5432 *> $null
        if ($LASTEXITCODE -eq 0) { break }
    }
}
& "$pgBin\pg_isready.exe" -h 127.0.0.1 -p 5432 *> $null
if ($LASTEXITCODE -ne 0) {
    Write-Host "PostgreSQL did not start. Check .tools\pg.log"
    exit 1
}
Write-Host "PostgreSQL is running on 127.0.0.1:5432."

# 2. Use the Java 21 and Maven that are inside the project folder.
$env:JAVA_HOME = $javaHome
$env:Path = "$javaHome\bin;$mavenHome\bin;$env:Path"

# 3. Load settings from .env (if present) so keys only need to be set once.
if (Test-Path (Join-Path $root ".env")) {
    Get-Content (Join-Path $root ".env") | ForEach-Object {
        $line = $_.Trim()
        if ($line -and -not $line.StartsWith("#")) {
            $parts = $line -split "=", 2
            if ($parts.Length -eq 2) {
                $name = $parts[0].Trim()
                $value = $parts[1].Trim()
                if ($value.StartsWith('"') -and $value.EndsWith('"')) { $value = $value.Substring(1, $value.Length - 2) }
                [Environment]::SetEnvironmentVariable($name, $value, "Process")
            }
        }
    }
}

# 4. Defaults for anything not set in .env or the environment.
if (-not $env:PORT) { $env:PORT = "8080" }
if (-not $env:DB_URL) { $env:DB_URL = "jdbc:postgresql://127.0.0.1:5432/opportunity_seeker" }
if (-not $env:DB_USERNAME) { $env:DB_USERNAME = "opportunity" }
if (-not $env:DB_PASSWORD) { $env:DB_PASSWORD = "opportunity" }
if (-not $env:SEARCH_PROVIDER) { $env:SEARCH_PROVIDER = "exa" }
if (-not $env:AI_ENABLED) { $env:AI_ENABLED = "true" }
if (-not $env:AI_BASE_URL) { $env:AI_BASE_URL = "https://api.groq.com/openai/v1" }
if (-not $env:AI_MODEL) { $env:AI_MODEL = "openai/gpt-oss-20b" }

# 5. Stop with a clear message when the app is already running on the port.
try {
    $client = New-Object System.Net.Sockets.TcpClient
    $client.Connect("127.0.0.1", 8080)
    $client.Close()
    Write-Host "The app is already running at http://localhost:8080."
    Write-Host "Stop that app first (Ctrl+C in its terminal), then run this task again."
    exit 0
} catch { }

# 6. Start the app. Press Ctrl+C in this terminal to stop it.
#    The database keeps running after the app stops.
Write-Host "Starting the app at http://localhost:8080 ..."
Write-Host "Press Ctrl+C to stop the app."
& "$mavenHome\bin\mvn.cmd" -B -ntp spring-boot:run
