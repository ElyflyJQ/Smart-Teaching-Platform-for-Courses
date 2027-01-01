#requires -Version 5.1
<#
.SYNOPSIS
  Start the packaged course-platform jar on this computer.
.DESCRIPTION
  Default: load project-root .env into this process and run with that profile (local when configured).
  -Shell : force the database-free shell profile and ignore .env.
  -Build : run scripts/build.ps1 first (requires Node/npm and JDK 17).
  Secrets are only loaded into the current process. Values are never printed.
#>
[CmdletBinding()]
param(
    [switch]$Shell,
    [switch]$Build
)

$ErrorActionPreference = 'Stop'
$root = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))

if ($Build) {
    & (Join-Path $PSScriptRoot 'build.ps1')
    if ($LASTEXITCODE -ne 0) { throw "Build failed with exit code $LASTEXITCODE" }
}

$envFile = Join-Path $root '.env'
if ($Shell) {
    [Environment]::SetEnvironmentVariable('SPRING_PROFILES_ACTIVE', 'shell', 'Process')
    Write-Host '[start] Using shell profile: no database, placeholder pages/APIs only.'
} elseif (Test-Path -LiteralPath $envFile) {
    foreach ($rawLine in Get-Content -LiteralPath $envFile -Encoding UTF8) {
        $line = $rawLine.Trim()
        if (-not $line -or $line.StartsWith('#')) { continue }
        $eq = $line.IndexOf('=')
        if ($eq -lt 1) { continue }
        $name = $line.Substring(0, $eq).Trim()
        $value = $line.Substring($eq + 1).Trim()
        if ($value.Length -ge 2 -and (
            ($value.StartsWith('"') -and $value.EndsWith('"')) -or
            ($value.StartsWith("'") -and $value.EndsWith("'"))
        )) {
            $value = $value.Substring(1, $value.Length - 2)
        }
        [Environment]::SetEnvironmentVariable($name, $value, 'Process')
    }
    if (-not [Environment]::GetEnvironmentVariable('SPRING_PROFILES_ACTIVE', 'Process')) {
        [Environment]::SetEnvironmentVariable('SPRING_PROFILES_ACTIVE', 'local', 'Process')
    }
    Write-Host '[start] Loaded .env into current process (values hidden).'
} else {
    [Environment]::SetEnvironmentVariable('SPRING_PROFILES_ACTIVE', 'shell', 'Process')
    Write-Warning '.env not found. Falling back to shell preview. Copy .env.example to .env for local MySQL mode.'
}

$jar = Join-Path $root 'backend\target\course-platform.jar'
if (-not (Test-Path -LiteralPath $jar)) {
    throw "JAR not found: $jar`nRun .\scripts\build.ps1 or .\scripts\start.ps1 -Build first."
}

$port = if ($env:SERVER_PORT) { $env:SERVER_PORT } else { '8081' }
$profile = if ($env:SPRING_PROFILES_ACTIVE) { $env:SPRING_PROFILES_ACTIVE } else { 'shell' }

# Friendly check before Spring Boot starts: avoid a long stack trace when the app is already running.
$probe = New-Object System.Net.Sockets.TcpClient
try {
    $pending = $probe.BeginConnect('127.0.0.1', [int]$port, $null, $null)
    if ($pending.AsyncWaitHandle.WaitOne(300, $false) -and $probe.Connected) {
        Write-Host "[start] Port $port is already in use. If this project is already running, open http://localhost:$port instead. To restart, stop the old Java process first." -ForegroundColor Yellow
        exit 1
    }
} catch {
    # No listener on 127.0.0.1: continue and let Spring Boot bind the port.
} finally {
    $probe.Close()
}

Write-Host "[start] profile=$profile port=$port jar=$jar" -ForegroundColor Cyan
Write-Host "[start] Open http://localhost:$port after startup. Press Ctrl+C to stop."

Push-Location $root
try {
    & java -jar $jar
    if ($LASTEXITCODE -ne 0) { throw "Application exited with code $LASTEXITCODE" }
} finally {
    Pop-Location
}
