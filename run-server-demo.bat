@echo off
setlocal
cd /d "%~dp0"
if not exist "pos-server\target\sinarmart-server.jar" (
    echo Jar server belum ada. Jalankan build.bat terlebih dahulu.
    pause
    exit /b 1
)
rem Mode demo tanpa MySQL: database server memakai SQLite di data/server.db.
java -Dsinarmart.db.server.mode=sqlite -jar "pos-server\target\sinarmart-server.jar"
if errorlevel 1 pause
