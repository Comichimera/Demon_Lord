@echo off
powershell -ExecutionPolicy Bypass -File "%~dp0increment_build.ps1"
echo.
call "%~dp0gradlew.bat" release
pause
