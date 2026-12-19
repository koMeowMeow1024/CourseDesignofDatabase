@echo off
chcp 65001 >nul
setlocal
set "MYSQL=C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
if not exist "%MYSQL%" set "MYSQL=mysql"
echo === Init database student_course_system ===
if not defined DB_PASSWORD set /p DB_PASSWORD=MySQL root password: 
if "%DB_PASSWORD%"=="" (
  set "MYSQLPW="
) else (
  set "MYSQLPW=-p%DB_PASSWORD%"
)
set "DBUSER=%DB_USERNAME%"
if "%DBUSER%"=="" set "DBUSER=root"
if not defined DB_PORT set "DB_PORT=3306"
cd /d "%~dp0..\db"
for %%F in (schema.sql proc_trigger.sql views.sql index.sql seed.sql) do (
  if exist %%F (
    echo Running %%F ...
    "%MYSQL%" -h 127.0.0.1 -P %DB_PORT% -u %DBUSER% %MYSQLPW% --default-character-set=utf8mb4 < %%F
    if errorlevel 1 (
      echo [FAILED] %%F
      echo Check MySQL service and password, then retry.
      pause
      exit /b 1
    )
  ) else (
    echo [SKIP] %%F not found
  )
)
echo === Database initialized ===
pause
exit /b 0
