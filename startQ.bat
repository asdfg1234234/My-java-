@echo off
setlocal EnableExtensions
REM ============================================================
REM  启动前端 yx（Vite 开发服务器，端口 5173）
REM  双击运行即可。关闭请用 stopQ.bat
REM  /api 请求会自动代理到后端 http://192.168.68.24:8081
REM ============================================================
set "APP_PORT=5173"
set "NODE_DIR=C:\Users\Administrator\.workbuddy\binaries\node\versions\22.22.2-2"
set "NODE_EXE=%NODE_DIR%\node.exe"
set "NPM_CLI=%NODE_DIR%\node_modules\npm\bin\npm-cli.js"
cd /d "%~dp0yx"

echo ============================================
echo   启动前端 yx  (port %APP_PORT%)
echo ============================================

REM ---- 1. 检查 Node ----
if not exist "%NODE_EXE%" (
    echo [错误] 找不到 Node: %NODE_EXE%
    pause
    exit /b 1
)

REM ---- 2. 已在运行则直接退出 ----
netstat -ano | findstr ":%APP_PORT%" | findstr "LISTENING" >nul
if not errorlevel 1 (
    echo [提示] 端口 %APP_PORT% 已在监听，前端已经在运行了
    echo        地址: http://192.168.68.24:%APP_PORT%/
    pause
    exit /b 0
)

REM ---- 3. 首次运行先装依赖 ----
if not exist "node_modules" (
    echo [信息] 首次运行，正在安装 npm 依赖 ...
    "%NODE_EXE%" "%NPM_CLI%" install --no-audit --no-fund
    if errorlevel 1 (
        echo [错误] 依赖安装失败，请检查网络后重试
        pause
        exit /b 1
    )
    echo [OK] 依赖安装完成
)

REM ---- 4. 在新窗口启动前端 ----
echo [信息] 正在新窗口启动 Vite 开发服务器 ...
start "ViteFrontend-Q" cmd /k ""%NODE_EXE%" "%NPM_CLI%" run dev"

echo.
echo [OK] 前端启动中: http://192.168.68.24:%APP_PORT%/
echo      关闭方式: 运行 stopQ.bat 或直接关掉 ViteFrontend-Q 窗口
echo.
pause
