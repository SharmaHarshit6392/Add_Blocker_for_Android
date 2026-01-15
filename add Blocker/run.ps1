#!/usr/bin/env powershell

# Cyber Ad Blocker - PowerShell Launch Script
# This script automatically requests Administrator privileges

Write-Host ""
Write-Host "╔════════════════════════════════════════════════════╗" -ForegroundColor Cyan
Write-Host "║        CYBER AD BLOCKER - SECURE VERSION           ║" -ForegroundColor Cyan
Write-Host "║     Maximum Protection & Authentication Enabled     ║" -ForegroundColor Cyan
Write-Host "╚════════════════════════════════════════════════════╝" -ForegroundColor Cyan
Write-Host ""

# Check if running as administrator
$isAdmin = ([Security.Principal.WindowsPrincipal] [Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole] "Administrator")

if (-not $isAdmin) {
    Write-Host "[INFO] Requesting Administrator privileges..." -ForegroundColor Yellow
    Write-Host ""
    
    # Relaunch as administrator
    $scriptPath = $MyInvocation.MyCommand.Path
    Start-Process powershell -ArgumentList "-NoProfile -ExecutionPolicy Bypass -File `"$scriptPath`"" -Verb RunAs
    exit
}

Write-Host "[OK] Running as Administrator" -ForegroundColor Green
Write-Host ""
Write-Host "[INFO] Starting Cyber Ad Blocker..." -ForegroundColor Cyan
Write-Host "[INFO] Default Login: Username = Harshit, Password = admin123" -ForegroundColor Gray
Write-Host ""

# Get the script directory
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path

# Launch Java application
try {
    $javaPath = "C:\Program Files\Java\javafx-sdk-21.0.9\lib"
    
    if (-not (Test-Path $javaPath)) {
        Write-Host "[ERROR] JavaFX SDK not found at: $javaPath" -ForegroundColor Red
        Write-Host "[ERROR] Please install JavaFX SDK 21.0.9" -ForegroundColor Red
        Read-Host "Press Enter to exit"
        exit 1
    }
    
    Set-Location $scriptDir
    
    & java --module-path "$javaPath" --add-modules javafx.controls -cp bin App
    
    if ($LASTEXITCODE -ne 0) {
        Write-Host ""
        Write-Host "[ERROR] Application failed to start!" -ForegroundColor Red
        Write-Host "[ERROR] Exit code: $LASTEXITCODE" -ForegroundColor Red
        Write-Host "[ERROR] Make sure Java 21+ is installed." -ForegroundColor Red
        Write-Host ""
        Read-Host "Press Enter to exit"
        exit $LASTEXITCODE
    }
} 
catch {
    Write-Host ""
    Write-Host "[ERROR] Failed to start application: $_" -ForegroundColor Red
    Read-Host "Press Enter to exit"
    exit 1
}
