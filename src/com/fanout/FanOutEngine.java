package com.fanout;

import com.fanout.config.AppConfig;
import com.fanout.config.ConfigLoader;
import com.fanout.dispatcher.Dispatcher;
import com.fanout.metrics.MetricsTracker;
import com.fanout.model.Record;
import com.fanout.reader.RecordReader;
import com.fanout.sink.DatabaseSink;
import com.fanout.sink.KafkaSink;
import com.fanout.sink.RestSink;
import com.fanout.sink.S3Sink;
import com.fanout.sink.Sink;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Main entry point for the Fan-Out Engine.
 * Orchestrates the streaming pipeline with backpressure, rate limiting, and concurrent processing.
 */
public class FanOutEngine {
    
    public static void main(String[] args) {
        // Validate command-line arguments
        if (args.length < 1) {
            System.err.println("Usage: java com.fanout.FanOutEngine <path-to-csv>");
            System.exit(1);
        }

        String csvFilePath = args[0];
        
        // Validate file path (prevent directory traversal, null byte injection)
        if (csvFilePath == null || csvFilePath.trim().isEmpty()) {
            System.err.println("[ConfigValidation] Invalid file path provided");
            System.exit(1);
        }
        
        if (csvFilePath.contains("..") || csvFilePath.contains("\0")) {
            System.err.println("[ConfigValidation] Potential path injection detected - aborting");
            System.exit(1);
        }
        
        // Load configuration
        AppConfig config;
        try {
            config = ConfigLoader.load("config.json");
            
            // Validate config values are within safe bounds
            if (config.queueCapacity <= 0 || config.queueCapacity > 1000000) {
                System.err.println("[ConfigValidation] Queue capacity out of range: " + config.queueCapacity + " (must be 1-1,000,000)");
                System.exit(1);
            }
            
            if (config.threadPoolSize <= 0 || config.threadPoolSize > 100) {
                System.err.println("[ConfigValidation] Thread pool size out of range: " + config.threadPoolSize + " (must be 1-100)");
                System.exit(1);
            }
            
            if (config.retryPolicy.maxRetries < 0 || config.retryPolicy.maxRetries > 10) {
                System.err.println("[ConfigValidation] Max retries out of range: " + config.retryPolicy.maxRetries + " (must be 0-10)");
                System.exit(1);
            }
            
        } catch (IOException e) {
            System.err.println("ERROR: Failed to load config.json: " + e.getMessage());
            System.exit(1);
            return;
        }

        System.out.println("========================================");
        System.out.println("Fan-Out Engine Starting");
        System.out.println("CSV File: " + csvFilePath);
        System.out.println("Queue Capacity: " + config.queueCapacity);
        System.out.println("Thread Pool Size: " + config.threadPoolSize);
        System.out.println("Max Retries: " + config.retryPolicy.maxRetries);
        System.out.println("========================================\n");

        // Create bounded queue for backpressure
        BlockingQueue<Record> queue = new LinkedBlockingQueue<>(config.queueCapacity);

        // Create sinks - conditionally based on config
        List<Sink> sinks = new ArrayList<>();
        
        if (config.sinks.rest.enabled) {
            sinks.add(new RestSink(config.sinks.rest.rateLimitPerSec));
        }
        if (config.sinks.database.enabled) {
            sinks.add(new DatabaseSink(config.sinks.database.rateLimitPerSec));
        }
        if (config.sinks.s3.enabled) {
            sinks.add(new S3Sink(config.sinks.s3.rateLimitPerSec));
        }
        if (config.sinks.kafka.enabled) {
            sinks.add(new KafkaSink(config.sinks.kafka.rateLimitPerSec));
        }

        System.out.println("Configured Sinks:");
        sinks.forEach(sink -> System.out.println("  - " + sink.getName()));
        System.out.println();

        // Create metrics tracker
        MetricsTracker metrics = new MetricsTracker();

        // Create and start reader thread (producer)
        RecordReader reader = new RecordReader(csvFilePath, queue);
        Thread readerThread = new Thread(reader, "RecordReader");
        readerThread.start();

        // Create and start dispatcher thread (consumer)
        Dispatcher dispatcher = new Dispatcher(
            queue, 
            sinks, 
            metrics,
            config.retryPolicy.maxRetries,
            config.retryPolicy.initialBackoffMs,
            config.threadPoolSize
        );
        Thread dispatcherThread = new Thread(dispatcher, "Dispatcher");
        dispatcherThread.start();

        // Wait for reader to finish
        try {
            readerThread.join();
            System.out.println("\n[Main] Reader finished. Waiting for queue to drain...");

            // Wait for queue to be empty
            while (!queue.isEmpty()) {
                Thread.sleep(100);
            }

            // Stop dispatcher
            dispatcher.stop();
            dispatcherThread.join();

            System.out.println("[Main] Dispatcher finished. Shutting down...");

        } catch (InterruptedException e) {
            System.err.println("[Main] Interrupted during processing");
            Thread.currentThread().interrupt();
        }

        // Cleanup
        dispatcher.shutdown();
        sinks.forEach(Sink::shutdown);
        metrics.shutdown();

        System.out.println("\n========================================");
        System.out.println("Fan-Out Engine Completed");
        System.out.println("Total Records Processed: " + metrics.getTotalRecords());
        System.out.println("========================================");
    }
}
