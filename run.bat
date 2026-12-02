@echo off
cd /d "%~dp0"
if not exist out mkdir out
javac -d out src\game\*.java src\game\ui\*.java src\game\puzzle\*.java src\game\puzzle\dots\*.java src\game\puzzle\radio\*.java src\game\story\*.java && java -cp out game.Main
pause
