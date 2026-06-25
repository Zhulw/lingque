@echo off
chcp 65001 >nul
title Lingque GEO HTML Test Site
where python >nul 2>nul
if errorlevel 1 (
  echo Python is required to run this static HTML test site.
  echo You can also upload this folder to any static web server.
  pause
  exit /b 1
)
start "" cmd /c "timeout /t 2 >nul & start http://127.0.0.1:4184/"
echo Lingque GEO V4 test site is starting at http://127.0.0.1:4184/
echo Press Ctrl+C to stop the server.
python -m http.server 4184 --bind 127.0.0.1
