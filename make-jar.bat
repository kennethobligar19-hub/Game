@echo off
rem Rebuilds Tuktok.jar from src\ (the game only, no tests or art tools). Keep the jar next to the res\ folder: the art and sounds are loaded from there.
setlocal enabledelayedexpansion
cd /d "%~dp0"
if exist build rmdir /s /q build
mkdir build
set "root=%CD%\"
(for /r src\game %%f in (*.java) do (
    set "p=%%f"
    set "p=!p:%root%=!"
    echo !p:\=/!
)) > build\sources.txt
javac -d build @build\sources.txt || (pause & exit /b 1)
if exist build\game\test rmdir /s /q build\game\test
echo Main-Class: game.Main> build\manifest.txt
jar --create --file Tuktok.jar --manifest build\manifest.txt -C build game || (pause & exit /b 1)
rmdir /s /q build
echo Built Tuktok.jar. Double-click it to play.
