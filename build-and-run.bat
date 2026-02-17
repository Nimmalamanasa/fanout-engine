@echo off
echo ==========================================
echo Fan-Out Engine - Build, Test, and Run
echo ==========================================
echo.

REM Create directories
if not exist bin mkdir bin
if not exist test-bin mkdir test-bin
if not exist lib mkdir lib

echo Step 1: Downloading dependencies...
echo.

REM Download Jackson
if not exist lib\jackson-databind-2.15.2.jar (
    echo Downloading Jackson Databind...
    powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/com/fasterxml/jackson/core/jackson-databind/2.15.2/jackson-databind-2.15.2.jar' -OutFile 'lib\jackson-databind-2.15.2.jar'"
)
if not exist lib\jackson-core-2.15.2.jar (
    echo Downloading Jackson Core...
    powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/com/fasterxml/jackson/core/jackson-core/2.15.2/jackson-core-2.15.2.jar' -OutFile 'lib\jackson-core-2.15.2.jar'"
)
if not exist lib\jackson-annotations-2.15.2.jar (
    echo Downloading Jackson Annotations...
    powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/com/fasterxml/jackson/core/jackson-annotations/2.15.2/jackson-annotations-2.15.2.jar' -OutFile 'lib\jackson-annotations-2.15.2.jar'"
)

REM Download JUnit Platform Console Standalone
if not exist lib\junit-platform-console-standalone-1.10.0.jar (
    echo Downloading JUnit 5...
    powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.10.0/junit-platform-console-standalone-1.10.0.jar' -OutFile 'lib\junit-platform-console-standalone-1.10.0.jar'"
)

echo.
echo Step 2: Compiling source files...
echo.

javac -cp "lib\*" -d bin ^
    src\com\fanout\model\Record.java ^
    src\com\fanout\ratelimit\RateLimiter.java ^
    src\com\fanout\ratelimit\TokenBucketRateLimiter.java ^
    src\com\fanout\transformer\Transformer.java ^
    src\com\fanout\transformer\JsonTransformer.java ^
    src\com\fanout\sink\Sink.java ^
    src\com\fanout\sink\RestSink.java ^
    src\com\fanout\sink\DatabaseSink.java ^
    src\com\fanout\sink\S3Sink.java ^
    src\com\fanout\sink\KafkaSink.java ^
    src\com\fanout\reader\RecordReader.java ^
    src\com\fanout\metrics\MetricsTracker.java ^
    src\com\fanout\config\AppConfig.java ^
    src\com\fanout\config\ConfigLoader.java ^
    src\com\fanout\dispatcher\Dispatcher.java ^
    src\com\fanout\FanOutEngine.java

if %ERRORLEVEL% NEQ 0 (
    echo.
    echo ERROR: Source compilation failed!
    pause
    exit /b 1
)

echo.
echo Step 3: Compiling test files...
echo.

javac -cp "lib\junit-platform-console-standalone-1.10.0.jar;bin" -d test-bin ^
    src\test\java\com\fanout\dispatcher\DispatcherRetryTest.java ^
    src\test\java\com\fanout\dispatcher\DispatcherPermanentFailureTest.java ^
    src\test\java\com\fanout\transformer\TransformerTest.java ^
    src\test\java\com\fanout\ratelimit\RateLimiterTest.java ^
    src\test\java\com\fanout\IntegrationTest.java

if %ERRORLEVEL% NEQ 0 (
    echo.
    echo ERROR: Test compilation failed!
    pause
    exit /b 1
)

echo.
echo ==========================================
echo Compilation successful!
echo ==========================================
echo.
echo Step 4: Running JUnit tests...
echo.

java -jar lib\junit-platform-console-standalone-1.10.0.jar -cp "bin;test-bin" --scan-classpath

if %ERRORLEVEL% NEQ 0 (
    echo.
    echo WARNING: Some tests failed!
    echo.
)

echo.
echo Step 5: Running Fan-Out Engine with config.json...
echo.

java -cp "bin;lib\*" com.fanout.FanOutEngine test-data.csv

echo.
echo ==========================================
echo Execution completed
echo ==========================================
pause
