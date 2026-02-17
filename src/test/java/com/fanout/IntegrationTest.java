package com.fanout;

import com.fanout.dispatcher.Dispatcher;
import com.fanout.metrics.MetricsTracker;
import com.fanout.model.Record;
import com.fanout.sink.Sink;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test that validates end-to-end pipeline with multiple records and sinks.
 * Verifies zero data loss guarantee.
 */
class IntegrationTest {

    @Test
    void testMiniPipelineZeroDataLoss() throws InterruptedException {
        // Create 2 mock sinks with counters
        AtomicInteger sink1Count = new AtomicInteger(0);
        AtomicInteger sink2Count = new AtomicInteger(0);

        Sink mockSink1 = new Sink() {
            @Override
            public boolean send(Record record) {
                sink1Count.incrementAndGet();
                return true; // Always succeed
            }

            @Override
            public String getName() {
                return "MockSink1";
            }

            @Override
            public void shutdown() {
                // No-op for test
            }
        };

        Sink mockSink2 = new Sink() {
            @Override
            public boolean send(Record record) {
                sink2Count.incrementAndGet();
                return true; // Always succeed
            }

            @Override
            public String getName() {
                return "MockSink2";
            }

            @Override
            public void shutdown() {
                // No-op for test
            }
        };

        // Setup
        BlockingQueue<Record> queue = new LinkedBlockingQueue<>(100);
        List<Sink> sinks = new ArrayList<>();
        sinks.add(mockSink1);
        sinks.add(mockSink2);

        MetricsTracker metrics = new MetricsTracker();
        Dispatcher dispatcher = new Dispatcher(queue, sinks, metrics, 3, 100, 4);

        // Add 5 test records
        for (int i = 1; i <= 5; i++) {
            queue.put(new Record("record-" + i, "data-" + i));
        }

        // Run dispatcher
        Thread dispatcherThread = new Thread(dispatcher);
        dispatcherThread.start();

        // Wait for processing
        Thread.sleep(1000);
        dispatcher.stop();
        dispatcherThread.join();

        // Verify zero data loss
        assertEquals(5, metrics.getTotalRecords(), "Should process exactly 5 records");
        assertEquals(10, sink1Count.get() + sink2Count.get(), "Total sink operations should be 10 (5 records × 2 sinks)");
        assertEquals(5, sink1Count.get(), "Sink1 should receive all 5 records");
        assertEquals(5, sink2Count.get(), "Sink2 should receive all 5 records");

        metrics.shutdown();
    }

    @Test
    void testPipelineWithPartialFailures() throws InterruptedException {
        // Create mock sinks: one always succeeds, one fails 50% of the time
        AtomicInteger successSinkCount = new AtomicInteger(0);
        AtomicInteger flakySinkCount = new AtomicInteger(0);

        Sink successSink = new Sink() {
            @Override
            public boolean send(Record record) {
                successSinkCount.incrementAndGet();
                return true;
            }

            @Override
            public String getName() {
                return "SuccessSink";
            }

            @Override
            public void shutdown() {
                // No-op for test
            }
        };

        Sink flakySink = new Sink() {
            @Override
            public boolean send(Record record) {
                int count = flakySinkCount.incrementAndGet();
                // Fail on first attempt, succeed on retry
                return count > 3;
            }

            @Override
            public String getName() {
                return "FlakySink";
            }

            @Override
            public void shutdown() {
                // No-op for test
            }
        };

        // Setup
        BlockingQueue<Record> queue = new LinkedBlockingQueue<>(100);
        MetricsTracker metrics = new MetricsTracker();
        Dispatcher dispatcher = new Dispatcher(queue, List.of(successSink, flakySink), metrics, 3, 50, 4);

        // Add 3 test records
        for (int i = 1; i <= 3; i++) {
            queue.put(new Record("record-" + i, "data-" + i));
        }

        // Run dispatcher
        Thread dispatcherThread = new Thread(dispatcher);
        dispatcherThread.start();

        // Wait for processing (including retries)
        Thread.sleep(1500);
        dispatcher.stop();
        dispatcherThread.join();

        // Verify isolation: success sink unaffected by flaky sink
        assertEquals(3, metrics.getTotalRecords(), "Should process exactly 3 records");
        assertEquals(3, successSinkCount.get(), "SuccessSink should process all 3 records without retries");
        assertTrue(flakySinkCount.get() >= 3, "FlakySink should have at least 3 attempts (with retries)");

        metrics.shutdown();
    }
}
