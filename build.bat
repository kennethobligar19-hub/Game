@echo off
cd /d "%~dp0"
if exist out rmdir /s /q out
mkdir out
dir /s /b src\*.java > sources.txt
javac -d out @sources.txt
jar cfe Tuktok.jar tuktok.Main -C out .
del sources.txt
echo Built Tuktok.jar. Run it with run.bat
