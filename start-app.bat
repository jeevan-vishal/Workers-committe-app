@echo off
REM ============================================
REM  Worker Committee App - Startup Script
REM  Start backend (8080) + frontend (5173)
REM ============================================
cd /d "%~dp0"

echo.
echo  ============================================
echo   Worker Committee App - Starting...
echo  ============================================
echo.

REM 1. Kill stale processes so ports 5173/8080 are free
echo  [1/4] Cleaning up previous processes...
taskkill /F /IM node.exe /T >nul 2>&1
taskkill /F /IM java.exe /T >nul 2>&1
timeout /t 3 /nobreak >nul

REM 2. Build backend jar from the current sources
set JAR=committee-backend\target\committee-backend-0.0.1-SNAPSHOT.jar
echo  [2/4] Checking backend build...
pushd committee-backend
call mvnw.cmd -q package -DskipTests
if errorlevel 1 (
  echo    ERROR: Backend build failed.
  popd
  pause
  exit /b 1
)
popd

REM 3. Start backend on port 8080
echo  [3/4] Starting backend on http://localhost:8080 ...
start "" /B java -jar "%JAR%"

REM Wait for backend (poll /api/members/login until it responds)
echo    Waiting for backend...
set READY=0
for /L %%i in (1,1,30) do (
  >nul 2>&1 curl -s -o nul -w "%%{http_code}" -X POST http://localhost:8080/api/members/login -H "Content-Type: application/json" -d "{\"employeeId\":\"x\",\"password\":\"x\"}"
  if not errorlevel 1 (
    set READY=1
    goto BACKEND_READY
  )
  timeout /t 2 /nobreak >nul
)
:BACKEND_READY
if "%READY%"=="1" (
  echo    Backend ready on port 8080.
) else (
  echo    WARNING: Backend not confirmed. Check it manually.
)

REM 4. Start frontend (Vite) on 5173 with proxy to backend
echo  [4/4] Starting frontend on http://localhost:5173 ...
pushd frontend
start "" /B cmd /c "npm run dev"
popd

REM Wait for frontend then open Edge
echo    Waiting for frontend...
for /L %%i in (1,1,30) do (
  >nul 2>&1 curl -s -o nul http://localhost:5173
  if not errorlevel 1 (
    echo    Frontend ready.
    goto OPEN_BROWSER
  )
  timeout /t 2 /nobreak >nul
)
:OPEN_BROWSER
start msedge http://localhost:5173

echo.
echo  ============================================
echo   App started!
echo   Frontend:  http://localhost:5173
echo   Backend:   http://localhost:8080
echo  ============================================
echo.
echo  (Close this window to stop browsing, app keeps running in background.)
echo.
pause