package com.fanout.sink;

import com.fanout.model.Record;

/**
 * Interface for all data sinks.
 * Each sink is responsible for:
 * - Sending data to its destination
 * - Rate limiting
 * - Handling failures
 */
public interface Sink {
    /**
     * Sends a record to the sink destination.
     * @param record The record to send
     * @return true if successful, false otherwise
     */
    boolean send(Record record);

    /**
     * Returns the name of this sink for logging/metrics.
     */
    String getName();

    /**
     * Cleanup resources when shutting down.
     */
    void shutdown();
}
