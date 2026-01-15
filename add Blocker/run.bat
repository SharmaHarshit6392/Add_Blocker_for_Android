@echo off
setlocal enabledelayedexpansion

REM Check if running as administrator
net session >nul 2>&1
if %errorLevel% neq 0 (
    echo.
    echo [WARNING] Re-launching with Administrator privileges...
    echo.
    REM Re-launch as administrator
    powershell -Command "Start-Process cmd -ArgumentList '/c %~f0' -Verb RunAs"
    exit /b
)

cls
echo ╔════════════════════════════════════════════════════╗
echo ║        CYBER AD BLOCKER - SECURE VERSION           ║
echo ║     Maximum Protection ^& Authentication Enabled     ║
echo ╚════════════════════════════════════════════════════╝
echo.
echo [OK] Running as Administrator
echo.
echo [INFO] Starting Cyber Ad Blocker...
echo [INFO] Default Login: Username = Harshit, Password = admin123
echo.

java --module-path "C:\Program Files\Java\javafx-sdk-21.0.9\lib" --add-modules javafx.controls -cp bin App

if %errorLevel% neq 0 (
    echo.
    echo [ERROR] Application failed to start!
    echo [ERROR] Make sure Java 21+ and JavaFX are installed.
    echo.
)

pause
