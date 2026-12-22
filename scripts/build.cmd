@echo off
rem Windows build entry: runs build.ps1 with a per-process execution-policy bypass.
rem Usage: scripts\build.cmd   or   scripts\build.cmd -SkipInstall
setlocal
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0build.ps1" %*
exit /b %ERRORLEVEL%
