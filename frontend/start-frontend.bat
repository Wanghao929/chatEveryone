@echo off
title ChatEveryone Frontend
chcp 65001 >nul

cd /d "%~dp0"

echo ========================================
echo   ChatEveryone Frontend
echo   Port: 3000
echo ========================================
echo.

REM ===== Check Node.js =====
where node >nul 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Node.js not found, please install Node.js
    echo Download: https://nodejs.org/
    pause
    exit /b 1
)

REM ===== Install dependencies (first time) =====
if not exist "node_modules" (
    echo [First Run] Installing frontend dependencies...
    echo Please wait, this may take a few minutes...
    echo.
    npm install
    if %ERRORLEVEL% NEQ 0 (
        echo.
        echo [ERROR] Dependency installation failed!
        pause
        exit /b 1
    )
    echo.
    echo Dependencies installed successfully!
    echo.
)

echo Starting Vite dev server...
echo Open: http://localhost:3000
echo Press Ctrl+C to stop
echo ========================================
echo.

npm run dev

pause
