@echo off
echo Starting Tourist Route Planner...

echo.
echo Starting Backend (Spring Boot)...
start "Spring Boot Backend" cmd /k "cd /d %~dp0 && gradlew.bat bootRun"

timeout /t 5 /nobreak >nul

echo.
echo Starting Frontend (React + Vite)...
start "React Frontend" cmd /k "cd /d %~dp0frontend && npm run dev"

echo.
echo Both servers are starting...
echo Backend will be available at: http://localhost:8080
echo Frontend will be available at: http://localhost:5173
echo.
echo Press any key to exit this window (servers will keep running)...
pause >nul

