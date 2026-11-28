@echo off
rem Rebuilds Tuktok.jar from source. Needs a JDK (11 or newer). The jar runs on Java 11 or newer.
cd /d "%~dp0"
if exist out rmdir /s /q out
mkdir out
dir /s /b src\*.java > sources.txt
javac --release 11 -encoding UTF-8 -d out @sources.txt
if errorlevel 1 goto failed
rem the game's text (English and Tagalog) is packed into the jar next to the classes
jar cfe Tuktok.jar tuktok.Main -C out . -C src tuktok\text
del sources.txt
echo Built Tuktok.jar. Run it with run.bat
goto end
:failed
del sources.txt
echo Build failed.
:end
