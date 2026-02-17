package com.fanout.model;

import java.util.Objects;

/**
 * Immutable record representing a data item to be processed and sent to multiple sinks.
 */
public class Record {
    private final String id;
    private final String data;
    private final long timestamp;
    private final int attemptCount;

    public Record(String id, String data) {
        this(id, data, System.currentTimeMillis(), 0);
    }

    public Record(String id, String data, long timestamp, int attemptCount) {
        this.id = Objects.requireNonNull(id, "ID cannot be null");
        this.data = Objects.requireNonNull(data, "Data cannot be null");
        this.timestamp = timestamp;
        this.attemptCount = attemptCount;
    }

    public String getId() {
        return id;
    }

    public String getData() {
        return data;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public int getAttemptCount() {
        return attemptCount;
    }

    /**
     * Creates a new Record with incremented attempt count for retry scenarios.
     */
    public Record withIncrementedAttempt() {
        return new Record(this.id, this.data, this.timestamp, this.attemptCount + 1);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Record record = (Record) o;
        return timestamp == record.timestamp &&
               attemptCount == record.attemptCount &&
               Objects.equals(id, record.id) &&
               Objects.equals(data, record.data);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, data, timestamp, attemptCount);
    }

    @Override
    public String toString() {
        return "Record{" +
                "id='" + id + '\'' +
                ", data='" + data + '\'' +
                ", timestamp=" + timestamp +
                ", attemptCount=" + attemptCount +
                '}';
    }
}
