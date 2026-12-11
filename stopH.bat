@echo off
setlocal EnableExtensions
REM ============================================================
REM  关闭后端 springBootTest（释放端口 8081）
REM ============================================================
set "APP_PORT=8081"

echo ============================================
echo   关闭后端 springBootTest  (port %APP_PORT%)
echo ============================================

set "FOUND=0"
for /f "tokens=5" %%p in ('netstat -ano ^| findstr ":%APP_PORT%" ^| findstr "LISTENING"') do (
    set "FOUND=1"
    echo [信息] 停止占用端口 %APP_PORT% 的进程 PID=%%p
    taskkill /PID %%p /F >nul 2>&1
    if errorlevel 1 (
        echo [警告] 结束 PID %%p 失败，可能需要以管理员身份运行
    ) else (
        echo [OK] 进程 %%p 已结束
    )
)

if "%FOUND%"=="0" (
    echo [提示] 端口 %APP_PORT% 上没有监听进程，后端本来就没在运行
    pause
    exit /b 0
)

REM ---- 确认端口已释放 ----
timeout /t 2 /nobreak >nul
netstat -ano | findstr ":%APP_PORT%" | findstr "LISTENING" >nul
if not errorlevel 1 (
    echo [警告] 端口 %APP_PORT% 仍被占用，可能有其他进程
) else (
    echo [OK] 端口 %APP_PORT% 已释放，后端已关闭
)
echo.
pause
