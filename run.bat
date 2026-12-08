@echo off
cd /d "%~dp0"
if not exist out mkdir out
javac -d out src\game\*.java src\game\*\*.java src\game\puzzle\*\*.java && java -cp out game.Main
pause
