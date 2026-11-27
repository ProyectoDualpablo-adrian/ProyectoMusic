@echo off
chcp 65001 >nul

set "ROOT=%~dp0"
set "JAVA_BIN=C:\Program Files\Eclipse Adoptium\jdk-21.0.9.10-hotspot\bin"
set "SRC=%ROOT%src\main\java\com\gestureplayer\Main.java"
set "STATIC=%ROOT%src\main\resources\static"
set "OUT=%ROOT%out"

echo.
echo  ===========================================
echo   GesturePlayer - NUI Music Player
echo  ===========================================
echo.

if not exist "%OUT%" mkdir "%OUT%"

echo [1/2] Compilando Main.java ...
"%JAVA_BIN%\javac.exe" -d "%OUT%" "%SRC%"
if errorlevel 1 (
    echo.
    echo  ERROR: Compilacion fallida.
    pause
    exit /b 1
)
echo       Compilacion correcta.

echo.
echo [2/2] Iniciando servidor en http://localhost:8080 ...
echo       Pulsa Ctrl+C para detener.
echo.
"%JAVA_BIN%\java.exe" -cp "%OUT%" com.gestureplayer.Main "%STATIC%"

pause
