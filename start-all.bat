@echo off
title ChatEveryone 启动器
chcp 65001 >nul
echo ========================================
echo   ChatEveryone - 一键启动
echo ========================================
echo.

REM ===== [1/4] 检查 Java 环境 =====
echo [1/4] 检查 Java 环境...
set "JDK21=C:\Program Files\Java\jdk-21.0.11.10-hotspot"
if exist "%JDK21%\bin\java.exe" (
    set "JAVA_HOME=%JDK21%"
    echo       已找到 JDK 21: %JDK21%
) else (
    echo       [错误] 未找到 JDK 21: %JDK21%
    echo       请确认 JDK 21 安装路径，或修改本脚本中的 JDK21 变量
    pause
    exit /b 1
)
echo.

REM ===== [2/4] 检查 Node.js =====
echo [2/4] 检查 Node.js...
where node >nul 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo       [错误] 未找到 Node.js，请安装 Node.js
    pause
    exit /b 1
)
for /f "tokens=*" %%i in ('node -v') do echo        Node.js: %%i
echo.

REM ===== [3/4] 启动后端 =====
echo [3/4] 启动后端 (端口 8080)...
start "" /D "%~dp0backend" cmd /c start-backend.bat
echo       正在编译并启动...
echo.

REM ===== [4/4] 启动前端 =====
echo [4/4] 启动前端 (端口 3000)...
start "" /D "%~dp0frontend" cmd /c start-frontend.bat

echo.
echo ========================================
echo   启动成功！
echo   请等待编译完成后打开浏览器访问:
echo.
echo       前端: http://localhost:3000
echo       后端: http://localhost:8080
echo ========================================
echo.
echo 按任意键关闭此窗口 (不会影响运行中的服务)
pause >nul
