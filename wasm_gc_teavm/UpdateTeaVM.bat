@echo off
title Update TeaVM
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0tools\UpdateTeaVM.ps1" %*
set EXITCODE=%ERRORLEVEL%
pause
exit /b %EXITCODE%
