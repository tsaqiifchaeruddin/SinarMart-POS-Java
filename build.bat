@echo off
setlocal
cd /d "%~dp0"

where mvn >nul 2>nul
if errorlevel 1 (
    echo Maven tidak ditemukan di PATH.
    echo Install Maven 3.9+ atau jalankan lewat IDE/NetBeans.
    pause
    exit /b 1
)

call mvn clean package
if errorlevel 1 (
    echo Build gagal.
    pause
    exit /b 1
)

echo.
echo Build selesai:
echo   pos-client\target\sinarmart-client.jar
echo   pos-server\target\sinarmart-server.jar
pause
