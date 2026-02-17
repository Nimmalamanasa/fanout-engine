package com.fanout.metrics;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Tracks metrics for the fan-out engine.
 * Prints statistics every 5 seconds.
 */
public class MetricsTracker {
    private final AtomicLong totalRecords = new AtomicLong(0);
    private final AtomicLong totalSinkOperations = new AtomicLong(0);
    private final Map<String, AtomicLong> successCountPerSink = new ConcurrentHashMap<>();
    private final Map<String, AtomicLong> failureCountPerSink = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler;
    private final long startTime;

    public MetricsTracker() {
        this.startTime = System.currentTimeMillis();
        this.scheduler = Executors.newScheduledThreadPool(1);
        
        // Print stats every 5 seconds
        scheduler.scheduleAtFixedRate(this::printStats, 5, 5, TimeUnit.SECONDS);
    }

    public void recordRecordProcessed() {
        totalRecords.incrementAndGet();
    }

    public void recordSuccess(String sinkName) {
        totalSinkOperations.incrementAndGet();
        successCountPerSink.computeIfAbsent(sinkName, k -> new AtomicLong(0)).incrementAndGet();
    }

    public void recordFailure(String sinkName) {
        totalSinkOperations.incrementAndGet();
        failureCountPerSink.computeIfAbsent(sinkName, k -> new AtomicLong(0)).incrementAndGet();
    }

    private void printStats() {
        long elapsed = (System.currentTimeMillis() - startTime) / 1000; // seconds
        double throughput = elapsed > 0 ? totalRecords.get() / (double) elapsed : 0;

        System.out.println("\n========== METRICS ==========");
        System.out.printf("Total Records Processed: %d%n", totalRecords.get());
        System.out.printf("Total Sink Operations: %d%n", totalSinkOperations.get());
        System.out.printf("Record Throughput: %.2f records/sec%n", throughput);
        System.out.printf("Elapsed Time: %d seconds%n", elapsed);
        
        System.out.println("\nPer-Sink Success:");
        successCountPerSink.forEach((sink, count) -> 
            System.out.printf("  %s: %d%n", sink, count.get())
        );
        
        System.out.println("\nPer-Sink Failures:");
        if (failureCountPerSink.isEmpty()) {
            System.out.println("  (none)");
        } else {
            failureCountPerSink.forEach((sink, count) -> 
                System.out.printf("  %s: %d%n", sink, count.get())
            );
        }
        
        System.out.println("=============================\n");
    }

    public void shutdown() {
        printStats(); // Final stats
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    public long getTotalRecords() {
        return totalRecords.get();
    }
}
