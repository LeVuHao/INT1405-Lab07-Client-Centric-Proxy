@echo off
chcp 65001 >nul
setlocal

echo =======================================================================
echo    CHUONG TRINH MO PHONG CLIENT-CENTRIC CONSISTENCY SESSION PROXY
echo =======================================================================

:: Set Adoptium JDK path if available
if exist "C:\Program Files\Eclipse Adoptium\jdk-21.0.7.6-hotspot\bin" (
    set "PATH=C:\Program Files\Eclipse Adoptium\jdk-21.0.7.6-hotspot\bin;%PATH%"
)

echo [1/2] Dang bien dich ma nguon Java...
if not exist "bin" mkdir bin
javac -encoding UTF-8 -d bin src\consistency\*.java
if %ERRORLEVEL% neq 0 (
    echo [LOI] Bien dich that bai! Vui long kiem tra JDK.
    pause
    exit /b %ERRORLEVEL%
)
echo [OK] Bien dich thanh cong!

echo.
echo [2/2] Dang chay chuong trinh...
echo.

if "%1"=="--interactive" (
    java "-Dfile.encoding=UTF-8" -cp bin consistency.Main --interactive
) else if "%1"=="--test" (
    java -ea "-Dfile.encoding=UTF-8" -cp bin consistency.ConsistencyTest
) else (
    java "-Dfile.encoding=UTF-8" -cp bin consistency.Main
)

echo.
echo =======================================================================
echo Thuc thi hoan tat.
pause

