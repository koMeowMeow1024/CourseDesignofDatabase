@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0..\frontend"
if not exist "node_modules" (
  echo Installing dependencies ...
  call npm install
)
echo Starting Vite dev server ...
call npm run dev
pause
