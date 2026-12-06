@echo off
setlocal
cd /d "%~dp0"
if not exist "pos-client\target\sinarmart-client.jar" (
    echo Jar client belum ada. Jalankan build.bat terlebih dahulu.
    pause
    exit /b 1
)
java -jar "pos-client\target\sinarmart-client.jar"
if errorlevel 1 pause
