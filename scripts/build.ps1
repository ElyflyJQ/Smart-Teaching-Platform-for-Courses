#requires -Version 5.1
<#
.SYNOPSIS
  Build the Vue frontend, embed its dist into Spring Boot, and create the executable jar.
.DESCRIPTION
  Run from any directory:
    .\scripts\build.ps1                 # npm ci + npm run build + .\mvnw.cmd clean package
    .\scripts\build.ps1 -SkipInstall    # reuse existing node_modules, skip npm ci
  Requirements: Node.js/npm on PATH, JDK 17 on PATH. Maven Wrapper downloads Maven 3.9.12 on first use.
#>
[CmdletBinding()]
param(
    [switch]$SkipInstall
)

$ErrorActionPreference = 'Continue'
$root = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$frontend = Join-Path $root 'frontend'
$backend = Join-Path $root 'backend'

Write-Host '[build 1/3] Frontend dependencies and production build' -ForegroundColor Cyan
Push-Location $frontend
try {
    if (-not $SkipInstall) {
        & npm.cmd ci --no-audit --no-fund
        if ($LASTEXITCODE -ne 0) { throw "npm ci failed with exit code $LASTEXITCODE" }
    } elseif (-not (Test-Path -LiteralPath (Join-Path $frontend 'node_modules'))) {
        throw 'node_modules is missing. Run npm install first or omit -SkipInstall.'
    }
    # Remove dist explicitly first; Windows PowerShell 5 reads this script as ANSI, so keep this file ASCII-only.
    $dist = Join-Path $frontend 'dist'
    if (Test-Path -LiteralPath $dist) {
        Remove-Item -LiteralPath $dist -Recurse -Force
        if (Test-Path -LiteralPath $dist) { throw "Could not clean old frontend dist: $dist" }
    }
    & npm.cmd run build
    if ($LASTEXITCODE -ne 0) { throw "Frontend build failed with exit code $LASTEXITCODE" }
} finally {
    Pop-Location
}

Write-Host '[build 2/3] Backend tests + executable jar' -ForegroundColor Cyan
Push-Location $backend
try {
    & (Join-Path $backend 'mvnw.cmd') -B clean package
    if ($LASTEXITCODE -ne 0) { throw "Maven build failed with exit code $LASTEXITCODE" }
} finally {
    Pop-Location
}

$jar = Join-Path $backend 'target\course-platform.jar'
if (-not (Test-Path -LiteralPath $jar)) { throw "Expected artifact was not produced: $jar" }
Write-Host "[build 3/3] Done: $jar" -ForegroundColor Green
Write-Host 'Start: .\scripts\start.ps1 -Shell (preview) or .\scripts\start.ps1 (after configuring .env).'
