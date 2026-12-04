@echo off
setlocal
cd /d "%~dp0"

where javac >nul 2>&1
if errorlevel 1 (
    echo.
    echo  [ERROR] javac not found. Building requires a JDK ^(not only a JRE^).
    echo  Download: https://adoptium.net/
    echo.
    pause
    exit /b 1
)

if not exist "build\classes" mkdir "build\classes"

echo  Compiling src\*.java ...
javac -encoding UTF-8 -d "build\classes" src\*.java
if errorlevel 1 (
    echo.
    echo  [ERROR] Compile failed. See messages above.
    pause
    exit /b 1
)

echo  Packaging build\dino-runner.jar ...
jar cfe "build\dino-runner.jar" Main -C "build\classes" .
if errorlevel 1 (
    echo.
    echo  [ERROR] jar failed.
    pause
    exit /b 1
)

echo.
echo  Build OK -^> build\dino-runner.jar
echo  Now you can run run.bat
echo.
pause
