@echo off
chcp 65001 >nul
title 动漫人物战斗系统 - 重新打包并启动

echo 先重新打包后端（包含最新接口），再启动前后端。
echo.

cd /d "%~dp0"
call build-backend.bat
if errorlevel 1 (
    echo 打包失败，请检查后重试。
    pause
    exit /b 1
)

echo.
echo 打包完成，正在启动...
call start-all.bat
