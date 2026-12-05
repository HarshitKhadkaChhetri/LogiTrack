@echo off
start "LogiTrack Backend" cmd /k "cd /d %~dp0backend && mvnw.cmd spring-boot:run"
start "LogiTrack Frontend" cmd /k "cd /d %~dp0logistics-app && npm start"
timeout /t 12 /nobreak >nul
start http://localhost:4200