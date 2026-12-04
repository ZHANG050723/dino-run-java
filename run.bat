@echo off
setlocal
cd /d "%~dp0"

if exist "jre\bin\javaw.exe" (
    start "" "jre\bin\javaw.exe" -jar "build\dino-runner.jar"
    exit /b 0
)

if exist "jdk\bin\javaw.exe" (
    start "" "jdk\bin\javaw.exe" -jar "build\dino-runner.jar"
    exit /b 0
)

where javaw >nul 2>&1
if not errorlevel 1 (
    start "" javaw -jar "build\dino-runner.jar"
    exit /b 0
)

where java >nul 2>&1
if not errorlevel 1 (
    start "" java -jar "build\dino-runner.jar"
    exit /b 0
)

echo.
echo  [ERROR] Java runtime not found.
echo.
echo  1) Download JDK 17 (or newer) from https://adoptium.net/
echo     then run this file again, OR
echo  2) Put a portable JRE into the "jre" folder next to this file.
echo.
pause
exit /b 1
