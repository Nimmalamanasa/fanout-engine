# Setup Instructions

## Prerequisites

### Install Java Development Kit (JDK)

This project requires Java JDK 17 or later. 

#### Option 1: Download from Oracle
1. Go to https://www.oracle.com/java/technologies/downloads/
2. Download JDK 17 or later for Windows
3. Run the installer
4. Add Java to PATH:
   - Open System Properties → Environment Variables
   - Add JAVA_HOME: `C:\Program Files\Java\jdk-17` (adjust version)
   - Add to PATH: `%JAVA_HOME%\bin`

#### Option 2: Using Chocolatey (if installed)
```powershell
choco install openjdk17
```

#### Option 3: Using winget
```powershell
winget install Microsoft.OpenJDK.17
```

### Verify Installation
```powershell
java -version
javac -version
```

## Build & Run

### Compile the Project
```powershell
# Create bin directory
mkdir bin

# Compile all Java files
javac -d bin src\com\fanout\model\*.java src\com\fanout\reader\*.java src\com\fanout\sink\*.java src\com\fanout\ratelimit\*.java src\com\fanout\transformer\*.java src\com\fanout\metrics\*.java src\com\fanout\dispatcher\*.java src\com\fanout\*.java
```

### Run with Test Data
```powershell
java -cp bin com.fanout.FanOutEngine test-data.csv
```

### Run with Custom CSV
```powershell
java -cp bin com.fanout.FanOutEngine path\to\your\file.csv
```

## CSV File Format

The input CSV should have the following format:
```csv
id,data
1,Sample data for record 1
2,Another record with information
...
```

- First row is header (id,data)
- Subsequent rows contain actual records
- Columns: id, data (comma-separated)

## Understanding the Output

The engine will print:
- **Startup info**: Configuration details
- **Progress updates**: Every 1000 records read
- **Metrics**: Every 5 seconds showing throughput and per-sink stats
- **Final summary**: Total records processed

Example output:
```
========================================
Fan-Out Engine Starting
CSV File: test-data.csv
Queue Capacity: 10000
Thread Pool Size: 8
========================================

[RecordReader] Starting to read from: test-data.csv
[Dispatcher] Starting with 1 sinks
[RecordReader] Read 1000 records (queue size: 245)

========== METRICS ==========
Total Processed: 1000
Throughput: 156.25 records/sec
Elapsed Time: 6 seconds

Per-Sink Success:
  RestSink: 950

Per-Sink Failures:
  RestSink: 50
=============================
```

## Next Steps

After verifying the basic pipeline works:
1. Add more sinks (Database, S3, Kafka)
2. Test with larger CSV files
3. Monitor backpressure and rate limiting behavior
4. Review metrics for performance tuning
