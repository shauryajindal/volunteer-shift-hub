@echo off
cd /d "%~dp0"
java -jar dist\volunteer-shift-hub-1.0.0.jar
if errorlevel 1 pause
