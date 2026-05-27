@echo off
title ChatEveryone Backend
chcp 65001 >nul

REM ===== 确保使用 JDK 21 =====
set "JDK21=C:\Program Files\Java\jdk-21.0.11.10-hotspot"
if exist "%JDK21%\bin\java.exe" (
    set "JAVA_HOME=%JDK21%"
    set "PATH=%JDK21%\bin;%PATH%"
) else (
    echo [错误] JDK 21 未找到: %JDK21%
    echo 请修改本脚本中的 JDK21 路径
    pause
    exit /b 1
)

echo ========================================
echo   ChatEveryone Backend
echo   JDK: 21  端口: 8080
echo ========================================
echo.
echo 正在编译并启动 Spring Boot...
echo 首次启动需要下载依赖，请耐心等待...
echo ========================================
echo.

cd /d "%~dp0"

"%JDK21%\bin\java" -classpath ".mvn\wrapper\maven-wrapper.jar" -Dmaven.multiModuleProjectDirectory="%CD%" org.apache.maven.wrapper.MavenWrapperMain spring-boot:run

if %ERRORLEVEL% NEQ 0 (
    echo.
    echo ========================================
    echo   启动失败！请检查:
    echo   1. MySQL 是否已启动
    echo   2. 数据库 chat_everyone 是否已创建
    echo   3. application.yml 中用户名密码是否正确
    echo ========================================
    pause
)
