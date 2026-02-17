@echo off
REM Run script for Fan-Out Engine

if "%1"=="" (
    echo Usage: run.bat ^<path-to-csv^>
    echo Example: run.bat test-data.csv
    exit /b 1
)

java -cp bin com.fanout.FanOutEngine %1
