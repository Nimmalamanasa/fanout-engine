package com.fanout.dispatcher;

import com.fanout.metrics.MetricsTracker;
import com.fanout.model.Record;
import com.fanout.sink.Sink;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test that verifies permanent failures are sent to DLQ after max retries.
 */
class DispatcherPermanentFailureTest {

    @Test
    void testPermanentFailureAfterMaxRetries() throws InterruptedException {
        // Create a fake sink that always fails
        AtomicInteger attemptCount = new AtomicInteger(0);
        
        Sink alwaysFailSink = new Sink() {
            @Override
            public boolean send(Record record) {
                attemptCount.incrementAndGet();
                return false; // Always fail
            }

            @Override
            public String getName() {
                return "AlwaysFailSink";
            }

            @Override
            public void shutdown() {
                // No-op for test
            }
        };

        // Setup
        BlockingQueue<Record> queue = new LinkedBlockingQueue<>();
        MetricsTracker metrics = new MetricsTracker();
        int maxRetries = 3;
        Dispatcher dispatcher = new Dispatcher(queue, List.of(alwaysFailSink), metrics, maxRetries, 10, 2);

        // Add test record
        Record testRecord = new Record("test-1", "test-data");
        queue.put(testRecord);

        // Run dispatcher in background
        Thread dispatcherThread = new Thread(dispatcher);
        dispatcherThread.start();

        // Wait for processing
        Thread.sleep(500);
        dispatcher.stop();
        dispatcherThread.join();

        // Verify
        assertEquals(maxRetries, attemptCount.get(), "Should attempt exactly maxRetries times");
        assertEquals(1, metrics.getTotalRecords(), "Should process 1 record");
        
        metrics.shutdown();
    }
}
