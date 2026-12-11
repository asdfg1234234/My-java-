@echo off
setlocal EnableExtensions
REM ============================================================
REM  启动后端 springBootTest（端口 8081）
REM  双击运行即可。关闭请用 stopH.bat
REM ============================================================
set "APP_PORT=8081"
cd /d "%~dp0springBootTest"

echo ============================================
echo   启动后端 springBootTest  (port %APP_PORT%)
echo ============================================

REM ---- 1. 清掉会劫持 server.port 的环境变量 ----
set "SERVER__PORT="
set "SERVER_PORT="

REM ---- 2. 定位 JDK ----
if not defined JAVA_HOME (
    if exist "%ProgramFiles%\Zulu\zulu-21" set "JAVA_HOME=%ProgramFiles%\Zulu\zulu-21"
)
if not defined JAVA_HOME (
    where java >nul 2>nul
    if errorlevel 1 (
        echo [错误] 找不到 JDK，请先安装 JDK 或设置 JAVA_HOME
        pause
        exit /b 1
    )
)

REM ---- 3. 已在运行则直接退出 ----
netstat -ano | findstr ":%APP_PORT%" | findstr "LISTENING" >nul
if not errorlevel 1 (
    echo [提示] 端口 %APP_PORT% 已在监听，后端已经在运行了
    echo        地址: http://192.168.68.24:%APP_PORT%/
    pause
    exit /b 0
)

REM ---- 4. 确保 MySQL80 服务在跑 ----
net start MySQL80 >nul 2>&1
if errorlevel 1 (
    echo [提示] MySQL80 已在运行（或当前用户无权启动，忽略）
) else (
    echo [OK] MySQL80 服务已启动
)

REM ---- 5. 在新窗口启动后端 ----
echo [信息] 正在新窗口启动后端，首次运行需下载依赖，请耐心等待 ...
start "SpringBootBackend-H" cmd /k mvnw.cmd -DskipTests org.springframework.boot:spring-boot-maven-plugin:3.4.5:run

echo.
echo [OK] 后端启动中: http://192.168.68.24:%APP_PORT%/
echo      接口测试: http://192.168.68.24:%APP_PORT%/api/user/check-username?username=ww11j
echo      关闭方式: 运行 stopH.bat 或直接关掉 SpringBootBackend-H 窗口
echo.
pause
