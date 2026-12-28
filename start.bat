@echo off
rem Starts the clinic on Windows with the demo accounts and opens it in the browser: double-click this file.
rem The work is done by scripts\start-windows.ps1. The window stays open after an error, so it can be read.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start-windows.ps1"
if errorlevel 1 pause
