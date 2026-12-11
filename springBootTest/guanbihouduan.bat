@echo off
setlocal EnableExtensions
set "APP_PORT=8081"

REM ============================================================
REM  Stop the Spring Boot backend  (port 8081)
REM
REM  Why this exists: when the backend is started in the background
REM  (by an AI agent / script) there is no console window to close,
REM  and the Vue stop script only stops the frontend.
REM
REM  It finds whatever is LISTENING on 8081 and kills it.
REM  Safe to run when the backend is not running.
REM ============================================================

echo ============================================
echo   Stop backend  (port %APP_PORT%)
echo ============================================

REM ---- find the PID listening on the port ----
REM netstat columns: Proto  LocalAddress  ForeignAddress  State  PID
set "TARGET_PID="
for /f "tokens=5" %%P in ('netstat -ano ^| findstr ":%APP_PORT%" ^| findstr "LISTENING"') do set "TARGET_PID=%%P"

if not defined TARGET_PID (
    echo [info] Nothing is listening on %APP_PORT% - backend is not running.
    timeout /t 3 /nobreak >nul 2>&1
    exit /b 0
)

echo [info] Found PID %TARGET_PID% on port %APP_PORT%, stopping it ...
REM /T = also kill child processes (harmless here, keeps the two stop scripts consistent)
taskkill /PID %TARGET_PID% /T /F
if errorlevel 1 (
    echo.
    echo [warn] taskkill failed. Try right-click - Run as administrator.
    echo        If it still fails, the process may belong to another user.
    pause
    exit /b 1
)

timeout /t 2 /nobreak >nul 2>&1

netstat -ano | findstr ":%APP_PORT%" | findstr "LISTENING" >nul
if errorlevel 1 (
    echo [ok]   Port %APP_PORT% released. Backend stopped.
) else (
    echo [warn] Something is STILL listening on %APP_PORT% - run this again
    echo        ^(there may be more than one process bound to the port^).
)

echo.
echo Note: the frontend ^(port 5173^) is NOT affected - use 关闭Vue.bat for that.
timeout /t 5 /nobreak >nul 2>&1
exit /b 0
