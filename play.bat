@echo off
rem Starts the game right away, with no console window. It only builds the game (into out\) when out\ is missing; after you change the code, run run.bat once (it rebuilds, then starts).
rem Runs from its own folder, because the art is loaded from res\. Add -Ddebug=true to the javaw line for the F9-F12 test jumps.
cd /d "%~dp0"
if not exist out\game\Main.class call run.bat & exit /b
start "" javaw -cp out game.Main
