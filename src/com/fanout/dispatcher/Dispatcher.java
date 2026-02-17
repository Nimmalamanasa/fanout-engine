package com.fanout.dispatcher;

import com.fanout.metrics.MetricsTracker;
import com.fanout.model.Record;
import com.fanout.sink.Sink;

import java.util.List;
import java.util.concurrent.*;

/**
 * Dispatcher thread that consumes records from the queue and fans them out to all sinks concurrently.
 * Uses CompletableFuture for async processing and retry logic.
 */
public class Dispatcher implements Runnable {
    private final int maxRetries;
    private final long initialBackoffMs;

    private final BlockingQueue<Record> queue;
    private final List<Sink> sinks;
    private final ExecutorService executorService;
    private final MetricsTracker metrics;
    private volatile boolean stopped = false;

    public Dispatcher(BlockingQueue<Record> queue, List<Sink> sinks, MetricsTracker metrics, 
                      int maxRetries, long initialBackoffMs, int threadPoolSize) {
        this.queue = queue;
        this.sinks = sinks;
        this.metrics = metrics;
        this.maxRetries = maxRetries;
        this.initialBackoffMs = initialBackoffMs;
        this.executorService = Executors.newFixedThreadPool(threadPoolSize);
    }

    @Override
    public void run() {
        System.out.println("[Dispatcher] Starting with " + sinks.size() + " sinks");

        while (!stopped || !queue.isEmpty()) {
            try {
                // Poll with timeout to allow checking stopped flag
                Record record = queue.poll(1, TimeUnit.SECONDS);
                
                if (record == null) {
                    continue;
                }

                // Fan out to all sinks concurrently
                fanOutToSinks(record);
                
                // Record at record-level (once per record, not per sink)
                metrics.recordRecordProcessed();

            } catch (InterruptedException e) {
                System.err.println("[Dispatcher] Interrupted");
                Thread.currentThread().interrupt();
                break;
            }
        }

        System.out.println("[Dispatcher] Finished processing. Queue empty: " + queue.isEmpty());
    }

    private void fanOutToSinks(Record record) {
        // Create a CompletableFuture for each sink
        List<CompletableFuture<Void>> futures = sinks.stream()
            .map(sink -> CompletableFuture.runAsync(() -> sendWithRetry(record, sink), executorService))
            .toList();

        // Wait for all sinks to complete for this record
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
    }

    private void sendWithRetry(Record record, Sink sink) {
        Record currentRecord = record;
        boolean success = false;

        for (int attempt = 0; attempt < maxRetries && !success; attempt++) {
            try {
                success = sink.send(currentRecord);

                if (!success && attempt < maxRetries - 1) {
                    // Log retry attempt
                    System.err.println("[Retry] " + sink.getName() + 
                                       " record=" + record.getId() + 
                                       " attempt=" + (attempt + 1) + " - retrying...");
                    
                    // Exponential backoff
                    long backoff = initialBackoffMs * (1L << attempt);
                    Thread.sleep(backoff);
                    currentRecord = currentRecord.withIncrementedAttempt();
                }

            } catch (Exception e) {
                // Log exception-based retry
                System.err.println("[Retry] " + sink.getName() + 
                                   " record=" + record.getId() + 
                                   " attempt=" + (attempt + 1) + 
                                   " - error: " + e.getMessage());
                
                if (attempt < maxRetries - 1) {
                    try {
                        long backoff = initialBackoffMs * (1L << attempt);
                        Thread.sleep(backoff);
                        currentRecord = currentRecord.withIncrementedAttempt();
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }

        // Record metrics ONCE after all retry attempts complete
        if (success) {
            metrics.recordSuccess(sink.getName());
        } else {
            metrics.recordFailure(sink.getName());
            System.err.println("[DLQ] Record " + record.getId() + 
                               " sent to Dead Letter Queue for sink " + sink.getName() + 
                               " after " + maxRetries + " failed attempts");
        }
    }

    public void stop() {
        this.stopped = true;
    }

    public void shutdown() {
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
