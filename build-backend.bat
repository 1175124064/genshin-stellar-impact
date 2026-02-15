@echo off
chcp 65001 >nul
set "JAVA_HOME=C:\Users\kogenta\.jdks\dragonwell-17.0.17"
set "PATH=%JAVA_HOME%\bin;%PATH%"

cd /d "%~dp0backend"
echo 正在用 Maven 打包后端...
call mvn package -DskipTests
if errorlevel 1 (
    echo 打包失败。
    pause
    exit /b 1
)
echo.
echo 打包完成。请运行 start-backend.bat 用 Java 启动。
pause
