@echo off

set PGPASSWORD=postgres

set PG_BIN="C:\Program Files\PostgreSQL\18\bin"
set HOST=localhost
set PORT=5432
set USER=postgres
set DB=fleetlog

set BACKUP_DIR=D:\business\mohit\db_backup

for /f %%i in ('powershell -command "Get-Date -Format yyyy-MM-dd_HH-mm-ss"') do set DATETIME=%%i

%PG_BIN%\pg_dump.exe ^
-h %HOST% ^
-p %PORT% ^
-U %USER% ^
-Fc ^
-f "%BACKUP_DIR%\%DB%_%DATETIME%.backup" ^
%DB%

echo Backup completed.