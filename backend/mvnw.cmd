@echo off
setlocal

set "JDK21=C:\Program Files\Java\jdk-21.0.11.10-hotspot"
set "JAVA_HOME=%JDK21%"
set "PATH=%JDK21%\bin;%PATH%"

set "MAVEN_PROJECTBASEDIR=%~dp0"
if "%MAVEN_PROJECTBASEDIR:~-1%"=="\" set "MAVEN_PROJECTBASEDIR=%MAVEN_PROJECTBASEDIR:~0,-1%"

set "MVNW_JAR=%MAVEN_PROJECTBASEDIR%\.mvn\wrapper\maven-wrapper.jar"

if not exist "%MVNW_JAR%" (
    echo Maven Wrapper JAR not found at %MVNW_JAR%
    exit /b 1
)

"%JDK21%\bin\java" -classpath "%MVNW_JAR%" -Dmaven.multiModuleProjectDirectory="%MAVEN_PROJECTBASEDIR%" org.apache.maven.wrapper.MavenWrapperMain %*
