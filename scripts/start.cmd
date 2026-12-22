@echo off
rem Windows start entry: runs start.ps1 with a per-process execution-policy bypass.
rem Usage: scripts\start.cmd -Shell   or   scripts\start.cmd   (optionally add -Build)
setlocal
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0start.ps1" %*
exit /b %ERRORLEVEL%
