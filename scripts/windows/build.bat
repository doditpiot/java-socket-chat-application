@echo off
setlocal

REM Compile the Java chat application into out\classes.
if not exist out\classes mkdir out\classes

dir /s /b src\main\java\*.java > sources.txt
javac -encoding UTF-8 -d out\classes @sources.txt
set BUILD_STATUS=%ERRORLEVEL%
del sources.txt

if %BUILD_STATUS% neq 0 (
    echo Build failed.
    exit /b %BUILD_STATUS%
)

echo Build completed successfully.
endlocal
