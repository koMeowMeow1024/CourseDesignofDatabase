@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0..\backend"
if not defined DB_PASSWORD set /p DB_PASSWORD=MySQL password (default root): 
if "%DB_PASSWORD%"=="" set "DB_PASSWORD=root"
set "SPRING_DATASOURCE_PASSWORD=%DB_PASSWORD%"
rem AI 助手密钥在 OpenBot 保险库里，启动时读入环境变量，不打印、不写入项目
set "AI_VAULT=%APPDATA%\OpenBot\agent-api-keys\.vault\agent-c5dfd9e6-7b67-4e58-a8b2-f1450f2171e4"
for %%K in (OPENAI_API_KEY DEEPSEEK_API_KEY DASHSCOPE_API_KEY GEMINI_API_KEY) do (
  if exist "%AI_VAULT%\%%K" (
    for /f "usebackq delims=" %%V in ("%AI_VAULT%\%%K") do set "%%K=%%V"
  )
)
echo Starting Spring Boot on http://localhost:8080 ...
call mvn spring-boot:run
pause
