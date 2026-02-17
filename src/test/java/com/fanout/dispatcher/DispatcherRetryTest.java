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
 * Test that verifies retry logic eventually succeeds after transient failures.
 */
class DispatcherRetryTest {

    @Test
    void testRetrySucceedsOnThirdAttempt() throws InterruptedException {
        // Create a fake sink that fails twice, then succeeds
        AtomicInteger attemptCount = new AtomicInteger(0);
        
        Sink fakeSink = new Sink() {
            @Override
            public boolean send(Record record) {
                int attempt = attemptCount.incrementAndGet();
                return attempt >= 3; // Fail first 2, succeed on 3rd
            }

            @Override
            public String getName() {
                return "FakeSink";
            }

            @Override
            public void shutdown() {
                // No-op for test
            }
        };

        // Setup
        BlockingQueue<Record> queue = new LinkedBlockingQueue<>();
        MetricsTracker metrics = new MetricsTracker();
        Dispatcher dispatcher = new Dispatcher(queue, List.of(fakeSink), metrics, 3, 10, 2);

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
        assertEquals(3, attemptCount.get(), "Should attempt exactly 3 times");
        assertEquals(1, metrics.getTotalRecords(), "Should process 1 record");
        
        metrics.shutdown();
    }
}
