@echo off
setlocal EnableExtensions
cd /d "%~dp0"

REM ============================================================
REM  Spring Boot backend launcher  (port 8081)
REM  Nothing to install, just double-click.
REM
REM  What it does:
REM    1. clears SERVER__PORT  (it hijacks server.port, see note below)
REM    2. makes sure the MySQL80 service is running
REM    3. restores the seed row from ..\game_auth.sql if t_user is empty
REM    4. starts the app in a separate console window
REM    5. waits for 8081, then opens the page in the browser
REM
REM  NOTE: the built-in mvnw shell script does NOT work under Git Bash
REM        (ClassNotFoundException: plexus.classworlds.launcher.Launcher).
REM        mvnw.cmd under cmd.exe is fine - that is what this file uses.
REM        For an AI agent running commands from Bash, use scripts\start-backend.sh
REM        instead, which calls java directly with the classworlds launcher.
REM ============================================================

set "APP_PORT=8081"
set "APP_URL=http://192.168.68.24:%APP_PORT%/"
set "MYSQL_BIN=C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
set "MYSQL_USER=root"
set "MYSQL_PASS=123456"
set "MYSQL_DB=game_auth"
set "SEED_SQL=%~dp0..\game_auth.sql"

echo ============================================
echo   Spring Boot backend  (port %APP_PORT%)
echo ============================================

REM ---- 1. env guard: SERVER__PORT would override server.port ----
if defined SERVER__PORT (
    echo [warn] SERVER__PORT=%SERVER__PORT% found - clearing it
    echo        ^(it wins over application-dev.properties and breaks startup^)
    set "SERVER__PORT="
)

REM ---- 2. locate a JDK for mvnw.cmd ----
if not defined JAVA_HOME (
    if exist "%ProgramFiles%\Zulu\zulu-21" set "JAVA_HOME=%ProgramFiles%\Zulu\zulu-21"
)
if not defined JAVA_HOME (
    where java >nul 2>nul
    if errorlevel 1 (
        echo [ERROR] No JDK found. Set JAVA_HOME or install a JDK first.
        pause
        exit /b 1
    )
    echo [info] JAVA_HOME not set, falling back to java on PATH
)

REM ---- 3. already running? ----
netstat -ano | findstr ":%APP_PORT%" | findstr "LISTENING" >nul
if not errorlevel 1 (
    echo [info] Something is ALREADY listening on %APP_PORT% - just opening the page.
    start "" "%APP_URL%"
    timeout /t 3 /nobreak >nul 2>&1
    exit /b 0
)

REM ---- 4. MySQL service ----
net start MySQL80 >nul 2>&1
if errorlevel 1 (
    echo [info] MySQL80 already running ^(or could not be started by this user^)
) else (
    echo [ok]   MySQL80 service started
)

REM ---- 5. restore seed data if the table is empty ----
if not exist "%MYSQL_BIN%" goto nomysql
if not exist "%SEED_SQL%" goto nomysql

set "ROWS="
set "ROWS_FILE=%TEMP%\_spbt_rows.txt"
del "%ROWS_FILE%" >nul 2>&1
REM Do NOT put the mysql command straight into a for /f: cmd /c re-parses it and
REM strips the outer quotes when there are four of them, so the command comes out
REM mangled and for /f yields NOTHING (measured 2026-10-09: ROWS=[] with the old
REM spelling, ROWS=[1] with this one). Redirect to a temp file, then set /p.
"%MYSQL_BIN%" -u%MYSQL_USER% -p%MYSQL_PASS% -N -B -e "SELECT COUNT(*) FROM %MYSQL_DB%.t_user" > "%ROWS_FILE%" 2>nul
if exist "%ROWS_FILE%" set /p ROWS=<"%ROWS_FILE%"
del "%ROWS_FILE%" >nul 2>&1

REM If the count could not be read, do NOT seed. The seed file starts with
REM DROP TABLE IF EXISTS, so guessing "empty" would destroy real data.
if not defined ROWS goto rowsunknown
if "%ROWS%"=="0" goto seed
echo [ok]   %MYSQL_DB%.t_user already has %ROWS% row^(s^) - skipping seed import
goto afterseed

:rowsunknown
echo [warn] could not read the row count from %MYSQL_DB%.t_user - skipping seed import
echo        ^(the app still starts; existing data is left untouched^)
goto afterseed

:seed
echo [info] %MYSQL_DB%.t_user is empty - importing seed from game_auth.sql ...
"%MYSQL_BIN%" -u%MYSQL_USER% -p%MYSQL_PASS% --default-character-set=utf8mb4 %MYSQL_DB% < "%SEED_SQL%"
if errorlevel 1 (
    echo [warn] seed import failed - the app still starts, the table is just empty
) else (
    echo [ok]   seed data imported
)
goto afterseed

:nomysql
echo [warn] mysql.exe or game_auth.sql not found - skipping seed check

:afterseed

REM ---- 6. start the app in its own window ----
echo [info] Starting backend, first run downloads Maven/deps and takes a while ...
start "SpringBootBackend" cmd /k mvnw.cmd -DskipTests org.springframework.boot:spring-boot-maven-plugin:3.4.5:run

echo [info] Waiting for port %APP_PORT% to come up ...
set /a TRIES=0
:waitloop
timeout /t 2 /nobreak >nul 2>&1
set /a TRIES+=1
if %TRIES% geq 90 goto timeout
netstat -ano | findstr ":%APP_PORT%" | findstr "LISTENING" >nul
if errorlevel 1 goto waitloop

start "" "%APP_URL%"
echo.
echo [ok] Backend is up: %APP_URL%
echo      REST demo: http://192.168.68.24:%APP_PORT%/api/user/check-username?username=ww11j
echo      To stop: close the SpringBootBackend window ^(Ctrl+C^)
echo.
pause
exit /b 0

:timeout
echo.
echo [warn] Port %APP_PORT% still not listening after ~3 minutes.
echo        Check the SpringBootBackend window for the real error.
echo        Most common causes:
echo          - Maven could not download dependencies ^(no network^)
echo          - MySQL80 not reachable / wrong password in application-dev.properties
echo          - port %APP_PORT% occupied by something else
echo.
pause
exit /b 1
