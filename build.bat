@echo off
REM Compile HACKLAB (butuh JDK 11+). Letakkan mysql-connector-j-*.jar di folder lib\
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -d out @sources.txt
if %errorlevel% neq 0 (echo Build GAGAL & pause & exit /b 1)
del sources.txt
echo Build berhasil. Jalankan run.bat
pause
