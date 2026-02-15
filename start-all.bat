@echo off
chcp 65001 >nul
title 动漫人物战斗系统 - 启动

echo 即将打开两个窗口：后端(Java 8080)、前端(5173)
echo 后端出现 "Started AnimeBattleApplication" 后，浏览器打开 http://localhost:5173
echo.
echo 【重要】若你刚改过后端代码（如新增接口），请先运行 rebuild-and-start.bat 重新打包再启动，
echo        否则会 404（JAR 里没有新接口）。
echo.

start "后端-8080" cmd /k "cd /d %~dp0 && start-backend.bat"
timeout /t 3 /nobreak >nul
start "前端-5173" cmd /k "cd /d %~dp0 && start-frontend.bat"

echo 两个窗口已打开。关闭对应窗口即可停止服务。
pause
