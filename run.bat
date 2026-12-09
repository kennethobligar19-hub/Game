@echo off
rem Builds the game AND the art tools from src\ into out\ and starts the game. Run from anywhere: it moves to its own folder (the art is loaded from res\).
rem javac on Windows cannot expand a wildcard in a folder name (src\game\*\*.java), so every .java file under src is
rem written to out\sources.txt first (relative paths, forward slashes, so the spaces in the folder name do not matter).
rem The F9-F12 test jumps are off here; to use them run:  java -Ddebug=true -cp out game.Main
setlocal enabledelayedexpansion
cd /d "%~dp0"
if not exist out mkdir out
set "root=%CD%\"
(for /r src %%f in (*.java) do (
    set "p=%%f"
    set "p=!p:%root%=!"
    echo !p:\=/!
)) > out\sources.txt
javac -d out @out\sources.txt || (pause & exit /b 1)
java -cp out game.Main
if errorlevel 1 pause
