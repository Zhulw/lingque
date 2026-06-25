@echo off
chcp 65001 >nul
title Lingque GEO No Cache Test Site
cd /d "%~dp0"

where python >nul 2>nul
if errorlevel 1 (
  echo Python is required to run this test site.
  echo Please install Python, or use START_TEST_SITE.bat if it works on your computer.
  pause
  exit /b 1
)

start "" cmd /c "timeout /t 2 >nul & start http://127.0.0.1:4588/workspace/dashboard/"
echo Lingque GEO no-cache test site is starting:
echo http://127.0.0.1:4588/workspace/dashboard/
echo.
echo If old cache appears, press Ctrl+F5 once in the browser.
echo Press Ctrl+C to stop the server.
echo.
python serve_no_cache.py
