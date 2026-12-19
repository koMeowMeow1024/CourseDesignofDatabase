@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0..\backend"
if not defined DB_PASSWORD set /p DB_PASSWORD=MySQL password (default root): 
if "%DB_PASSWORD%"=="" set "DB_PASSWORD=root"
set "SPRING_DATASOURCE_PASSWORD=%DB_PASSWORD%"
echo Starting Spring Boot on http://localhost:8080 ...
call mvn spring-boot:run
pause
