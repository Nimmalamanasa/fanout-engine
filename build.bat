@echo off
REM Build script for Fan-Out Engine

echo Creating bin directory...
if not exist bin mkdir bin

echo Compiling Java files...
javac -d bin ^
    src\com\fanout\model\*.java ^
    src\com\fanout\reader\*.java ^
    src\com\fanout\sink\*.java ^
    src\com\fanout\ratelimit\*.java ^
    src\com\fanout\transformer\*.java ^
    src\com\fanout\metrics\*.java ^
    src\com\fanout\dispatcher\*.java ^
    src\com\fanout\*.java

if %ERRORLEVEL% NEQ 0 (
    echo Build failed!
    exit /b 1
)

echo Build successful!
echo.
echo To run: java -cp bin com.fanout.FanOutEngine test-data.csv
