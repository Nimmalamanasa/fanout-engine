package com.fanout.reader;

import com.fanout.model.Record;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Streaming CSV reader that feeds records into a bounded BlockingQueue.
 * Implements backpressure by blocking when the queue is full.
 */
public class RecordReader implements Runnable {
    private final String filePath;
    private final BlockingQueue<Record> queue;
    private final AtomicLong recordsRead;
    private volatile boolean stopped = false;

    public RecordReader(String filePath, BlockingQueue<Record> queue) {
        this.filePath = filePath;
        this.queue = queue;
        this.recordsRead = new AtomicLong(0);
    }

    @Override
    public void run() {
        System.out.println("[RecordReader] Starting to read from: " + filePath);
        
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            long lineNumber = 0;

            // Validate CSV header
            String header = reader.readLine();
            if (header == null) {
                System.err.println("[InputValidation] Empty CSV file detected - aborting");
                return;
            }
            
            if (!header.toLowerCase().startsWith("id,data") && !header.toLowerCase().startsWith("id") && !header.toLowerCase().contains("data")) {
                System.err.println("[InputValidation] Unexpected CSV header format: " + header);
                System.err.println("[InputValidation] Expected format: 'id,data' - proceeding with caution");
            } else {
                System.out.println("[RecordReader] Header validated: " + header);
            }

            while ((line = reader.readLine()) != null && !stopped) {
                lineNumber++;
                
                // Skip empty lines
                if (line.trim().isEmpty()) {
                    continue;
                }

                try {
                    // Safe parsing with validation
                    String[] fields = line.split(",", 2);
                    
                    // Validate field count
                    if (fields.length < 2) {
                        System.err.println("[InputValidation] Malformed record at line " + lineNumber + " (missing fields) - skipping");
                        continue;
                    }
                    
                    String id = fields[0].trim();
                    String data = fields[1].trim();
                    
                    // Validate non-empty ID
                    if (id.isEmpty()) {
                        System.err.println("[InputValidation] Empty ID at line " + lineNumber + " - using fallback");
                        id = "unknown-" + lineNumber;
                    }
                    
                    // Limit data field size to prevent memory exhaustion
                    if (data.length() > 10000) { // 10KB limit per field
                        System.err.println("[InputValidation] Data field exceeds limit at line " + lineNumber + " (" + data.length() + " bytes) - truncating");
                        data = data.substring(0, 10000) + "...[TRUNCATED]";
                    }

                    Record record = new Record(id, data);
                    
                    // Blocking put - implements backpressure
                    queue.put(record);
                    
                    long count = recordsRead.incrementAndGet();
                    if (count % 1000 == 0) {
                        System.out.println("[RecordReader] Read " + count + " records (queue size: " + queue.size() + ")");
                    }
                    
                } catch (IllegalArgumentException e) {
                    // Record constructor validation failed (null checks)
                    System.err.println("[InputValidation] Invalid record at line " + lineNumber + ": " + e.getMessage());
                    continue;
                } catch (Exception e) {
                    // Catch-all for unexpected parsing errors
                    System.err.println("[InputValidation] Parse error at line " + lineNumber + ": " + e.getMessage());
                    continue;
                }
            }

            System.out.println("[RecordReader] Finished reading. Total records: " + recordsRead.get());

        } catch (IOException e) {
            System.err.println("[RecordReader] IO Error: " + e.getMessage());
            e.printStackTrace();
        } catch (InterruptedException e) {
            System.err.println("[RecordReader] Interrupted while putting record to queue");
            Thread.currentThread().interrupt();
        }
    }

    public void stop() {
        this.stopped = true;
    }

    public long getRecordsRead() {
        return recordsRead.get();
    }
}
