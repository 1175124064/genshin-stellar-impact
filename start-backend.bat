@echo off
chcp 65001 >nul
set "JAVA_HOME=C:\Users\kogenta\.jdks\dragonwell-17.0.17"
set "PATH=%JAVA_HOME%\bin;%PATH%"

cd /d "%~dp0backend"
set "JAR=target\anime-battle-backend-0.0.1-SNAPSHOT.jar"

if not exist "%JAR%" (
    echo 未找到 JAR 文件，请先运行 build-backend.bat 打包。
    pause
    exit /b 1
)

echo 正在用 Java 启动后端（端口 8080）...
java -jar "%JAR%"
pause
